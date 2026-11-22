package com.projeto.problemasurbanos;

import com.projeto.problemasurbanos.entity.Bairro;
import com.projeto.problemasurbanos.entity.Categoria;
import com.projeto.problemasurbanos.entity.CategoriaEquipamento;
import com.projeto.problemasurbanos.entity.Equipamento;
import com.projeto.problemasurbanos.entity.Obra;
import com.projeto.problemasurbanos.entity.Pessoa;
import com.projeto.problemasurbanos.entity.Prioridade;
import com.projeto.problemasurbanos.entity.Problema;
import com.projeto.problemasurbanos.entity.Secretaria;
import com.projeto.problemasurbanos.entity.Solicitacao;
import com.projeto.problemasurbanos.entity.StatusSolicitacao;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Parte 5 da expansao: informacoes complementares da ocorrencia, historico de alteracoes, antes/depois e registros relacionados. */
class OcorrenciaAmpliadaTest extends TesteBase {

    private static final MediaType JSON = MediaType.APPLICATION_JSON;
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0, 0, 0, 0, 0};
    private static final byte[] PDF = "%PDF-1.4\n1 0 obj\n<<>>\nendobj\n".getBytes(StandardCharsets.US_ASCII);

    private String grupoOriginal;

    // A categoria BURACO e compartilhada entre os testes: cada teste escolhe o grupo que quer e o original volta no fim
    @BeforeEach
    void guardarGrupo() {
        grupoOriginal = categoriaRepository.findByCodigo("BURACO").orElseThrow().getGrupo();
    }

    @AfterEach
    void restaurarGrupo() {
        comGrupo(grupoOriginal);
    }

    // ---------- fabricas ----------

    private void comGrupo(String grupo) {
        Categoria c = categoriaRepository.findByCodigo("BURACO").orElseThrow();
        c.setGrupo(grupo);
        categoriaRepository.save(c);
    }

    private Bairro bairro(String nome) {
        Bairro b = new Bairro();
        b.setNome(nome);
        return bairroRepository.save(b);
    }

    private Secretaria secretaria(String nome, boolean ativa) {
        Secretaria s = new Secretaria();
        s.setNome(nome);
        s.setAtiva(ativa);
        return secretariaRepository.save(s);
    }

    private String dia(int deslocamento) {
        return LocalDate.now().plusDays(deslocamento).toString();
    }

    private String quando(int diasAtras) {
        return LocalDateTime.now().minusDays(diasAtras).minusHours(1).truncatedTo(ChronoUnit.SECONDS).toString();
    }

    private Long idDe(MvcResult r) throws Exception {
        return Long.valueOf(com.jayway.jsonpath.JsonPath.read(r.getResponse().getContentAsString(), "$.id").toString());
    }

    private Long criar(String url, String json) throws Exception {
        return idDe(mvc.perform(post(url).with(admin()).contentType(JSON).content(json)).andExpect(status().isCreated()).andReturn());
    }

    private Solicitacao ocorrenciaNoBairro(Pessoa p, String local, Bairro b) {
        Solicitacao s = abrir(p, local, Prioridade.MEDIA);
        Problema pr = s.getProblema();
        pr.setBairroOficial(b);
        problemaRepository.save(pr);
        return s;
    }

    private static final String TODOS_OS_CAMPOS = "{\"enderecoCompleto\":\"Rua das Flores, 100, esquina com a Rua 7\",\"dataInicioProblema\":\"%s\",\"frequencia\":\"FREQUENTE\","
            + "\"nivelRisco\":\"ALTO\",\"impactoCirculacao\":\"PARCIAL\",\"impactoMoradores\":\"MODERADO\",\"pessoasAfetadas\":40,\"imoveisAtingidos\":3,\"necessidadeInterdicao\":true}";

    private void salvarDetalhes(Pessoa dono, Long id, String json, int esperado) throws Exception {
        mvc.perform(put("/solicitacoes/" + id + "/detalhes").with(como(dono)).contentType(JSON).content(json)).andExpect(status().is(esperado));
    }

    // ---------- informacoes complementares ----------

    @Test
    void soODonoEAEquipeVeemEEditam() throws Exception {
        Pessoa dono = novaPessoa("dono");
        Pessoa outro = novaPessoa("outro");
        Solicitacao s = abrir(dono, "Rua A, 10", Prioridade.MEDIA);
        String url = "/solicitacoes/" + s.getId() + "/detalhes";
        mvc.perform(get(url).with(como(dono))).andExpect(status().isOk()).andExpect(jsonPath("$.solicitacaoId").value(s.getId())).andExpect(jsonPath("$.editavel").value(true));
        mvc.perform(get(url).with(admin())).andExpect(status().isOk());
        mvc.perform(get(url).with(como(outro))).andExpect(status().isForbidden());
        mvc.perform(put(url).with(como(outro)).contentType(JSON).content("{\"nivelRisco\":\"ALTO\"}")).andExpect(status().isForbidden());
        mvc.perform(get(url)).andExpect(status().isUnauthorized());
        mvc.perform(get("/solicitacoes/999999/detalhes").with(admin())).andExpect(status().isNotFound());
        // ocorrencia sem nada preenchido: tudo vazio, e nao cria registro
        mvc.perform(get(url).with(como(dono))).andExpect(jsonPath("$.nivelRisco").doesNotExist()).andExpect(jsonPath("$.enderecoCompleto").doesNotExist());
        assertEquals(0, ocorrenciaDetalheRepository.count());
    }

    @Test
    void camposVariamPorGrupoDaCategoria() throws Exception {
        Pessoa dono = novaPessoa("dono");
        Solicitacao s = abrir(dono, "Rua A, 10", Prioridade.MEDIA);
        String url = "/solicitacoes/" + s.getId() + "/detalhes";

        comGrupo("Vias públicas");
        mvc.perform(get(url).with(como(dono))).andExpect(jsonPath("$.grupo").value("Vias públicas"))
                .andExpect(jsonPath("$.campos[?(@.chave=='impactoCirculacao')]").isNotEmpty())
                .andExpect(jsonPath("$.campos[?(@.chave=='necessidadeInterdicao')]").isNotEmpty())
                .andExpect(jsonPath("$.campos[?(@.chave=='impactoMoradores')]").isEmpty())
                .andExpect(jsonPath("$.campos[?(@.chave=='imoveisAtingidos')]").isEmpty())
                // os campos da equipe valem para qualquer categoria e vem marcados
                .andExpect(jsonPath("$.campos[?(@.chave=='secretariaId')].somenteEquipe").value(true))
                .andExpect(jsonPath("$.campos[?(@.chave=='justificativaRecusa')]").isNotEmpty())
                .andExpect(jsonPath("$.campos[?(@.chave=='nivelRisco')].somenteEquipe").value(false));
        comGrupo("Iluminação");
        mvc.perform(get(url).with(como(dono))).andExpect(jsonPath("$.campos[?(@.chave=='impactoMoradores')]").isNotEmpty())
                .andExpect(jsonPath("$.campos[?(@.chave=='necessidadeInterdicao')]").isEmpty())
                .andExpect(jsonPath("$.campos[?(@.chave=='impactoCirculacao')]").isEmpty());
        comGrupo("Drenagem");
        mvc.perform(get(url).with(como(dono))).andExpect(jsonPath("$.campos[?(@.chave=='imoveisAtingidos')]").isNotEmpty())
                .andExpect(jsonPath("$.campos[?(@.chave=='pessoasAfetadas')]").isNotEmpty());
        // sem grupo (ou grupo desconhecido): todos os campos do morador
        comGrupo(null);
        mvc.perform(get(url).with(como(dono))).andExpect(jsonPath("$.campos.length()").value(11))
                .andExpect(jsonPath("$.campos[?(@.chave=='imoveisAtingidos')]").isNotEmpty()).andExpect(jsonPath("$.campos[?(@.chave=='impactoMoradores')]").isNotEmpty());
        comGrupo("Grupo que nao existe");
        mvc.perform(get(url).with(como(dono))).andExpect(jsonPath("$.campos.length()").value(11));
        // campos de escolha trazem as opcoes
        mvc.perform(get(url).with(como(dono))).andExpect(jsonPath("$.campos[?(@.chave=='frequencia')].opcoes.length()").value(4))
                .andExpect(jsonPath("$.campos[?(@.chave=='nivelRisco')].tipo").value("OPCAO"));
    }

    @Test
    void donoPreencheEOHistoricoRegistraCadaMudanca() throws Exception {
        comGrupo("Drenagem");
        Pessoa dono = novaPessoa("dono");
        Solicitacao s = abrir(dono, "Rua A, 10", Prioridade.MEDIA);
        Long id = s.getId();
        salvarDetalhes(dono, id, String.format(TODOS_OS_CAMPOS, dia(-12)), 200);
        mvc.perform(get("/solicitacoes/" + id + "/detalhes").with(como(dono)))
                .andExpect(jsonPath("$.enderecoCompleto").value("Rua das Flores, 100, esquina com a Rua 7")).andExpect(jsonPath("$.dataInicioProblema").value(dia(-12)))
                .andExpect(jsonPath("$.frequencia").value("FREQUENTE")).andExpect(jsonPath("$.nivelRisco").value("ALTO")).andExpect(jsonPath("$.impactoCirculacao").value("PARCIAL"))
                .andExpect(jsonPath("$.impactoMoradores").value("MODERADO")).andExpect(jsonPath("$.pessoasAfetadas").value(40)).andExpect(jsonPath("$.imoveisAtingidos").value(3))
                .andExpect(jsonPath("$.necessidadeInterdicao").value(true));
        // 9 campos mudaram: 9 linhas de historico; cada uma com antes (vazio), depois e autor
        mvc.perform(get("/solicitacoes/" + id + "/alteracoes").with(admin())).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(9))
                .andExpect(jsonPath("$[?(@.campo=='Nível de risco')].valorNovo").value("Alto"))
                .andExpect(jsonPath("$[?(@.campo=='Nível de risco')].valorAnterior").value(contains(nullValue())))
                .andExpect(jsonPath("$[?(@.campo=='Precisa interditar o local?')].valorNovo").value("Sim"))
                .andExpect(jsonPath("$[?(@.campo=='Desde quando acontece')].valorNovo").value(LocalDate.now().minusDays(12).format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"))))
                .andExpect(jsonPath("$[0].autor").value(dono.getNome()));
        // mandar a mesma coisa de novo nao gera historico
        salvarDetalhes(dono, id, String.format(TODOS_OS_CAMPOS, dia(-12)), 200);
        mvc.perform(get("/solicitacoes/" + id + "/alteracoes").with(admin())).andExpect(jsonPath("$.length()").value(9));
        // mudar um valor e limpar outro: 2 linhas novas (limpar = vazio)
        salvarDetalhes(dono, id, String.format(TODOS_OS_CAMPOS, dia(-12)).replace("\"ALTO\"", "\"MEDIO\"").replace("\"enderecoCompleto\":\"Rua das Flores, 100, esquina com a Rua 7\",", ""), 200);
        mvc.perform(get("/solicitacoes/" + id + "/alteracoes").with(admin())).andExpect(jsonPath("$.length()").value(11))
                .andExpect(jsonPath("$[?(@.campo=='Nível de risco' && @.valorNovo=='Médio')].valorAnterior").value("Alto"))
                .andExpect(jsonPath("$[?(@.campo=='Endereço completo' && @.valorAnterior=='Rua das Flores, 100, esquina com a Rua 7')].valorNovo").value(contains(nullValue())));
        mvc.perform(get("/solicitacoes/" + id + "/detalhes").with(como(dono))).andExpect(jsonPath("$.nivelRisco").value("MEDIO")).andExpect(jsonPath("$.enderecoCompleto").doesNotExist());
        assertEquals(1, ocorrenciaDetalheRepository.count());
    }

    @Test
    void validacoesDasInformacoesComplementares() throws Exception {
        comGrupo("Drenagem");
        Pessoa dono = novaPessoa("dono");
        Solicitacao s = abrir(dono, "Rua A, 10", Prioridade.MEDIA);
        Long id = s.getId();
        salvarDetalhes(dono, id, "{\"dataInicioProblema\":\"" + dia(2) + "\"}", 400);
        salvarDetalhes(dono, id, "{\"pessoasAfetadas\":-1}", 400);
        salvarDetalhes(dono, id, "{\"pessoasAfetadas\":2000000}", 400);
        salvarDetalhes(dono, id, "{\"imoveisAtingidos\":-5}", 400);
        salvarDetalhes(dono, id, "{\"enderecoCompleto\":\"" + "x".repeat(301) + "\"}", 400);
        salvarDetalhes(dono, id, "{\"nivelRisco\":\"ALTISSIMO\"}", 400);
        salvarDetalhes(dono, id, "{\"frequencia\":\"SEMPRE\"}", 400);
        salvarDetalhes(dono, id, "{\"necessidadeInterdicao\":\"talvez\"}", 400);
        assertEquals(0, ocorrenciaDetalheRepository.count());
        mvc.perform(get("/solicitacoes/" + id + "/alteracoes").with(admin())).andExpect(jsonPath("$.length()").value(0));
        // todos os campos em branco: aceito, e nada e gravado
        salvarDetalhes(dono, id, "{\"enderecoCompleto\":\"   \"}", 200);
        salvarDetalhes(dono, id, "{}", 200);
        assertEquals(0, ocorrenciaDetalheRepository.count());
        // campo que nao se aplica a categoria: recusado; vazio, aceito
        comGrupo("Vias públicas");
        salvarDetalhes(dono, id, "{\"impactoMoradores\":\"GRAVE\"}", 400);
        salvarDetalhes(dono, id, "{\"imoveisAtingidos\":3}", 400);
        salvarDetalhes(dono, id, "{\"nivelRisco\":\"ALTO\",\"impactoMoradores\":null}", 200);
        mvc.perform(get("/solicitacoes/" + id + "/detalhes").with(como(dono))).andExpect(jsonPath("$.nivelRisco").value("ALTO"));
    }

    @Test
    void secretariaEJustificativaSaoSoDaEquipe() throws Exception {
        Pessoa dono = novaPessoa("dono");
        Solicitacao s = abrir(dono, "Rua A, 10", Prioridade.MEDIA);
        Long id = s.getId();
        Secretaria obras = secretaria("Secretaria de Obras", true);
        Secretaria parada = secretaria("Secretaria Parada", false);
        salvarDetalhes(dono, id, "{\"secretariaId\":" + obras.getId() + "}", 403);
        salvarDetalhes(dono, id, "{\"justificativaRecusa\":\"Nao e competencia da prefeitura\"}", 403);
        assertEquals(0, ocorrenciaDetalheRepository.count());

        mvc.perform(put("/solicitacoes/" + id + "/detalhes").with(admin()).contentType(JSON)
                        .content("{\"secretariaId\":" + obras.getId() + ",\"justificativaRecusa\":\"  Fora da area de atuacao  \",\"nivelRisco\":\"BAIXO\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.secretariaNome").value("Secretaria de Obras")).andExpect(jsonPath("$.justificativaRecusa").value("Fora da area de atuacao"))
                .andExpect(jsonPath("$.atualizadoPor").value(ADMIN_EMAIL));
        mvc.perform(put("/solicitacoes/" + id + "/detalhes").with(admin()).contentType(JSON).content("{\"secretariaId\":" + parada.getId() + "}")).andExpect(status().isBadRequest());
        mvc.perform(put("/solicitacoes/" + id + "/detalhes").with(admin()).contentType(JSON).content("{\"secretariaId\":999999}")).andExpect(status().isNotFound());
        // o dono le (so leitura) e nao ve quem atualizou
        mvc.perform(get("/solicitacoes/" + id + "/detalhes").with(como(dono))).andExpect(jsonPath("$.secretariaNome").value("Secretaria de Obras"))
                .andExpect(jsonPath("$.justificativaRecusa").value("Fora da area de atuacao")).andExpect(jsonPath("$.atualizadoPor").doesNotExist());
        // o dono edita os campos dele e os da equipe continuam como estavam
        salvarDetalhes(dono, id, "{\"nivelRisco\":\"ALTO\"}", 200);
        mvc.perform(get("/solicitacoes/" + id + "/detalhes").with(como(dono))).andExpect(jsonPath("$.nivelRisco").value("ALTO"))
                .andExpect(jsonPath("$.secretariaNome").value("Secretaria de Obras")).andExpect(jsonPath("$.justificativaRecusa").value("Fora da area de atuacao"));
        // o historico mostra quem mudou cada campo
        mvc.perform(get("/solicitacoes/" + id + "/alteracoes").with(admin())).andExpect(jsonPath("$[?(@.campo=='Secretaria responsável')].valorNovo").value("Secretaria de Obras"))
                .andExpect(jsonPath("$[?(@.campo=='Secretaria responsável')].autor").value(ADMIN_EMAIL));
    }

    @Test
    void ocorrenciaEncerradaTravaODonoMasNaoAEquipe() throws Exception {
        Pessoa dono = novaPessoa("dono");
        Solicitacao s = abrir(dono, "Rua A, 10", Prioridade.MEDIA);
        Long id = s.getId();
        salvarDetalhes(dono, id, "{\"nivelRisco\":\"ALTO\"}", 200);
        Solicitacao x = solicitacaoRepository.findById(id).orElseThrow();
        x.setStatus(StatusSolicitacao.ENCERRADA);
        solicitacaoRepository.save(x);
        salvarDetalhes(dono, id, "{\"nivelRisco\":\"BAIXO\"}", 400);
        mvc.perform(get("/solicitacoes/" + id + "/detalhes").with(como(dono))).andExpect(jsonPath("$.editavel").value(false)).andExpect(jsonPath("$.nivelRisco").value("ALTO"));
        mvc.perform(put("/solicitacoes/" + id + "/detalhes").with(admin()).contentType(JSON).content("{\"nivelRisco\":\"BAIXO\"}")).andExpect(status().isOk());
        mvc.perform(get("/solicitacoes/" + id + "/detalhes").with(admin())).andExpect(jsonPath("$.editavel").value(true)).andExpect(jsonPath("$.nivelRisco").value("BAIXO"));
    }

    @Test
    void historicoDeAlteracoesESoDaEquipe() throws Exception {
        Pessoa dono = novaPessoa("dono");
        Solicitacao s = abrir(dono, "Rua A, 10", Prioridade.MEDIA);
        mvc.perform(get("/solicitacoes/" + s.getId() + "/alteracoes").with(como(dono))).andExpect(status().isForbidden());
        mvc.perform(get("/solicitacoes/" + s.getId() + "/alteracoes")).andExpect(status().isUnauthorized());
        mvc.perform(get("/solicitacoes/" + s.getId() + "/alteracoes").with(admin())).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/solicitacoes/999999/alteracoes").with(admin())).andExpect(status().isNotFound());
    }

    @Test
    void ligarOcorrenciaAUmaInfraestruturaFicaNoHistorico() throws Exception {
        Pessoa dono = novaPessoa("dono");
        Solicitacao s = abrir(dono, "Rua A, 10", Prioridade.MEDIA);
        Long infra = criar("/infraestruturas", "{\"tipo\":\"POSTE_ILUMINACAO\"}");
        String url = "/solicitacoes/" + s.getId() + "/infraestrutura";
        mvc.perform(patch(url).with(admin()).contentType(JSON).content("{\"infraestruturaId\":" + infra + "}")).andExpect(status().isOk());
        mvc.perform(patch(url).with(admin()).contentType(JSON).content("{\"infraestruturaId\":" + infra + "}")).andExpect(status().isOk()); // igual: nao repete
        mvc.perform(get("/solicitacoes/" + s.getId() + "/alteracoes").with(admin())).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].campo").value("Infraestrutura")).andExpect(jsonPath("$[0].valorNovo").value("POSTE-0001")).andExpect(jsonPath("$[0].valorAnterior").isEmpty())
                .andExpect(jsonPath("$[0].autor").value(ADMIN_EMAIL));
        mvc.perform(patch(url).with(admin()).contentType(JSON).content("{\"infraestruturaId\":null}")).andExpect(status().isOk());
        mvc.perform(get("/solicitacoes/" + s.getId() + "/alteracoes").with(admin())).andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].valorAnterior").value("POSTE-0001")).andExpect(jsonPath("$[0].valorNovo").isEmpty());
    }

    // ---------- fotos antes e depois ----------

    @Test
    void soAEquipeMarcaFotoComoAntesOuDepois() throws Exception {
        Pessoa dono = novaPessoa("dono");
        Solicitacao s = abrir(dono, "Rua A, 10", Prioridade.MEDIA);
        String base = "/solicitacoes/" + s.getId() + "/anexos";
        mvc.perform(multipart(base).file(new MockMultipartFile("arquivo", "sem-marca.png", "image/png", PNG)).with(como(dono))).andExpect(status().isCreated());
        mvc.perform(multipart(base).file(new MockMultipartFile("arquivo", "do-dono.png", "image/png", PNG)).param("momento", "ANTES").with(como(dono))).andExpect(status().isForbidden());
        mvc.perform(multipart(base).file(new MockMultipartFile("arquivo", "depois.png", "image/png", PNG)).param("momento", "DEPOIS").with(admin())).andExpect(status().isCreated());
        mvc.perform(multipart(base).file(new MockMultipartFile("arquivo", "x.png", "image/png", PNG)).param("momento", "TALVEZ").with(admin())).andExpect(status().isBadRequest());
        mvc.perform(get(base).with(como(dono))).andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[?(@.nome=='depois.png')].momento").value("DEPOIS")).andExpect(jsonPath("$[?(@.nome=='depois.png')].momentoRotulo").value("Depois"))
                .andExpect(jsonPath("$[?(@.nome=='sem-marca.png')].momento").isEmpty());
        // marcar uma foto que ja existe
        Long semMarca = anexoRepository.findAll().stream().filter(a -> a.getNomeOriginal().equals("sem-marca.png")).findFirst().orElseThrow().getId();
        mvc.perform(patch("/anexos/" + semMarca + "/momento").with(como(dono)).contentType(JSON).content("{\"momento\":\"ANTES\"}")).andExpect(status().isForbidden());
        mvc.perform(patch("/anexos/" + semMarca + "/momento").with(admin()).contentType(JSON).content("{\"momento\":\"ANTES\"}")).andExpect(status().isOk()).andExpect(jsonPath("$.momento").value("ANTES"));
        mvc.perform(patch("/anexos/" + semMarca + "/momento").with(admin()).contentType(JSON).content("{\"momento\":\"XPTO\"}")).andExpect(status().isBadRequest());
        mvc.perform(patch("/anexos/999999/momento").with(admin()).contentType(JSON).content("{\"momento\":\"ANTES\"}")).andExpect(status().isNotFound());
        mvc.perform(get(base).with(como(dono))).andExpect(jsonPath("$[?(@.nome=='sem-marca.png')].momento").value("ANTES"));
        // remover a marca
        mvc.perform(patch("/anexos/" + semMarca + "/momento").with(admin()).contentType(JSON).content("{\"momento\":null}")).andExpect(status().isOk()).andExpect(jsonPath("$.momento").isEmpty());
        mvc.perform(patch("/anexos/" + semMarca + "/momento").contentType(JSON).content("{\"momento\":\"ANTES\"}")).andExpect(status().isUnauthorized());
    }

    // ---------- registros relacionados ----------

    @Test
    void relacionadosSaoSoDaEquipe() throws Exception {
        Pessoa morador = novaPessoa("mor");
        Bairro b = bairro("Centro");
        Obra o = new Obra(); o.setTitulo("Obra Um"); obraRepository.save(o);
        Secretaria sec = secretaria("Secretaria Um", true);
        Solicitacao s = abrir(morador, "Rua A, 10", Prioridade.MEDIA);
        for (String url : new String[]{"/bairros/" + b.getId() + "/relacionados", "/obras/" + o.getId() + "/relacionados",
                "/secretarias/" + sec.getId() + "/relacionados", "/solicitacoes/" + s.getId() + "/relacionados"}) {
            mvc.perform(get(url).with(como(morador))).andExpect(status().isForbidden());
            mvc.perform(get(url)).andExpect(status().isUnauthorized());
            mvc.perform(get(url).with(admin())).andExpect(status().isOk());
        }
        for (String url : new String[]{"/bairros/999999/relacionados", "/obras/999999/relacionados", "/secretarias/999999/relacionados", "/solicitacoes/999999/relacionados"}) {
            mvc.perform(get(url).with(admin())).andExpect(status().isNotFound());
        }
        // o GET simples desses modulos continua aberto aos moradores (a regra nova so vale para /relacionados)
        mvc.perform(get("/bairros").with(como(morador))).andExpect(status().isOk());
    }

    @Test
    void relacionadosDoBairro() throws Exception {
        Pessoa morador = novaPessoa("mor");
        Bairro b = bairro("Centro");
        Bairro outro = bairro("Mooca");
        Solicitacao s = ocorrenciaNoBairro(morador, "Rua A, 10", b);
        ocorrenciaNoBairro(morador, "Rua B, 20", outro);
        Obra o = new Obra(); o.setTitulo("Obra do Centro"); o.setBairro(b); obraRepository.save(o);
        Equipamento e = new Equipamento(); e.setNome("Escola do Centro"); e.setCategoria(CategoriaEquipamento.ESCOLA); e.setBairro(b); equipamentoRepository.save(e);
        Long fisc = criar("/fiscalizacoes", "{\"dataHora\":\"" + quando(1) + "\",\"local\":\"Rua A, 10\",\"tipo\":\"OUTRA\",\"descricao\":\"Algo irregular\",\"bairroId\":" + b.getId() + "}");
        Long infra = criar("/infraestruturas", "{\"tipo\":\"BUEIRO\",\"bairroId\":" + b.getId() + "}");
        criar("/programacao", "{\"titulo\":\"Poda no Centro\",\"tipo\":\"PODA\",\"dataPrevista\":\"" + dia(3) + "\",\"bairroId\":" + b.getId() + "}");
        criar("/avisos", "{\"titulo\":\"Aviso do Centro\",\"descricao\":\"texto do aviso\",\"categoria\":\"OBRAS\",\"publicado\":true,\"bairroIds\":[" + b.getId() + "]}");

        mvc.perform(get("/bairros/" + b.getId() + "/relacionados").with(admin())).andExpect(status().isOk())
                .andExpect(jsonPath("$.origem.tipo").value("BAIRRO")).andExpect(jsonPath("$.origem.id").value(b.getId())).andExpect(jsonPath("$.origem.titulo").value("Centro"))
                .andExpect(jsonPath("$.grupos.length()").value(7))
                .andExpect(jsonPath("$.grupos[0].chave").value("ocorrencias")).andExpect(jsonPath("$.grupos[0].total").value(1))
                .andExpect(jsonPath("$.grupos[0].itens[0].tipo").value("SOLICITACAO")).andExpect(jsonPath("$.grupos[0].itens[0].id").value(s.getId()))
                .andExpect(jsonPath("$.grupos[0].itens[0].titulo").value(containsString("#URB-")))
                .andExpect(jsonPath("$.grupos[1].chave").value("obras")).andExpect(jsonPath("$.grupos[1].total").value(1)).andExpect(jsonPath("$.grupos[1].itens[0].titulo").value("Obra do Centro"))
                .andExpect(jsonPath("$.grupos[2].chave").value("equipamentos")).andExpect(jsonPath("$.grupos[2].total").value(1)).andExpect(jsonPath("$.grupos[2].itens[0].titulo").value("Escola do Centro"))
                .andExpect(jsonPath("$.grupos[3].chave").value("fiscalizacoes")).andExpect(jsonPath("$.grupos[3].total").value(1)).andExpect(jsonPath("$.grupos[3].itens[0].id").value(fisc))
                .andExpect(jsonPath("$.grupos[4].chave").value("infraestruturas")).andExpect(jsonPath("$.grupos[4].total").value(1)).andExpect(jsonPath("$.grupos[4].itens[0].id").value(infra))
                .andExpect(jsonPath("$.grupos[5].chave").value("atividades")).andExpect(jsonPath("$.grupos[5].total").value(1)).andExpect(jsonPath("$.grupos[5].itens[0].titulo").value("Poda no Centro"))
                .andExpect(jsonPath("$.grupos[6].chave").value("avisos")).andExpect(jsonPath("$.grupos[6].total").value(1)).andExpect(jsonPath("$.grupos[6].itens[0].tipo").value("AVISO"));
        // bairro sem nada: todos os grupos vazios
        mvc.perform(get("/bairros/" + bairro("Vazio").getId() + "/relacionados").with(admin())).andExpect(jsonPath("$.grupos[0].total").value(0)).andExpect(jsonPath("$.grupos[0].itens.length()").value(0))
                .andExpect(jsonPath("$.grupos[1].total").value(0));
    }

    @Test
    void relacionadosDaObra() throws Exception {
        Obra o = new Obra(); o.setTitulo("Recapeamento"); obraRepository.save(o);
        Obra outra = new Obra(); outra.setTitulo("Outra obra"); obraRepository.save(outra);
        criar("/materiais", "{\"material\":\"Asfalto\",\"quantidade\":2.5,\"unidade\":\"m3\",\"custoUnitario\":10.10,\"dataUtilizacao\":\"" + dia(0) + "\",\"obraId\":" + o.getId() + "}");
        criar("/materiais", "{\"material\":\"Brita\",\"quantidade\":1,\"unidade\":\"m3\",\"custoUnitario\":5,\"dataUtilizacao\":\"" + dia(0) + "\",\"obraId\":" + outra.getId() + "}");
        mvc.perform(multipart("/documentos").file(new MockMultipartFile("arquivo", "alvara.pdf", "application/pdf", PDF)).param("categoria", "AUTORIZACAO").param("titulo", "Alvara")
                .param("tipoEntidade", "OBRA").param("entidadeId", String.valueOf(o.getId())).with(admin())).andExpect(status().isCreated());
        Long infra = criar("/infraestruturas", "{\"tipo\":\"POSTE_ILUMINACAO\"}");
        criar("/infraestruturas/" + infra + "/intervencoes", "{\"data\":\"" + dia(-1) + "\",\"tipo\":\"REPARO\",\"descricao\":\"Troca da luminaria\",\"obraId\":" + o.getId() + "}");
        criar("/avisos", "{\"titulo\":\"Aviso da obra\",\"descricao\":\"texto do aviso\",\"categoria\":\"OBRAS\",\"publicado\":true,\"obraId\":" + o.getId() + "}");

        mvc.perform(get("/obras/" + o.getId() + "/relacionados").with(admin())).andExpect(status().isOk())
                .andExpect(jsonPath("$.origem.tipo").value("OBRA")).andExpect(jsonPath("$.origem.titulo").value("Recapeamento")).andExpect(jsonPath("$.grupos.length()").value(4))
                .andExpect(jsonPath("$.grupos[0].chave").value("materiais")).andExpect(jsonPath("$.grupos[0].total").value(1)).andExpect(jsonPath("$.grupos[0].resumo").value(containsString("25,25")))
                .andExpect(jsonPath("$.grupos[0].itens[0].titulo").value(containsString("Asfalto")))
                .andExpect(jsonPath("$.grupos[1].chave").value("documentos")).andExpect(jsonPath("$.grupos[1].total").value(1)).andExpect(jsonPath("$.grupos[1].itens[0].titulo").value("Alvara"))
                .andExpect(jsonPath("$.grupos[2].chave").value("intervencoes")).andExpect(jsonPath("$.grupos[2].total").value(1))
                .andExpect(jsonPath("$.grupos[2].itens[0].tipo").value("INFRAESTRUTURA")).andExpect(jsonPath("$.grupos[2].itens[0].id").value(infra))
                .andExpect(jsonPath("$.grupos[3].chave").value("avisos")).andExpect(jsonPath("$.grupos[3].total").value(1));
    }

    @Test
    void relacionadosDaSecretaria() throws Exception {
        Secretaria sec = secretaria("Secretaria de Servicos", true);
        Secretaria outra = secretaria("Outra Secretaria", true);
        criar("/programacao", "{\"titulo\":\"Poda da secretaria\",\"tipo\":\"PODA\",\"dataPrevista\":\"" + dia(3) + "\",\"secretariaId\":" + sec.getId() + "}");
        criar("/programacao", "{\"titulo\":\"Poda da outra\",\"tipo\":\"PODA\",\"dataPrevista\":\"" + dia(3) + "\",\"secretariaId\":" + outra.getId() + "}");
        Obra o = new Obra(); o.setTitulo("Obra da secretaria"); o.setSecretaria(sec); obraRepository.save(o);
        Equipamento e = new Equipamento(); e.setNome("Equipamento da secretaria"); e.setCategoria(CategoriaEquipamento.PRACA); e.setSecretaria(sec); equipamentoRepository.save(e);
        criar("/avisos", "{\"titulo\":\"Aviso da secretaria\",\"descricao\":\"texto do aviso\",\"categoria\":\"GERAL\",\"publicado\":true,\"secretariaId\":" + sec.getId() + "}");
        criar("/servicos-publicos", "{\"nome\":\"Servico da secretaria\",\"secretariaId\":" + sec.getId() + "}");

        mvc.perform(get("/secretarias/" + sec.getId() + "/relacionados").with(admin())).andExpect(status().isOk())
                .andExpect(jsonPath("$.origem.tipo").value("SECRETARIA")).andExpect(jsonPath("$.grupos.length()").value(5))
                .andExpect(jsonPath("$.grupos[0].chave").value("atividades")).andExpect(jsonPath("$.grupos[0].total").value(1)).andExpect(jsonPath("$.grupos[0].itens[0].titulo").value("Poda da secretaria"))
                .andExpect(jsonPath("$.grupos[1].chave").value("obras")).andExpect(jsonPath("$.grupos[1].total").value(1)).andExpect(jsonPath("$.grupos[1].itens[0].titulo").value("Obra da secretaria"))
                .andExpect(jsonPath("$.grupos[2].chave").value("equipamentos")).andExpect(jsonPath("$.grupos[2].total").value(1))
                .andExpect(jsonPath("$.grupos[3].chave").value("avisos")).andExpect(jsonPath("$.grupos[3].total").value(1))
                .andExpect(jsonPath("$.grupos[4].chave").value("servicos")).andExpect(jsonPath("$.grupos[4].total").value(1));
    }

    @Test
    void relacionadosDaOcorrencia() throws Exception {
        Pessoa morador = novaPessoa("mor");
        Solicitacao s = abrir(morador, "Rua A, 10", Prioridade.MEDIA);
        Long infra = criar("/infraestruturas", "{\"tipo\":\"POSTE_ILUMINACAO\"}");
        mvc.perform(patch("/solicitacoes/" + s.getId() + "/infraestrutura").with(admin()).contentType(JSON).content("{\"infraestruturaId\":" + infra + "}")).andExpect(status().isOk());
        Long fisc = criar("/fiscalizacoes", "{\"dataHora\":\"" + quando(1) + "\",\"local\":\"Rua A, 10\",\"tipo\":\"OUTRA\",\"descricao\":\"Algo irregular\"}");
        mvc.perform(patch("/fiscalizacoes/" + fisc + "/ocorrencia").with(admin()).contentType(JSON).content("{\"solicitacaoId\":" + s.getId() + "}")).andExpect(status().isOk());
        Long interv = criar("/infraestruturas/" + infra + "/intervencoes", "{\"data\":\"" + dia(-1) + "\",\"tipo\":\"REPARO\",\"descricao\":\"Troca da luminaria\",\"solicitacaoId\":" + s.getId() + "}");
        criar("/materiais", "{\"material\":\"Lampada\",\"quantidade\":2.5,\"unidade\":\"un\",\"custoUnitario\":10.10,\"dataUtilizacao\":\"" + dia(0) + "\",\"intervencaoId\":" + interv + "}");

        mvc.perform(get("/solicitacoes/" + s.getId() + "/relacionados").with(admin())).andExpect(status().isOk())
                .andExpect(jsonPath("$.origem.tipo").value("SOLICITACAO")).andExpect(jsonPath("$.origem.id").value(s.getId())).andExpect(jsonPath("$.grupos.length()").value(5))
                .andExpect(jsonPath("$.grupos[0].chave").value("infraestrutura")).andExpect(jsonPath("$.grupos[0].total").value(1)).andExpect(jsonPath("$.grupos[0].itens[0].titulo").value("POSTE-0001"))
                .andExpect(jsonPath("$.grupos[1].chave").value("fiscalizacoes")).andExpect(jsonPath("$.grupos[1].total").value(1)).andExpect(jsonPath("$.grupos[1].itens[0].id").value(fisc))
                .andExpect(jsonPath("$.grupos[2].chave").value("intervencoes")).andExpect(jsonPath("$.grupos[2].total").value(1))
                .andExpect(jsonPath("$.grupos[3].chave").value("materiais")).andExpect(jsonPath("$.grupos[3].total").value(1)).andExpect(jsonPath("$.grupos[3].resumo").value(containsString("25,25")))
                .andExpect(jsonPath("$.grupos[4].chave").value("mesmoProblema")).andExpect(jsonPath("$.grupos[4].total").value(0));
        // ocorrencia sem nada ligado
        Solicitacao outra = abrir(morador, "Rua B, 20", Prioridade.MEDIA);
        mvc.perform(get("/solicitacoes/" + outra.getId() + "/relacionados").with(admin())).andExpect(jsonPath("$.grupos[0].total").value(0)).andExpect(jsonPath("$.grupos[3].resumo").isEmpty());
    }
}

package com.projeto.problemasurbanos;

import com.projeto.problemasurbanos.entity.Bairro;
import com.projeto.problemasurbanos.entity.CategoriaEquipamento;
import com.projeto.problemasurbanos.entity.Equipamento;
import com.projeto.problemasurbanos.entity.Equipe;
import com.projeto.problemasurbanos.entity.Obra;
import com.projeto.problemasurbanos.entity.Pessoa;
import com.projeto.problemasurbanos.entity.Prioridade;
import com.projeto.problemasurbanos.entity.Problema;
import com.projeto.problemasurbanos.entity.Secretaria;
import com.projeto.problemasurbanos.entity.Solicitacao;
import com.projeto.problemasurbanos.entity.StatusObra;
import com.projeto.problemasurbanos.entity.StatusSolicitacao;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Parte 3b da expansao: programacao de servicos (lista e calendario) e a pagina "Meu bairro". */
class ProgramacaoMeuBairroTest extends TesteBase {

    private static final MediaType JSON = MediaType.APPLICATION_JSON;

    // ---------- fabricas ----------

    private Bairro bairro(String nome, boolean ativo) {
        Bairro b = new Bairro();
        b.setNome(nome);
        b.setAtivo(ativo);
        return bairroRepository.save(b);
    }

    private Equipe equipe(String nome, boolean ativa) {
        Equipe e = new Equipe();
        e.setNome(nome);
        e.setAtiva(ativa);
        return equipeRepository.save(e);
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

    private String atividadeJson(String titulo, int dataPrevista, String extra) {
        return "{\"titulo\":\"" + titulo + "\",\"tipo\":\"PODA\",\"dataPrevista\":\"" + dia(dataPrevista) + "\"" + extra + "}";
    }

    private Long atividade(String titulo, int dataPrevista, String extra) throws Exception {
        MvcResult r = mvc.perform(post("/programacao").with(admin()).contentType(JSON).content(atividadeJson(titulo, dataPrevista, extra)))
                .andExpect(status().isCreated()).andReturn();
        return Long.valueOf(com.jayway.jsonpath.JsonPath.read(r.getResponse().getContentAsString(), "$.id").toString());
    }

    private Solicitacao ocorrenciaNoBairro(Pessoa p, String local, Bairro b) {
        Solicitacao s = abrir(p, local, Prioridade.MEDIA);
        Problema pr = s.getProblema();
        pr.setBairroOficial(b);
        problemaRepository.save(pr);
        return s;
    }

    private void encerrar(Solicitacao s, int diasAtras) {
        Solicitacao x = solicitacaoRepository.findById(s.getId()).orElseThrow();
        x.setStatus(StatusSolicitacao.ENCERRADA);
        x.setConcluidoEm(LocalDateTime.now().minusDays(diasAtras));
        solicitacaoRepository.save(x);
    }

    // ---------- programacao: permissoes e validacoes ----------

    @Test
    void moradorLeProgramacaoMasNaoGerencia() throws Exception {
        Pessoa morador = novaPessoa("mor");
        Long id = atividade("Poda na Rua A", 3, "");
        mvc.perform(get("/programacao").with(como(morador))).andExpect(status().isOk());
        mvc.perform(get("/programacao/" + id).with(como(morador))).andExpect(status().isOk());
        mvc.perform(get("/programacao/calendario?ano=2026&mes=11").with(como(morador))).andExpect(status().isOk());
        mvc.perform(post("/programacao").with(como(morador)).contentType(JSON).content(atividadeJson("Nova atividade", 1, ""))).andExpect(status().isForbidden());
        mvc.perform(put("/programacao/" + id).with(como(morador)).contentType(JSON).content(atividadeJson("Outro titulo", 1, ""))).andExpect(status().isForbidden());
        mvc.perform(patch("/programacao/" + id + "/situacao").with(como(morador)).contentType(JSON).content("{\"situacao\":\"CONCLUIDA\"}")).andExpect(status().isForbidden());
        mvc.perform(delete("/programacao/" + id).with(como(morador))).andExpect(status().isForbidden());
        mvc.perform(get("/programacao")).andExpect(status().isUnauthorized());
    }

    @Test
    void validacoesDaAtividade() throws Exception {
        Bairro inativo = bairro("Vila Velha", false);
        Equipe eqInativa = equipe("Equipe Parada", false);
        Secretaria secInativa = secretaria("Secretaria Parada", false);
        mvc.perform(post("/programacao").with(admin()).contentType(JSON).content("{\"tipo\":\"PODA\",\"dataPrevista\":\"" + dia(1) + "\"}")).andExpect(status().isBadRequest());
        mvc.perform(post("/programacao").with(admin()).contentType(JSON).content("{\"titulo\":\"Sem tipo\",\"dataPrevista\":\"" + dia(1) + "\"}")).andExpect(status().isBadRequest());
        mvc.perform(post("/programacao").with(admin()).contentType(JSON).content("{\"titulo\":\"Sem data\",\"tipo\":\"PODA\"}")).andExpect(status().isBadRequest());
        mvc.perform(post("/programacao").with(admin()).contentType(JSON).content(atividadeJson("Tipo ruim", 1, "").replace("PODA", "VOAR"))).andExpect(status().isBadRequest());
        mvc.perform(post("/programacao").with(admin()).contentType(JSON).content(atividadeJson("Prazo antes", 5, ",\"prazo\":\"" + dia(2) + "\""))).andExpect(status().isBadRequest());
        mvc.perform(post("/programacao").with(admin()).contentType(JSON).content(atividadeJson("Bairro inativo", 1, ",\"bairroId\":" + inativo.getId()))).andExpect(status().isBadRequest());
        mvc.perform(post("/programacao").with(admin()).contentType(JSON).content(atividadeJson("Equipe inativa", 1, ",\"equipeId\":" + eqInativa.getId()))).andExpect(status().isBadRequest());
        mvc.perform(post("/programacao").with(admin()).contentType(JSON).content(atividadeJson("Secretaria inativa", 1, ",\"secretariaId\":" + secInativa.getId()))).andExpect(status().isBadRequest());
        mvc.perform(post("/programacao").with(admin()).contentType(JSON).content(atividadeJson("Bairro inexistente", 1, ",\"bairroId\":999999"))).andExpect(status().isNotFound());
        assertEquals(0, atividadeRepository.count());
        // padroes: prioridade media, publica, programada
        mvc.perform(post("/programacao").with(admin()).contentType(JSON).content(atividadeJson("  Poda da praca  ", 2, ",\"local\":\"  Praca Central  \",\"observacoes\":\"   \"")))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.titulo").value("Poda da praca")).andExpect(jsonPath("$.local").value("Praca Central"))
                .andExpect(jsonPath("$.prioridade").value("MEDIA")).andExpect(jsonPath("$.publica").value(true))
                .andExpect(jsonPath("$.situacao").value("PROGRAMADA")).andExpect(jsonPath("$.tipoRotulo").value("Poda"))
                .andExpect(jsonPath("$.observacoes").doesNotExist()).andExpect(jsonPath("$.autor").value(ADMIN_EMAIL)).andExpect(jsonPath("$.atrasada").value(false));
    }

    // ---------- programacao: o que o morador ve ----------

    @Test
    void moradorNaoVeInternoNemCanceladasNemNaoPublicas() throws Exception {
        Pessoa morador = novaPessoa("mor");
        Equipe eq = equipe("Equipe Verde", true);
        Long aberta = atividade("Publica", 2, ",\"equipeId\":" + eq.getId() + ",\"responsavel\":\"Joao\",\"observacoes\":\"nota interna\"");
        Long interna = atividade("Interna", 2, ",\"publica\":false");
        Long cancelada = atividade("Cancelada", 2, "");
        mvc.perform(patch("/programacao/" + cancelada + "/situacao").with(admin()).contentType(JSON).content("{\"situacao\":\"CANCELADA\"}")).andExpect(status().isOk());

        mvc.perform(get("/programacao").with(como(morador))).andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.itens[0].titulo").value("Publica"))
                .andExpect(jsonPath("$.itens[0].responsavel").doesNotExist()).andExpect(jsonPath("$.itens[0].equipeNome").doesNotExist())
                .andExpect(jsonPath("$.itens[0].observacoes").doesNotExist()).andExpect(jsonPath("$.itens[0].autor").doesNotExist());
        mvc.perform(get("/programacao?todas=true").with(como(morador))).andExpect(jsonPath("$.total").value(1)); // "todas" so vale para a equipe
        mvc.perform(get("/programacao?situacao=CANCELADA").with(como(morador))).andExpect(jsonPath("$.total").value(0));
        mvc.perform(get("/programacao/" + interna).with(como(morador))).andExpect(status().isNotFound());
        mvc.perform(get("/programacao/" + cancelada).with(como(morador))).andExpect(status().isNotFound());
        mvc.perform(get("/programacao/" + aberta).with(como(morador))).andExpect(status().isOk()).andExpect(jsonPath("$.responsavel").doesNotExist());

        mvc.perform(get("/programacao?todas=true").with(admin())).andExpect(jsonPath("$.total").value(3));
        mvc.perform(get("/programacao").with(admin())).andExpect(jsonPath("$.total").value(1));
        mvc.perform(get("/programacao/" + aberta).with(admin())).andExpect(jsonPath("$.responsavel").value("Joao"))
                .andExpect(jsonPath("$.equipeNome").value("Equipe Verde")).andExpect(jsonPath("$.observacoes").value("nota interna"));
        mvc.perform(get("/programacao/" + interna).with(admin())).andExpect(status().isOk());
    }

    // ---------- programacao: situacao ----------

    @Test
    void transicoesDeSituacaoSaoValidadas() throws Exception {
        Long id = atividade("Atividade", 1, "");
        mvc.perform(patch("/programacao/" + id + "/situacao").with(admin()).contentType(JSON).content("{\"situacao\":\"PROGRAMADA\"}")).andExpect(status().isBadRequest()); // ja esta
        mvc.perform(patch("/programacao/" + id + "/situacao").with(admin()).contentType(JSON).content("{}")).andExpect(status().isBadRequest());
        mvc.perform(patch("/programacao/" + id + "/situacao").with(admin()).contentType(JSON).content("{\"situacao\":\"INEXISTENTE\"}")).andExpect(status().isBadRequest());
        mvc.perform(patch("/programacao/" + id + "/situacao").with(admin()).contentType(JSON).content("{\"situacao\":\"EM_ANDAMENTO\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.situacao").value("EM_ANDAMENTO")).andExpect(jsonPath("$.concluidaEm").doesNotExist());
        mvc.perform(patch("/programacao/" + id + "/situacao").with(admin()).contentType(JSON).content("{\"situacao\":\"PROGRAMADA\"}")).andExpect(status().isOk()); // pode voltar
        mvc.perform(patch("/programacao/" + id + "/situacao").with(admin()).contentType(JSON).content("{\"situacao\":\"CONCLUIDA\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.situacao").value("CONCLUIDA")).andExpect(jsonPath("$.concluidaEm").exists());
        // finais: nao reabre, nao edita
        for (String destino : new String[]{"PROGRAMADA", "EM_ANDAMENTO", "CANCELADA"}) {
            mvc.perform(patch("/programacao/" + id + "/situacao").with(admin()).contentType(JSON).content("{\"situacao\":\"" + destino + "\"}")).andExpect(status().isBadRequest());
        }
        mvc.perform(put("/programacao/" + id).with(admin()).contentType(JSON).content(atividadeJson("Editada", 1, ""))).andExpect(status().isBadRequest());
        mvc.perform(patch("/programacao/999999/situacao").with(admin()).contentType(JSON).content("{\"situacao\":\"CONCLUIDA\"}")).andExpect(status().isNotFound());
    }

    @Test
    void atrasoEIndicadorCalculadoNaoSituacao() throws Exception {
        Long vencida = atividade("Vencida", -5, "");
        Long comPrazo = atividade("Vencida mas com prazo", -5, ",\"prazo\":\"" + dia(3) + "\"");
        Long futura = atividade("Futura", 4, "");
        Long vencidaConcluida = atividade("Vencida e concluida", -5, "");
        mvc.perform(patch("/programacao/" + vencidaConcluida + "/situacao").with(admin()).contentType(JSON).content("{\"situacao\":\"CONCLUIDA\"}")).andExpect(status().isOk());
        mvc.perform(get("/programacao/" + vencida).with(admin())).andExpect(jsonPath("$.atrasada").value(true)).andExpect(jsonPath("$.situacao").value("PROGRAMADA"));
        mvc.perform(get("/programacao/" + comPrazo).with(admin())).andExpect(jsonPath("$.atrasada").value(false));
        mvc.perform(get("/programacao/" + futura).with(admin())).andExpect(jsonPath("$.atrasada").value(false));
        mvc.perform(get("/programacao/" + vencidaConcluida).with(admin())).andExpect(jsonPath("$.atrasada").value(false));
        // em andamento e vencida continua atrasada; nenhuma mudanca de situacao "devolve" nada sozinha
        mvc.perform(patch("/programacao/" + vencida + "/situacao").with(admin()).contentType(JSON).content("{\"situacao\":\"EM_ANDAMENTO\"}"))
                .andExpect(jsonPath("$.situacao").value("EM_ANDAMENTO")).andExpect(jsonPath("$.atrasada").value(true));
    }

    @Test
    void edicaoEExclusao() throws Exception {
        Bairro b = bairro("Centro", true);
        Equipe eq = equipe("Equipe A", true);
        Long id = atividade("Original", 1, "");
        mvc.perform(put("/programacao/" + id).with(admin()).contentType(JSON)
                        .content(atividadeJson("Editada", 3, ",\"bairroId\":" + b.getId() + ",\"equipeId\":" + eq.getId() + ",\"prioridade\":\"ALTA\",\"publica\":false")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.titulo").value("Editada")).andExpect(jsonPath("$.bairroNome").value("Centro"))
                .andExpect(jsonPath("$.prioridade").value("ALTA")).andExpect(jsonPath("$.publica").value(false)).andExpect(jsonPath("$.dataPrevista").value(dia(3)));
        // em andamento e concluida ficam no historico; programada e cancelada podem sair
        mvc.perform(patch("/programacao/" + id + "/situacao").with(admin()).contentType(JSON).content("{\"situacao\":\"EM_ANDAMENTO\"}")).andExpect(status().isOk());
        mvc.perform(delete("/programacao/" + id).with(admin())).andExpect(status().isBadRequest());
        mvc.perform(patch("/programacao/" + id + "/situacao").with(admin()).contentType(JSON).content("{\"situacao\":\"CANCELADA\"}")).andExpect(status().isOk());
        mvc.perform(delete("/programacao/" + id).with(admin())).andExpect(status().isNoContent());
        Long outra = atividade("Outra", 1, "");
        mvc.perform(delete("/programacao/" + outra).with(admin())).andExpect(status().isNoContent());
        mvc.perform(delete("/programacao/" + outra).with(admin())).andExpect(status().isNotFound());
    }

    // ---------- programacao: lista e calendario ----------

    @Test
    void filtrosPaginacaoEOrdem() throws Exception {
        Bairro a = bairro("Bairro A", true);
        Equipe eq = equipe("Equipe 1", true);
        atividade("Terceira", 9, ",\"local\":\"Rua das Acacias\"");
        atividade("Primeira", 1, ",\"bairroId\":" + a.getId() + ",\"equipeId\":" + eq.getId());
        atividade("Segunda", 5, "");
        mvc.perform(get("/programacao").with(admin())).andExpect(jsonPath("$.total").value(3)).andExpect(jsonPath("$.itens[0].titulo").value("Primeira"))
                .andExpect(jsonPath("$.itens[2].titulo").value("Terceira"));
        mvc.perform(get("/programacao?bairroId=" + a.getId()).with(admin())).andExpect(jsonPath("$.total").value(1));
        mvc.perform(get("/programacao?equipeId=" + eq.getId()).with(admin())).andExpect(jsonPath("$.total").value(1));
        mvc.perform(get("/programacao?tipo=PODA").with(admin())).andExpect(jsonPath("$.total").value(3));
        mvc.perform(get("/programacao?tipo=LIMPEZA").with(admin())).andExpect(jsonPath("$.total").value(0));
        mvc.perform(get("/programacao?situacao=PROGRAMADA").with(admin())).andExpect(jsonPath("$.total").value(3));
        mvc.perform(get("/programacao?busca=acacias").with(admin())).andExpect(jsonPath("$.total").value(1));
        mvc.perform(get("/programacao?de=" + dia(2) + "&ate=" + dia(6)).with(admin())).andExpect(jsonPath("$.total").value(1)).andExpect(jsonPath("$.itens[0].titulo").value("Segunda"));
        mvc.perform(get("/programacao?de=" + dia(5)).with(admin())).andExpect(jsonPath("$.total").value(2));
        mvc.perform(get("/programacao?de=" + dia(5) + "&ate=" + dia(1)).with(admin())).andExpect(status().isBadRequest());
        mvc.perform(get("/programacao?size=2&page=1").with(admin())).andExpect(jsonPath("$.itens.length()").value(1)).andExpect(jsonPath("$.totalPaginas").value(2));
    }

    @Test
    void calendarioTrazOMesInteiro() throws Exception {
        Pessoa morador = novaPessoa("mor");
        Bairro a = bairro("Bairro A", true);
        LocalDate hoje = LocalDate.now();
        LocalDate mesQueVem = hoje.plusMonths(1);
        atividade("Neste mes", 0, "");
        // atividade no primeiro e no ultimo dia do mes que vem
        mvc.perform(post("/programacao").with(admin()).contentType(JSON).content("{\"titulo\":\"Primeiro dia\",\"tipo\":\"LIMPEZA\",\"dataPrevista\":\"" + mesQueVem.withDayOfMonth(1) + "\",\"bairroId\":" + a.getId() + "}")).andExpect(status().isCreated());
        mvc.perform(post("/programacao").with(admin()).contentType(JSON).content("{\"titulo\":\"Ultimo dia\",\"tipo\":\"LIMPEZA\",\"dataPrevista\":\"" + mesQueVem.withDayOfMonth(mesQueVem.lengthOfMonth()) + "\"}")).andExpect(status().isCreated());
        mvc.perform(post("/programacao").with(admin()).contentType(JSON).content("{\"titulo\":\"Mes depois\",\"tipo\":\"LIMPEZA\",\"dataPrevista\":\"" + mesQueVem.plusMonths(1).withDayOfMonth(1) + "\"}")).andExpect(status().isCreated());
        String url = "/programacao/calendario?ano=" + mesQueVem.getYear() + "&mes=" + mesQueVem.getMonthValue();
        mvc.perform(get(url).with(como(morador))).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].titulo").value("Primeiro dia")).andExpect(jsonPath("$[1].titulo").value("Ultimo dia"));
        mvc.perform(get(url + "&bairroId=" + a.getId()).with(como(morador))).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/programacao/calendario?ano=" + hoje.getYear() + "&mes=" + hoje.getMonthValue()).with(admin())).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/programacao/calendario?ano=2026&mes=13").with(admin())).andExpect(status().isBadRequest());
        mvc.perform(get("/programacao/calendario?ano=2026").with(admin())).andExpect(status().isBadRequest());
    }

    @Test
    void bairroESecretariaComAtividadeNaoSaoExcluidos() throws Exception {
        Bairro b = bairro("Centro", true);
        Secretaria s = secretaria("Secretaria de Servicos", true);
        Long id = atividade("Atividade ligada", 1, ",\"bairroId\":" + b.getId() + ",\"secretariaId\":" + s.getId());
        mvc.perform(delete("/bairros/" + b.getId()).with(admin())).andExpect(status().isBadRequest());
        mvc.perform(delete("/secretarias/" + s.getId()).with(admin())).andExpect(status().isBadRequest());
        mvc.perform(delete("/programacao/" + id).with(admin())).andExpect(status().isNoContent());
        mvc.perform(delete("/secretarias/" + s.getId()).with(admin())).andExpect(status().isNoContent());
        mvc.perform(delete("/bairros/" + b.getId()).with(admin())).andExpect(status().isNoContent());
    }

    // ---------- meu bairro ----------

    @Test
    void meuBairroUsaOBairroDoPerfilOuOEscolhido() throws Exception {
        Bairro centro = bairro("Centro", true);
        Bairro mooca = bairro("Mooca", true);
        Pessoa semBairro = novaPessoa("sem");
        Pessoa doCentro = novaPessoa("cen");
        doCentro.setBairro(centro);
        pessoaRepository.save(doCentro);

        mvc.perform(get("/meu-bairro").with(como(semBairro))).andExpect(status().isBadRequest());
        mvc.perform(get("/meu-bairro").with(admin())).andExpect(status().isBadRequest());
        mvc.perform(get("/meu-bairro?bairroId=999999").with(como(semBairro))).andExpect(status().isNotFound());
        mvc.perform(get("/meu-bairro").with(como(doCentro))).andExpect(status().isOk()).andExpect(jsonPath("$.bairro.nome").value("Centro"));
        // consultar outro bairro e permitido
        mvc.perform(get("/meu-bairro?bairroId=" + mooca.getId()).with(como(doCentro))).andExpect(jsonPath("$.bairro.nome").value("Mooca"));
        mvc.perform(get("/meu-bairro?bairroId=" + centro.getId()).with(como(semBairro))).andExpect(jsonPath("$.bairro.nome").value("Centro"));
        mvc.perform(get("/meu-bairro?bairroId=" + centro.getId())).andExpect(status().isUnauthorized());
        // bairro vazio: tudo zerado, sem erro
        mvc.perform(get("/meu-bairro?bairroId=" + mooca.getId()).with(como(semBairro)))
                .andExpect(jsonPath("$.ocorrenciasAbertas").value(0)).andExpect(jsonPath("$.ocorrenciasResolvidasRecentes").value(0))
                .andExpect(jsonPath("$.abertasRecentes.length()").value(0)).andExpect(jsonPath("$.servicosProgramados.length()").value(0))
                .andExpect(jsonPath("$.obrasEmAndamento.length()").value(0)).andExpect(jsonPath("$.avisos.length()").value(0))
                .andExpect(jsonPath("$.totalEquipamentos").value(0)).andExpect(jsonPath("$.problemasRecorrentes.length()").value(0));
    }

    @Test
    void meuBairroMostraOcorrenciasSemDadosPessoais() throws Exception {
        Bairro centro = bairro("Centro", true);
        Bairro mooca = bairro("Mooca", true);
        Pessoa autor = novaPessoa("aut");
        Pessoa leitor = novaPessoa("lei");
        Solicitacao aberta1 = ocorrenciaNoBairro(autor, "Rua A, 10", centro);
        Solicitacao aberta2 = ocorrenciaNoBairro(autor, "Rua B, 20", centro);
        Solicitacao resolvida = ocorrenciaNoBairro(autor, "Rua C, 30", centro);
        Solicitacao resolvidaAntiga = ocorrenciaNoBairro(autor, "Rua D, 40", centro);
        ocorrenciaNoBairro(autor, "Rua E, 50", mooca);
        encerrar(resolvida, 3);
        encerrar(resolvidaAntiga, 45); // fora da janela de 30 dias

        MvcResult r = mvc.perform(get("/meu-bairro?bairroId=" + centro.getId()).with(como(leitor))).andExpect(status().isOk())
                .andExpect(jsonPath("$.ocorrenciasAbertas").value(2)).andExpect(jsonPath("$.ocorrenciasResolvidasRecentes").value(1))
                .andExpect(jsonPath("$.diasRecentes").value(30))
                .andExpect(jsonPath("$.abertasRecentes.length()").value(2))
                .andExpect(jsonPath("$.abertasRecentes[0].id").value(aberta2.getId())) // mais recente primeiro
                .andExpect(jsonPath("$.abertasRecentes[0].codigo").value(String.format("#URB-%04d", aberta2.getId())))
                .andExpect(jsonPath("$.resolvidasRecentes.length()").value(1)).andExpect(jsonPath("$.resolvidasRecentes[0].id").value(resolvida.getId()))
                .andExpect(jsonPath("$.resolvidasRecentes[0].status").value("ENCERRADA")).andReturn();
        String json = r.getResponse().getContentAsString();
        // nada que identifique quem abriu
        for (String proibido : new String[]{autor.getEmail(), autor.getNome(), "pessoa", "cpf", "telefone", "email"}) {
            assertFalse(json.toLowerCase().contains(proibido.toLowerCase()), "vazou: " + proibido);
        }
        assertTrue(aberta1.getId() < aberta2.getId());
    }

    @Test
    void meuBairroReuneServicosObrasAvisosEquipamentos() throws Exception {
        Bairro centro = bairro("Centro", true);
        Bairro mooca = bairro("Mooca", true);
        Pessoa leitor = novaPessoa("lei");
        // programacao: so publica, nao cancelada, nao finalizada e dentro dos proximos 30 dias
        atividade("Poda no Centro", 2, ",\"bairroId\":" + centro.getId());
        atividade("Interna no Centro", 2, ",\"bairroId\":" + centro.getId() + ",\"publica\":false");
        atividade("Longe demais", 40, ",\"bairroId\":" + centro.getId());
        atividade("Poda na Mooca", 2, ",\"bairroId\":" + mooca.getId());
        Long concluida = atividade("Ja concluida", 1, ",\"bairroId\":" + centro.getId());
        mvc.perform(patch("/programacao/" + concluida + "/situacao").with(admin()).contentType(JSON).content("{\"situacao\":\"CONCLUIDA\"}")).andExpect(status().isOk());
        // obras: so em andamento e publicas
        Obra emAndamento = new Obra(); emAndamento.setTitulo("Obra em andamento"); emAndamento.setBairro(centro); emAndamento.setStatus(StatusObra.EM_ANDAMENTO); emAndamento.setPublica(true); obraRepository.save(emAndamento);
        Obra interna = new Obra(); interna.setTitulo("Obra interna"); interna.setBairro(centro); interna.setStatus(StatusObra.EM_ANDAMENTO); interna.setPublica(false); obraRepository.save(interna);
        Obra planejada = new Obra(); planejada.setTitulo("Obra planejada"); planejada.setBairro(centro); planejada.setStatus(StatusObra.PLANEJADA); planejada.setPublica(true); obraRepository.save(planejada);
        // avisos: do bairro e da cidade toda, vigentes; fora do bairro e rascunho ficam de fora
        String aviso = "{\"titulo\":\"%s\",\"descricao\":\"texto do aviso\",\"categoria\":\"OBRAS\",\"inicio\":\"" + dia(-1) + "\",\"publicado\":%s%s}";
        mvc.perform(post("/avisos").with(admin()).contentType(JSON).content(String.format(aviso, "Aviso do Centro", "true", ",\"bairroIds\":[" + centro.getId() + "]"))).andExpect(status().isCreated());
        mvc.perform(post("/avisos").with(admin()).contentType(JSON).content(String.format(aviso, "Aviso da cidade toda", "true", ""))).andExpect(status().isCreated());
        mvc.perform(post("/avisos").with(admin()).contentType(JSON).content(String.format(aviso, "Aviso da Mooca", "true", ",\"bairroIds\":[" + mooca.getId() + "]"))).andExpect(status().isCreated());
        mvc.perform(post("/avisos").with(admin()).contentType(JSON).content(String.format(aviso, "Rascunho do Centro", "false", ",\"bairroIds\":[" + centro.getId() + "]"))).andExpect(status().isCreated());
        // equipamentos ativos do bairro
        for (String nome : new String[]{"Escola Um", "Escola Dois"}) {
            Equipamento e = new Equipamento(); e.setNome(nome); e.setCategoria(CategoriaEquipamento.ESCOLA); e.setBairro(centro); equipamentoRepository.save(e);
        }
        Equipamento inativo = new Equipamento(); inativo.setNome("Escola Fechada"); inativo.setCategoria(CategoriaEquipamento.ESCOLA); inativo.setBairro(centro); inativo.setAtivo(false); equipamentoRepository.save(inativo);

        mvc.perform(get("/meu-bairro?bairroId=" + centro.getId()).with(como(leitor))).andExpect(status().isOk())
                .andExpect(jsonPath("$.servicosProgramados.length()").value(1)).andExpect(jsonPath("$.servicosProgramados[0].titulo").value("Poda no Centro"))
                .andExpect(jsonPath("$.servicosProgramados[0].responsavel").doesNotExist())
                .andExpect(jsonPath("$.obrasEmAndamento.length()").value(1)).andExpect(jsonPath("$.obrasEmAndamento[0].titulo").value("Obra em andamento"))
                .andExpect(jsonPath("$.avisos.length()").value(2))
                .andExpect(jsonPath("$.totalEquipamentos").value(2)).andExpect(jsonPath("$.equipamentos.length()").value(2));
        mvc.perform(get("/meu-bairro?bairroId=" + mooca.getId()).with(como(leitor)))
                .andExpect(jsonPath("$.servicosProgramados.length()").value(1)).andExpect(jsonPath("$.avisos.length()").value(2)).andExpect(jsonPath("$.obrasEmAndamento.length()").value(0));
    }

    @Test
    void meuBairroApontaCategoriasQueSeRepetem() throws Exception {
        Bairro centro = bairro("Centro", true);
        Pessoa autor = novaPessoa("aut");
        Pessoa leitor = novaPessoa("lei");
        // 3 ocorrencias da mesma categoria e 1 de outra: so a que se repete (2 ou mais) aparece
        for (int i = 0; i < 3; i++) {
            Solicitacao s = ocorrenciaNoBairro(autor, "Rua " + i + ", 10", centro);
            Problema p = s.getProblema();
            p.setCategoria("BURACO");
            problemaRepository.save(p);
        }
        Solicitacao outra = ocorrenciaNoBairro(autor, "Rua Z, 99", centro);
        Problema po = outra.getProblema();
        po.setCategoria("ILUMINACAO");
        problemaRepository.save(po);
        // uma ocorrencia antiga (fora dos 90 dias) nao conta
        Solicitacao antiga = ocorrenciaNoBairro(autor, "Rua Y, 98", centro);
        antiga.getProblema().setCategoria("ILUMINACAO");
        problemaRepository.save(antiga.getProblema());
        Solicitacao x = solicitacaoRepository.findById(antiga.getId()).orElseThrow();
        x.setDataAbertura(LocalDateTime.now().minusDays(120));
        solicitacaoRepository.save(x);

        mvc.perform(get("/meu-bairro?bairroId=" + centro.getId()).with(como(leitor))).andExpect(status().isOk())
                .andExpect(jsonPath("$.diasRecorrencia").value(90))
                .andExpect(jsonPath("$.problemasRecorrentes.length()").value(1))
                .andExpect(jsonPath("$.problemasRecorrentes[0].categoria").value("BURACO"))
                .andExpect(jsonPath("$.problemasRecorrentes[0].quantidade").value(3));
    }
}

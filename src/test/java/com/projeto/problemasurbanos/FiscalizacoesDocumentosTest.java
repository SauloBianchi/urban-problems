package com.projeto.problemasurbanos;

import com.projeto.problemasurbanos.dto.PessoaRequestDTO;
import com.projeto.problemasurbanos.entity.Bairro;
import com.projeto.problemasurbanos.entity.CategoriaEquipamento;
import com.projeto.problemasurbanos.entity.Equipamento;
import com.projeto.problemasurbanos.entity.Obra;
import com.projeto.problemasurbanos.entity.Pessoa;
import com.projeto.problemasurbanos.entity.Prioridade;
import com.projeto.problemasurbanos.entity.Solicitacao;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Parte 4 da expansao: fiscalizacoes (vistorias) e a aba administrativa de documentos e laudos. */
class FiscalizacoesDocumentosTest extends TesteBase {

    private static final MediaType JSON = MediaType.APPLICATION_JSON;
    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0x10, 'J', 'F', 'I', 'F', 0};
    private static final byte[] PDF = "%PDF-1.4\n1 0 obj\n<<>>\nendobj\n".getBytes(StandardCharsets.US_ASCII);

    @Value("${app.uploads}") private String pastaUploads;

    // ---------- fabricas ----------

    private Bairro bairro(String nome, boolean ativo) {
        Bairro b = new Bairro();
        b.setNome(nome);
        b.setAtivo(ativo);
        return bairroRepository.save(b);
    }

    /** Cadastro de pessoa para o administrador dos testes (sem ele, gerar ocorrencia e recusado). */
    private Pessoa pessoaDoAdmin() {
        PessoaRequestDTO dto = new PessoaRequestDTO();
        dto.setNome("Admin de Teste");
        dto.setEmail(ADMIN_EMAIL);
        dto.setCpf("20000000001");
        dto.setTelefone("(11) 98412-7634");
        dto.setSenha(SENHA);
        return pessoaService.cadastrar(dto);
    }

    private String quando(int diasAtras) {
        return LocalDateTime.now().minusDays(diasAtras).minusHours(1).truncatedTo(ChronoUnit.SECONDS).toString();
    }

    private String dia(int deslocamento) {
        return LocalDate.now().plusDays(deslocamento).toString();
    }

    private String fiscJson(String local, int diasAtras, String extra) {
        return "{\"dataHora\":\"" + quando(diasAtras) + "\",\"local\":\"" + local + "\",\"tipo\":\"TERRENO_SEM_LIMPEZA\",\"descricao\":\"Mato alto e lixo acumulado no terreno\"" + extra + "}";
    }

    private Long fisc(String local, int diasAtras, String extra) throws Exception {
        MvcResult r = mvc.perform(post("/fiscalizacoes").with(admin()).contentType(JSON).content(fiscJson(local, diasAtras, extra)))
                .andExpect(status().isCreated()).andReturn();
        return Long.valueOf(com.jayway.jsonpath.JsonPath.read(r.getResponse().getContentAsString(), "$.id").toString());
    }

    private void resultado(Long id, String json, int esperado) throws Exception {
        mvc.perform(patch("/fiscalizacoes/" + id + "/resultado").with(admin()).contentType(JSON).content(json)).andExpect(status().is(esperado));
    }

    private Long enviar(String url, byte[] bytes, String nome, String tipo, String categoria, String publico, int esperado) throws Exception {
        MvcResult r = mvc.perform(multipart(url).file(new MockMultipartFile("arquivo", nome, tipo, bytes))
                        .param("categoria", categoria).param("publico", publico).with(admin()))
                .andExpect(status().is(esperado)).andReturn();
        return esperado == 201 ? Long.valueOf(com.jayway.jsonpath.JsonPath.read(r.getResponse().getContentAsString(), "$.id").toString()) : null;
    }

    private Long anexar(String tipoEntidade, Object entidadeId, byte[] bytes, String nome, String contentType, String categoria, String titulo, int esperado) throws Exception {
        var req = multipart("/documentos").file(new MockMultipartFile("arquivo", nome, contentType, bytes)).param("categoria", categoria).with(admin());
        if (tipoEntidade != null) req = req.param("tipoEntidade", tipoEntidade);
        if (entidadeId != null) req = req.param("entidadeId", String.valueOf(entidadeId));
        if (titulo != null) req = req.param("titulo", titulo);
        MvcResult r = mvc.perform(req).andExpect(status().is(esperado)).andReturn();
        return esperado == 201 ? Long.valueOf(com.jayway.jsonpath.JsonPath.read(r.getResponse().getContentAsString(), "$.id").toString()) : null;
    }

    // ---------- fiscalizacoes: permissoes e validacoes ----------

    @Test
    void moduloESoDaAdministracao() throws Exception {
        Pessoa morador = novaPessoa("mor");
        Long id = fisc("Rua das Flores, 100", 1, "");
        mvc.perform(get("/fiscalizacoes").with(como(morador))).andExpect(status().isForbidden());
        mvc.perform(get("/fiscalizacoes/" + id).with(como(morador))).andExpect(status().isForbidden());
        mvc.perform(post("/fiscalizacoes").with(como(morador)).contentType(JSON).content(fiscJson("Rua X, 1", 1, ""))).andExpect(status().isForbidden());
        mvc.perform(put("/fiscalizacoes/" + id).with(como(morador)).contentType(JSON).content(fiscJson("Rua Y, 2", 1, ""))).andExpect(status().isForbidden());
        mvc.perform(patch("/fiscalizacoes/" + id + "/resultado").with(como(morador)).contentType(JSON).content("{\"resultado\":\"REGULAR\"}")).andExpect(status().isForbidden());
        mvc.perform(post("/fiscalizacoes/" + id + "/providencias").with(como(morador)).contentType(JSON).content("{\"texto\":\"Notificar\"}")).andExpect(status().isForbidden());
        mvc.perform(post("/fiscalizacoes/" + id + "/ocorrencia").with(como(morador)).contentType(JSON).content("{\"categoria\":\"BURACO\"}")).andExpect(status().isForbidden());
        mvc.perform(delete("/fiscalizacoes/" + id).with(como(morador))).andExpect(status().isForbidden());
        mvc.perform(get("/documentos").with(como(morador))).andExpect(status().isForbidden());
        mvc.perform(get("/fiscalizacoes")).andExpect(status().isUnauthorized());
        mvc.perform(get("/fiscalizacoes").with(admin())).andExpect(status().isOk());
    }

    @Test
    void validacoesDaVistoria() throws Exception {
        Bairro inativo = bairro("Vila Velha", false);
        String ok = fiscJson("Rua A, 10", 1, "");
        mvc.perform(post("/fiscalizacoes").with(admin()).contentType(JSON).content("{\"local\":\"Rua A\",\"tipo\":\"OUTRA\",\"descricao\":\"Sem data nenhuma\"}")).andExpect(status().isBadRequest());
        mvc.perform(post("/fiscalizacoes").with(admin()).contentType(JSON).content("{\"dataHora\":\"" + LocalDateTime.now().plusDays(2).truncatedTo(ChronoUnit.SECONDS)
                + "\",\"local\":\"Rua A, 10\",\"tipo\":\"OUTRA\",\"descricao\":\"Vistoria marcada para o futuro\"}")).andExpect(status().isBadRequest());
        mvc.perform(post("/fiscalizacoes").with(admin()).contentType(JSON).content(ok.replace("\"local\":\"Rua A, 10\",", ""))).andExpect(status().isBadRequest());
        mvc.perform(post("/fiscalizacoes").with(admin()).contentType(JSON).content(ok.replace("TERRENO_SEM_LIMPEZA", "VOAR"))).andExpect(status().isBadRequest());
        mvc.perform(post("/fiscalizacoes").with(admin()).contentType(JSON).content(ok.replace("Mato alto e lixo acumulado no terreno", "  "))).andExpect(status().isBadRequest());
        mvc.perform(post("/fiscalizacoes").with(admin()).contentType(JSON).content(fiscJson("Rua A, 10", 5, ",\"prazoRegularizacao\":\"" + dia(-9) + "\""))).andExpect(status().isBadRequest());
        mvc.perform(post("/fiscalizacoes").with(admin()).contentType(JSON).content(fiscJson("Rua A, 10", 1, ",\"bairroId\":" + inativo.getId()))).andExpect(status().isBadRequest());
        mvc.perform(post("/fiscalizacoes").with(admin()).contentType(JSON).content(fiscJson("Rua A, 10", 1, ",\"bairroId\":999999"))).andExpect(status().isNotFound());
        assertEquals(0, fiscalizacaoRepository.count());
        // sem fiscal informado: vale o nome de quem cadastrou; comeca pendente e com a primeira linha de historico
        mvc.perform(post("/fiscalizacoes").with(admin()).contentType(JSON).content(fiscJson("  Rua B, 20  ", 1, ",\"providencias\":\"   \"")))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.local").value("Rua B, 20")).andExpect(jsonPath("$.fiscal").value(ADMIN_EMAIL))
                .andExpect(jsonPath("$.resultado").value("PENDENTE")).andExpect(jsonPath("$.providencias").doesNotExist())
                .andExpect(jsonPath("$.tipoRotulo").value("Terreno sem limpeza")).andExpect(jsonPath("$.historico.length()").value(1))
                .andExpect(jsonPath("$.historico[0].texto").value("Vistoria registrada.")).andExpect(jsonPath("$.prazoVencido").value(false));
        mvc.perform(post("/fiscalizacoes").with(admin()).contentType(JSON).content(fiscJson("Rua C, 30", 1, ",\"fiscal\":\"Maria Fiscal\"")))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.fiscal").value("Maria Fiscal"));
    }

    // ---------- fiscalizacoes: resultado e historico ----------

    @Test
    void transicoesDeResultadoSaoValidadas() throws Exception {
        Long id = fisc("Rua A, 10", 2, "");
        resultado(id, "{}", 400);
        resultado(id, "{\"resultado\":\"INEXISTENTE\"}", 400);
        resultado(id, "{\"resultado\":\"PENDENTE\"}", 400);          // ja esta
        resultado(id, "{\"resultado\":\"REGULARIZADA\"}", 400);      // so a partir de irregular
        // irregular exige providencias e prazo (da ficha ou do pedido)
        resultado(id, "{\"resultado\":\"IRREGULAR\"}", 400);
        resultado(id, "{\"resultado\":\"IRREGULAR\",\"providencias\":\"Notificar o proprietario\"}", 400);
        resultado(id, "{\"resultado\":\"IRREGULAR\",\"providencias\":\"Notificar o proprietario\",\"prazoRegularizacao\":\"" + dia(-30) + "\"}", 400); // antes da vistoria
        mvc.perform(get("/fiscalizacoes/" + id).with(admin())).andExpect(jsonPath("$.resultado").value("PENDENTE")).andExpect(jsonPath("$.historico.length()").value(1));
        mvc.perform(patch("/fiscalizacoes/" + id + "/resultado").with(admin()).contentType(JSON)
                        .content("{\"resultado\":\"IRREGULAR\",\"providencias\":\"Notificar o proprietario\",\"prazoRegularizacao\":\"" + dia(15) + "\",\"observacao\":\"  Terreno cheio de lixo  \"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.resultado").value("IRREGULAR")).andExpect(jsonPath("$.resultadoRotulo").value("Irregular"))
                .andExpect(jsonPath("$.providencias").value("Notificar o proprietario")).andExpect(jsonPath("$.prazoRegularizacao").value(dia(15)))
                .andExpect(jsonPath("$.historico.length()").value(2)).andExpect(jsonPath("$.historico[0].resultadoAnterior").value("PENDENTE"))
                .andExpect(jsonPath("$.historico[0].resultadoNovo").value("IRREGULAR")).andExpect(jsonPath("$.historico[0].texto").value("Resultado: Pendente → Irregular · Terreno cheio de lixo"));
        resultado(id, "{\"resultado\":\"REGULAR\"}", 400);            // irregular nao volta a "regular"
        resultado(id, "{\"resultado\":\"PENDENTE\"}", 400);
        mvc.perform(patch("/fiscalizacoes/" + id + "/resultado").with(admin()).contentType(JSON).content("{\"resultado\":\"REGULARIZADA\",\"observacao\":\"Terreno limpo\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.resultado").value("REGULARIZADA")).andExpect(jsonPath("$.historico.length()").value(3));
        // final: nao muda nem edita nem recebe providencia
        for (String destino : new String[]{"PENDENTE", "REGULAR", "IRREGULAR"}) {
            resultado(id, "{\"resultado\":\"" + destino + "\"}", 400);
        }
        mvc.perform(put("/fiscalizacoes/" + id).with(admin()).contentType(JSON).content(fiscJson("Rua Z, 99", 2, ""))).andExpect(status().isBadRequest());
        mvc.perform(post("/fiscalizacoes/" + id + "/providencias").with(admin()).contentType(JSON).content("{\"texto\":\"Mais uma\"}")).andExpect(status().isBadRequest());
        resultado(999999L, "{\"resultado\":\"REGULAR\"}", 404);
    }

    @Test
    void vistoriaRegularEhFinal() throws Exception {
        Long id = fisc("Rua A, 10", 1, "");
        mvc.perform(patch("/fiscalizacoes/" + id + "/resultado").with(admin()).contentType(JSON).content("{\"resultado\":\"REGULAR\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.resultado").value("REGULAR"));
        resultado(id, "{\"resultado\":\"IRREGULAR\",\"providencias\":\"x\",\"prazoRegularizacao\":\"" + dia(3) + "\"}", 400);
        mvc.perform(put("/fiscalizacoes/" + id).with(admin()).contentType(JSON).content(fiscJson("Rua Z, 99", 1, ""))).andExpect(status().isBadRequest());
    }

    @Test
    void providenciasEEdicaoViramHistorico() throws Exception {
        Long id = fisc("Rua A, 10", 1, "");
        mvc.perform(post("/fiscalizacoes/" + id + "/providencias").with(admin()).contentType(JSON).content("{\"texto\":\"  \"}")).andExpect(status().isBadRequest());
        mvc.perform(post("/fiscalizacoes/" + id + "/providencias").with(admin()).contentType(JSON).content("{\"texto\":\"Notificacao entregue ao proprietario\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.historico.length()").value(2)).andExpect(jsonPath("$.historico[0].texto").value("Providência: Notificacao entregue ao proprietario"));
        mvc.perform(put("/fiscalizacoes/" + id).with(admin()).contentType(JSON).content(fiscJson("Rua A, 10 (esquina)", 1, ",\"fiscal\":\"Joao\",\"providencias\":\"Multar\"")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.local").value("Rua A, 10 (esquina)")).andExpect(jsonPath("$.fiscal").value("Joao"))
                .andExpect(jsonPath("$.historico.length()").value(3)).andExpect(jsonPath("$.resultado").value("PENDENTE"));
        mvc.perform(post("/fiscalizacoes/999999/providencias").with(admin()).contentType(JSON).content("{\"texto\":\"Qualquer coisa\"}")).andExpect(status().isNotFound());
    }

    @Test
    void prazoVencidoEIndicadorCalculado() throws Exception {
        Long id = fisc("Rua A, 10", 10, "");
        // prazo ja vencido (3 dias atras) mas depois da vistoria (10 dias atras)
        mvc.perform(patch("/fiscalizacoes/" + id + "/resultado").with(admin()).contentType(JSON)
                        .content("{\"resultado\":\"IRREGULAR\",\"providencias\":\"Notificar\",\"prazoRegularizacao\":\"" + dia(-3) + "\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.prazoVencido").value(true)).andExpect(jsonPath("$.resultado").value("IRREGULAR"));
        mvc.perform(get("/fiscalizacoes").with(admin())).andExpect(jsonPath("$.itens[0].prazoVencido").value(true));
        resultado(id, "{\"resultado\":\"REGULARIZADA\"}", 200);
        mvc.perform(get("/fiscalizacoes/" + id).with(admin())).andExpect(jsonPath("$.prazoVencido").value(false));
        Long pendente = fisc("Rua B, 20", 10, ",\"prazoRegularizacao\":\"" + dia(-3) + "\"");
        mvc.perform(get("/fiscalizacoes/" + pendente).with(admin())).andExpect(jsonPath("$.prazoVencido").value(false)); // so vale para irregular
    }

    // ---------- fiscalizacoes: ocorrencia ----------

    @Test
    void geraOcorrenciaPeloFluxoNormalEmNomeDeQuemEstaLogado() throws Exception {
        Bairro centro = bairro("Centro", true);
        Long id = fisc("Rua das Flores, 100", 1, ",\"bairroId\":" + centro.getId());
        String corpo = "{\"categoria\":\"BURACO\",\"prioridade\":\"ALTA\"}";
        // administrador sem cadastro de pessoa: recusado com mensagem clara
        mvc.perform(post("/fiscalizacoes/" + id + "/ocorrencia").with(admin()).contentType(JSON).content(corpo)).andExpect(status().isBadRequest());
        assertEquals(0, solicitacaoRepository.count());
        Pessoa adm = pessoaDoAdmin();
        mvc.perform(post("/fiscalizacoes/" + id + "/ocorrencia").with(admin()).contentType(JSON).content("{}")).andExpect(status().isBadRequest());
        mvc.perform(post("/fiscalizacoes/" + id + "/ocorrencia").with(admin()).contentType(JSON).content("{\"categoria\":\"NAO_EXISTE\"}")).andExpect(status().isBadRequest());
        assertEquals(0, solicitacaoRepository.count());
        mvc.perform(post("/fiscalizacoes/" + id + "/ocorrencia").with(admin()).contentType(JSON).content(corpo))
                .andExpect(status().isOk()).andExpect(jsonPath("$.solicitacaoId").exists()).andExpect(jsonPath("$.solicitacaoCodigo").exists())
                .andExpect(jsonPath("$.historico.length()").value(2));
        assertEquals(1, solicitacaoRepository.count());
        Solicitacao s = solicitacaoRepository.findAll().get(0);
        assertEquals(adm.getId(), s.getPessoa().getId());
        assertEquals("Rua das Flores, 100", s.getProblema().getLocalizacao());
        assertEquals(Prioridade.ALTA, s.getProblema().getPrioridade());
        assertEquals(centro.getId(), s.getProblema().getBairroOficial().getId());
        assertTrue(s.getProblema().getDescricao().contains("vistoria #" + id));
        // so uma ocorrencia por vistoria
        mvc.perform(post("/fiscalizacoes/" + id + "/ocorrencia").with(admin()).contentType(JSON).content(corpo)).andExpect(status().isBadRequest());
        assertEquals(1, solicitacaoRepository.count());
        // vistoria regular nao gera ocorrencia
        Long regular = fisc("Rua B, 20", 1, "");
        resultado(regular, "{\"resultado\":\"REGULAR\"}", 200);
        mvc.perform(post("/fiscalizacoes/" + regular + "/ocorrencia").with(admin()).contentType(JSON).content(corpo)).andExpect(status().isBadRequest());
    }

    @Test
    void ligaEDesligaOcorrenciaExistente() throws Exception {
        Pessoa morador = novaPessoa("mor");
        Solicitacao s = abrir(morador, "Rua das Flores, 100", Prioridade.MEDIA);
        Long id = fisc("Rua das Flores, 100", 1, "");
        mvc.perform(patch("/fiscalizacoes/" + id + "/ocorrencia").with(admin()).contentType(JSON).content("{\"solicitacaoId\":999999}")).andExpect(status().isNotFound());
        mvc.perform(patch("/fiscalizacoes/" + id + "/ocorrencia").with(admin()).contentType(JSON).content("{}")).andExpect(status().isBadRequest()); // nada para desligar
        mvc.perform(patch("/fiscalizacoes/" + id + "/ocorrencia").with(admin()).contentType(JSON).content("{\"solicitacaoId\":" + s.getId() + "}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.solicitacaoId").value(s.getId())).andExpect(jsonPath("$.solicitacaoCodigo").value(String.format("#URB-%04d", s.getId())))
                .andExpect(jsonPath("$.historico.length()").value(2));
        mvc.perform(patch("/fiscalizacoes/" + id + "/ocorrencia").with(admin()).contentType(JSON).content("{\"solicitacaoId\":" + s.getId() + "}")).andExpect(status().isBadRequest()); // ja ligada
        mvc.perform(patch("/fiscalizacoes/" + id + "/ocorrencia").with(admin()).contentType(JSON).content("{\"solicitacaoId\":null}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.solicitacaoId").doesNotExist()).andExpect(jsonPath("$.historico.length()").value(3));
        assertEquals(1, solicitacaoRepository.count()); // a ocorrencia continua existindo
    }

    // ---------- fiscalizacoes: exclusao, bairro, arquivos ----------

    @Test
    void soVistoriaPendenteSemOcorrenciaESExcluida() throws Exception {
        Pessoa morador = novaPessoa("mor");
        Long livre = fisc("Rua A, 10", 1, "");
        Long decidida = fisc("Rua B, 20", 1, "");
        resultado(decidida, "{\"resultado\":\"REGULAR\"}", 200);
        Long comOcorrencia = fisc("Rua C, 30", 1, "");
        Solicitacao s = abrir(morador, "Rua C, 30", Prioridade.MEDIA);
        mvc.perform(patch("/fiscalizacoes/" + comOcorrencia + "/ocorrencia").with(admin()).contentType(JSON).content("{\"solicitacaoId\":" + s.getId() + "}")).andExpect(status().isOk());
        mvc.perform(delete("/fiscalizacoes/" + decidida).with(admin())).andExpect(status().isBadRequest());
        mvc.perform(delete("/fiscalizacoes/" + comOcorrencia).with(admin())).andExpect(status().isBadRequest());
        mvc.perform(delete("/fiscalizacoes/" + livre).with(admin())).andExpect(status().isNoContent());
        mvc.perform(get("/fiscalizacoes/" + livre).with(admin())).andExpect(status().isNotFound());
        mvc.perform(delete("/fiscalizacoes/" + livre).with(admin())).andExpect(status().isNotFound());
        assertEquals(2, fiscalizacaoRepository.count());
        assertEquals(0, fiscalizacaoHistoricoRepository.findByFiscalizacaoIdOrderByDataDescIdDesc(livre).size());
    }

    @Test
    void bairroComVistoriaNaoEExcluido() throws Exception {
        Bairro b = bairro("Centro", true);
        Long id = fisc("Rua A, 10", 1, ",\"bairroId\":" + b.getId());
        mvc.perform(delete("/bairros/" + b.getId()).with(admin())).andExpect(status().isBadRequest());
        mvc.perform(delete("/fiscalizacoes/" + id).with(admin())).andExpect(status().isNoContent());
        mvc.perform(delete("/bairros/" + b.getId()).with(admin())).andExpect(status().isNoContent());
    }

    @Test
    void arquivosDaVistoriaSaoInternosEApagadosComEla() throws Exception {
        Pessoa morador = novaPessoa("mor");
        Long id = fisc("Rua A, 10", 1, "");
        Long foto = enviar("/fiscalizacoes/" + id + "/arquivos", JPEG, "terreno.jpg", "image/jpeg", "FOTO", "true", 201);
        enviar("/fiscalizacoes/" + id + "/arquivos", PDF, "laudo.pdf", "application/pdf", "LAUDO_TECNICO", "false", 201);
        enviar("/fiscalizacoes/" + id + "/arquivos", PDF, "laudo.pdf", "application/pdf", "FOTO", "false", 400); // PDF nao e foto
        mvc.perform(multipart("/fiscalizacoes/" + id + "/arquivos").file(new MockMultipartFile("arquivo", "x.jpg", "image/jpeg", JPEG)).param("categoria", "FOTO").with(como(morador)))
                .andExpect(status().isForbidden());
        mvc.perform(get("/fiscalizacoes/" + id).with(admin())).andExpect(jsonPath("$.arquivos.length()").value(2));
        mvc.perform(get("/arquivos/" + foto).with(admin())).andExpect(status().isOk());
        mvc.perform(get("/arquivos/" + foto).with(como(morador))).andExpect(status().isNotFound()); // mesmo marcado como publico
        Path emDisco = Path.of(pastaUploads).toAbsolutePath().normalize().resolve("arquivos").resolve(arquivoRepository.findById(foto).orElseThrow().getArquivo());
        assertTrue(Files.exists(emDisco));
        mvc.perform(delete("/fiscalizacoes/" + id).with(admin())).andExpect(status().isNoContent());
        assertEquals(0, arquivoRepository.count());
        assertFalse(Files.exists(emDisco));
        mvc.perform(multipart("/fiscalizacoes/999999/arquivos").file(new MockMultipartFile("arquivo", "x.jpg", "image/jpeg", JPEG)).param("categoria", "FOTO").with(admin()))
                .andExpect(status().isNotFound());
    }

    // ---------- fiscalizacoes: consulta ----------

    @Test
    void filtrosPaginacaoEOrdem() throws Exception {
        Bairro a = bairro("Bairro A", true);
        Long antiga = fisc("Rua das Acacias, 1", 20, ",\"bairroId\":" + a.getId() + ",\"fiscal\":\"Joao Silva\"");
        fisc("Rua do Meio, 2", 10, ",\"fiscal\":\"Maria Souza\"");
        Long recente = fisc("Rua Nova, 3", 2, ",\"fiscal\":\"Maria Souza\"");
        mvc.perform(patch("/fiscalizacoes/" + recente + "/resultado").with(admin()).contentType(JSON).content("{\"resultado\":\"REGULAR\"}")).andExpect(status().isOk());
        mvc.perform(get("/fiscalizacoes").with(admin())).andExpect(jsonPath("$.total").value(3)).andExpect(jsonPath("$.itens[0].id").value(recente)).andExpect(jsonPath("$.itens[2].id").value(antiga));
        mvc.perform(get("/fiscalizacoes?bairroId=" + a.getId()).with(admin())).andExpect(jsonPath("$.total").value(1));
        mvc.perform(get("/fiscalizacoes?resultado=REGULAR").with(admin())).andExpect(jsonPath("$.total").value(1));
        mvc.perform(get("/fiscalizacoes?resultado=PENDENTE").with(admin())).andExpect(jsonPath("$.total").value(2));
        mvc.perform(get("/fiscalizacoes?tipo=TERRENO_SEM_LIMPEZA").with(admin())).andExpect(jsonPath("$.total").value(3));
        mvc.perform(get("/fiscalizacoes?tipo=POLUICAO_SONORA").with(admin())).andExpect(jsonPath("$.total").value(0));
        mvc.perform(get("/fiscalizacoes?fiscal=maria").with(admin())).andExpect(jsonPath("$.total").value(2));
        mvc.perform(get("/fiscalizacoes?busca=acacias").with(admin())).andExpect(jsonPath("$.total").value(1));
        mvc.perform(get("/fiscalizacoes?de=" + dia(-12) + "&ate=" + dia(-5)).with(admin())).andExpect(jsonPath("$.total").value(1)).andExpect(jsonPath("$.itens[0].local").value("Rua do Meio, 2"));
        mvc.perform(get("/fiscalizacoes?de=" + dia(-3)).with(admin())).andExpect(jsonPath("$.total").value(1));
        mvc.perform(get("/fiscalizacoes?de=" + dia(-1) + "&ate=" + dia(-5)).with(admin())).andExpect(status().isBadRequest());
        mvc.perform(get("/fiscalizacoes?size=2&page=1").with(admin())).andExpect(jsonPath("$.itens.length()").value(1)).andExpect(jsonPath("$.totalPaginas").value(2));
        // as listas nao carregam historico nem arquivos
        mvc.perform(get("/fiscalizacoes").with(admin())).andExpect(jsonPath("$.itens[0].historico").doesNotExist()).andExpect(jsonPath("$.itens[0].arquivos").doesNotExist());
    }

    // ---------- documentos ----------

    @Test
    void anexaDocumentoAQualquerEntidade() throws Exception {
        Equipamento eq = new Equipamento(); eq.setNome("Escola Um"); eq.setCategoria(CategoriaEquipamento.ESCOLA); equipamentoRepository.save(eq);
        Obra obra = new Obra(); obra.setTitulo("Obra Um"); obraRepository.save(obra);
        mvc.perform(post("/infraestruturas").with(admin()).contentType(JSON).content("{\"tipo\":\"POSTE_ILUMINACAO\"}")).andExpect(status().isCreated());
        Long infra = infraestruturaRepository.findAll().get(0).getId();
        Long fisc = fisc("Rua A, 10", 1, "");

        mvc.perform(multipart("/documentos").file(new MockMultipartFile("arquivo", "a.pdf", "application/pdf", PDF)).param("categoria", "LAUDO_TECNICO")
                .param("tipoEntidade", "OBRA").param("entidadeId", String.valueOf(obra.getId())).with(como(novaPessoa("mor")))).andExpect(status().isForbidden());
        anexar("EQUIPAMENTO", eq.getId(), PDF, "a.pdf", "application/pdf", "LAUDO_TECNICO", "Laudo da escola", 201);
        anexar("obra", obra.getId(), PDF, "b.pdf", "application/pdf", "AUTORIZACAO", null, 201); // tipo em minusculas tambem vale
        anexar("INFRAESTRUTURA", infra, PDF, "c.pdf", "application/pdf", "REGISTRO_MANUTENCAO", "Manutencao do poste", 201);
        anexar("FISCALIZACAO", fisc, PDF, "d.pdf", "application/pdf", "RELATORIO_VISTORIA", "Relatorio da vistoria", 201);
        assertEquals(4, arquivoRepository.count());
        mvc.perform(get("/fiscalizacoes/" + fisc).with(admin())).andExpect(jsonPath("$.arquivos.length()").value(1)); // chegou na ficha da vistoria

        anexar(null, eq.getId(), PDF, "e.pdf", "application/pdf", "OUTRO", null, 400);              // sem tipo
        anexar("EQUIPAMENTO", null, PDF, "e.pdf", "application/pdf", "OUTRO", null, 400);           // sem id
        anexar("PLANETA", 1L, PDF, "e.pdf", "application/pdf", "OUTRO", null, 400);                 // tipo invalido
        anexar("OBRA", 999999L, PDF, "e.pdf", "application/pdf", "OUTRO", null, 404);               // entidade inexistente
        anexar("OBRA", obra.getId(), PDF, "e.pdf", "application/pdf", "FOTO", null, 400);           // PDF nao e foto
        anexar("OBRA", obra.getId(), "texto qualquer".getBytes(StandardCharsets.UTF_8), "e.txt", "text/plain", "OUTRO", null, 400); // conteudo invalido
        assertEquals(4, arquivoRepository.count());
    }

    @Test
    void consultaDeDocumentosComFiltros() throws Exception {
        Equipamento eq = new Equipamento(); eq.setNome("Escola Um"); eq.setCategoria(CategoriaEquipamento.ESCOLA); equipamentoRepository.save(eq);
        Obra obra = new Obra(); obra.setTitulo("Obra Um"); obraRepository.save(obra);
        Obra outra = new Obra(); outra.setTitulo("Obra Dois"); obraRepository.save(outra);
        Long fisc = fisc("Rua A, 10", 1, "");
        anexar("EQUIPAMENTO", eq.getId(), PDF, "a.pdf", "application/pdf", "LAUDO_TECNICO", "Laudo da escola", 201);
        anexar("OBRA", obra.getId(), PDF, "b.pdf", "application/pdf", "AUTORIZACAO", "Alvara da obra", 201);
        anexar("OBRA", outra.getId(), PDF, "c.pdf", "application/pdf", "LAUDO_TECNICO", "Laudo da outra obra", 201);
        anexar("FISCALIZACAO", fisc, JPEG, "d.jpg", "image/jpeg", "FOTO", "Foto do terreno", 201);

        // por padrao so documentos (as fotos ficam de fora)
        mvc.perform(get("/documentos").with(admin())).andExpect(status().isOk()).andExpect(jsonPath("$.total").value(3));
        mvc.perform(get("/documentos?incluirFotos=true").with(admin())).andExpect(jsonPath("$.total").value(4));
        mvc.perform(get("/documentos?categoria=LAUDO_TECNICO").with(admin())).andExpect(jsonPath("$.total").value(2));
        mvc.perform(get("/documentos?categoria=FOTO").with(admin())).andExpect(jsonPath("$.total").value(0)); // fotos so com incluirFotos
        mvc.perform(get("/documentos?categoria=FOTO&incluirFotos=true").with(admin())).andExpect(jsonPath("$.total").value(1));
        mvc.perform(get("/documentos?tipoEntidade=OBRA").with(admin())).andExpect(jsonPath("$.total").value(2));
        mvc.perform(get("/documentos?tipoEntidade=OBRA&entidadeId=" + obra.getId()).with(admin()))
                .andExpect(jsonPath("$.total").value(1)).andExpect(jsonPath("$.itens[0].titulo").value("Alvara da obra"))
                .andExpect(jsonPath("$.itens[0].entidadeTipo").value("OBRA")).andExpect(jsonPath("$.itens[0].entidadeTipoRotulo").value("Obra"))
                .andExpect(jsonPath("$.itens[0].entidadeNome").value("Obra Um")).andExpect(jsonPath("$.itens[0].entidadeId").value(obra.getId()))
                .andExpect(jsonPath("$.itens[0].categoriaRotulo").value("Autorização")).andExpect(jsonPath("$.itens[0].enviadoPor").value(ADMIN_EMAIL));
        mvc.perform(get("/documentos?tipoEntidade=EQUIPAMENTO").with(admin())).andExpect(jsonPath("$.itens[0].entidadeNome").value("Escola Um"));
        mvc.perform(get("/documentos?tipoEntidade=FISCALIZACAO&incluirFotos=true").with(admin())).andExpect(jsonPath("$.itens[0].entidadeNome").value("Vistoria #" + fisc + " · Rua A, 10"));
        mvc.perform(get("/documentos?entidadeId=" + obra.getId()).with(admin())).andExpect(status().isBadRequest()); // id sem tipo
        mvc.perform(get("/documentos?tipoEntidade=PLANETA").with(admin())).andExpect(status().isBadRequest());
        mvc.perform(get("/documentos?busca=alvara").with(admin())).andExpect(jsonPath("$.total").value(1));
        mvc.perform(get("/documentos?autor=admin@").with(admin())).andExpect(jsonPath("$.total").value(3));
        mvc.perform(get("/documentos?autor=ninguem").with(admin())).andExpect(jsonPath("$.total").value(0));
        mvc.perform(get("/documentos?de=" + dia(0) + "&ate=" + dia(0)).with(admin())).andExpect(jsonPath("$.total").value(3));
        mvc.perform(get("/documentos?de=" + dia(1)).with(admin())).andExpect(jsonPath("$.total").value(0));
        mvc.perform(get("/documentos?ate=" + dia(-1)).with(admin())).andExpect(jsonPath("$.total").value(0));
        mvc.perform(get("/documentos?de=" + dia(1) + "&ate=" + dia(-1)).with(admin())).andExpect(status().isBadRequest());
        mvc.perform(get("/documentos?size=2&page=1").with(admin())).andExpect(jsonPath("$.itens.length()").value(1)).andExpect(jsonPath("$.totalPaginas").value(2));
        // mais recente primeiro
        mvc.perform(get("/documentos").with(admin())).andExpect(jsonPath("$.itens[0].titulo").value("Laudo da outra obra"));
    }

    @Test
    void documentoBaixadoEExcluidoPeloEndpointDeArquivos() throws Exception {
        Obra obra = new Obra(); obra.setTitulo("Obra Um"); obraRepository.save(obra);
        Long id = anexar("OBRA", obra.getId(), PDF, "b.pdf", "application/pdf", "AUTORIZACAO", "Alvara", 201);
        mvc.perform(get("/arquivos/" + id).with(admin())).andExpect(status().isOk());
        mvc.perform(delete("/arquivos/" + id).with(admin())).andExpect(status().isNoContent());
        mvc.perform(get("/documentos").with(admin())).andExpect(jsonPath("$.total").value(0));
    }
}

package com.projeto.problemasurbanos;

import com.projeto.problemasurbanos.dto.ProblemaRequestDTO;
import com.projeto.problemasurbanos.entity.Equipe;
import com.projeto.problemasurbanos.entity.Notificacao;
import com.projeto.problemasurbanos.entity.Pessoa;
import com.projeto.problemasurbanos.entity.Prioridade;
import com.projeto.problemasurbanos.entity.Solicitacao;
import com.projeto.problemasurbanos.entity.StatusSolicitacao;
import com.projeto.problemasurbanos.entity.TipoNotificacao;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Notificacoes inteligentes: respeitam as preferencias de cada pessoa, nao se repetem e avisam sobre ocorrencias proximas. */
class NotificacoesInteligentesTest extends TesteBase {

    private static final MediaType JSON = MediaType.APPLICATION_JSON;
    // ponto de referencia dos testes (centro de Sao Paulo)
    private static final double LAT = -23.5505, LON = -46.6333;

    @Autowired private com.projeto.problemasurbanos.service.NotificacaoService notificacaoService;

    // ---------- fabricas ----------

    private void preferencias(Pessoa p, String json, int esperado) throws Exception {
        mvc.perform(put("/notificacoes/preferencias").with(como(p)).contentType(JSON).content(json)).andExpect(status().is(esperado));
    }

    private long naoLidas(Pessoa p) {
        return notificacaoRepository.countByPessoaIdAndLidaFalse(p.getId());
    }

    private List<Notificacao> todas(Pessoa p) {
        return notificacaoRepository.findTop30ByPessoaIdOrderByDataDescIdDesc(p.getId());
    }

    private void mudarStatus(Solicitacao s, StatusSolicitacao novo) {
        var dto = dtoStatus(novo);
        if (novo == StatusSolicitacao.ENCERRADA) {
            dto.setResolucao("Resolvido pela equipe");
        }
        solicitacaoService.atualizarStatus(s.getId(), dto, ADMIN_EMAIL);
    }

    private Solicitacao abrirEm(Pessoa p, String local, double lat, double lon) {
        ProblemaRequestDTO d = problema(local, Prioridade.MEDIA);
        d.setLatitude(lat);
        d.setLongitude(lon);
        return solicitacaoService.registrarCompleto(d, p.getEmail());
    }

    private String ponto(double lat, double lon, double raio) {
        return "{\"ocorrenciaProxima\":true,\"latitudeBase\":" + lat + ",\"longitudeBase\":" + lon + ",\"raioKm\":" + raio + "}";
    }

    // ---------- preferencias por motivo ----------

    @Test
    void semPreferenciaSalvaValemOsPadroes() throws Exception {
        Pessoa p = novaPessoa("p");
        Solicitacao s = abrir(p, "Rua A, 10", Prioridade.MEDIA);
        mudarStatus(s, StatusSolicitacao.EM_ANDAMENTO);
        assertEquals(1, naoLidas(p)); // status atualizado vem ligado por padrao
        mvc.perform(get("/notificacoes/preferencias").with(como(p))).andExpect(jsonPath("$.statusAtualizado").value(true))
                .andExpect(jsonPath("$.ocorrenciaProxima").value(false)).andExpect(jsonPath("$.porEmail").value(false));
    }

    @Test
    void statusDesligadoNaoNotificaELigadoNotifica() throws Exception {
        Pessoa p = novaPessoa("p");
        Solicitacao s = abrir(p, "Rua A, 10", Prioridade.MEDIA);
        preferencias(p, "{\"statusAtualizado\":false}", 200);
        mudarStatus(s, StatusSolicitacao.EM_ANDAMENTO);
        assertEquals(0, naoLidas(p));
        preferencias(p, "{\"statusAtualizado\":true}", 200);
        Solicitacao s2 = abrir(p, "Rua B, 20", Prioridade.MEDIA);
        mudarStatus(s2, StatusSolicitacao.EM_ANDAMENTO);
        assertEquals(1, naoLidas(p));
        // o historico da ocorrencia continua registrando a mudanca mesmo sem aviso (so a notificacao e opcional)
        mvc.perform(get("/solicitacoes/{id}/atualizacoes", s.getId()).with(como(p))).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void conclusaoTemOpcaoPropriaEIndependenteDeStatus() throws Exception {
        Pessoa soConclusao = novaPessoa("a");
        preferencias(soConclusao, "{\"statusAtualizado\":false,\"concluida\":true}", 200);
        Solicitacao s1 = abrir(soConclusao, "Rua A, 10", Prioridade.MEDIA);
        mudarStatus(s1, StatusSolicitacao.EM_ANDAMENTO);
        assertEquals(0, naoLidas(soConclusao));
        mudarStatus(s1, StatusSolicitacao.ENCERRADA);
        assertEquals(1, naoLidas(soConclusao));
        assertTrue(todas(soConclusao).get(0).getTexto().contains("foi atualizada"));

        Pessoa soStatus = novaPessoa("b");
        preferencias(soStatus, "{\"statusAtualizado\":true,\"concluida\":false}", 200);
        Solicitacao s2 = abrir(soStatus, "Rua B, 20", Prioridade.MEDIA);
        mudarStatus(s2, StatusSolicitacao.EM_ANDAMENTO);
        assertEquals(1, naoLidas(soStatus));
        mudarStatus(s2, StatusSolicitacao.ENCERRADA);
        assertEquals(1, naoLidas(soStatus)); // encerrar nao gerou aviso novo
    }

    @Test
    void encaminhamentoParaEquipeRespeitaAPreferencia() throws Exception {
        Equipe equipe = new Equipe();
        equipe.setNome("Equipe Vias");
        equipeRepository.save(equipe);
        String corpo = "{\"equipeId\":" + equipe.getId() + ",\"previsaoAtendimento\":\"" + LocalDate.now().plusDays(3) + "\",\"observacao\":\"Vistoria agendada\"}";
        Pessoa quer = novaPessoa("quer");
        Pessoa naoQuer = novaPessoa("nao");
        preferencias(naoQuer, "{\"equipeAtribuida\":false}", 200);
        Solicitacao s1 = abrir(quer, "Rua A, 10", Prioridade.MEDIA);
        Solicitacao s2 = abrir(naoQuer, "Rua B, 20", Prioridade.MEDIA);
        mvc.perform(patch("/solicitacoes/" + s1.getId() + "/equipe").with(admin()).contentType(JSON).content(corpo)).andExpect(status().isOk());
        mvc.perform(patch("/solicitacoes/" + s2.getId() + "/equipe").with(admin()).contentType(JSON).content(corpo)).andExpect(status().isOk());
        assertEquals(1, naoLidas(quer));
        assertEquals(0, naoLidas(naoQuer));
    }

    @Test
    void comentarioDaPrefeituraRespeitaAPreferencia() throws Exception {
        Pessoa p = novaPessoa("p");
        Solicitacao s = abrir(p, "Rua A, 10", Prioridade.MEDIA);
        preferencias(p, "{\"observacaoPublica\":false}", 200);
        mvc.perform(post("/solicitacoes/{id}/atualizacoes", s.getId()).with(admin()).contentType(JSON).content("{\"texto\":\"Equipe a caminho\"}")).andExpect(status().isCreated());
        assertEquals(0, naoLidas(p));
        preferencias(p, "{\"observacaoPublica\":true}", 200);
        mvc.perform(post("/solicitacoes/{id}/atualizacoes", s.getId()).with(admin()).contentType(JSON).content("{\"texto\":\"Obra marcada para sexta\"}")).andExpect(status().isCreated());
        assertEquals(1, naoLidas(p));
    }

    @Test
    void avisosDeServicoParaAEquipeNaoDependemDePreferencia() throws Exception {
        Pessoa adm = pessoaDoAdmin();
        preferencias(adm, "{\"statusAtualizado\":false,\"equipeAtribuida\":false,\"observacaoPublica\":false,\"concluida\":false}", 200);
        Pessoa p = novaPessoa("p");
        abrir(p, "Rua A, 10", Prioridade.MEDIA);
        assertEquals(1, naoLidas(adm)); // "Nova solicitacao ..." chega mesmo assim
    }

    private Pessoa pessoaDoAdmin() {
        var dto = new com.projeto.problemasurbanos.dto.PessoaRequestDTO();
        dto.setNome("Admin de Teste");
        dto.setEmail(ADMIN_EMAIL);
        dto.setCpf("20000000001");
        dto.setTelefone("(11) 98412-7634");
        dto.setSenha(SENHA);
        return pessoaService.cadastrar(dto);
    }

    // ---------- sem duplicar ----------

    @Test
    void avisoIgualAindaNaoLidoNaoSeRepete() {
        Pessoa p = novaPessoa("p");
        Solicitacao s = abrir(p, "Rua A, 10", Prioridade.MEDIA);
        Solicitacao outra = abrir(p, "Rua B, 20", Prioridade.MEDIA);
        assertTrue(notificacaoService.notificar(p, TipoNotificacao.STATUS_ATUALIZADO, "Aviso de teste", s.getId()));
        assertFalse(notificacaoService.notificar(p, TipoNotificacao.STATUS_ATUALIZADO, "Aviso de teste", s.getId())); // igual e nao lido
        assertEquals(1, naoLidas(p));
        // texto diferente, ou outra ocorrencia, ou sem ocorrencia: sao avisos diferentes
        assertTrue(notificacaoService.notificar(p, TipoNotificacao.STATUS_ATUALIZADO, "Outro aviso", s.getId()));
        assertTrue(notificacaoService.notificar(p, TipoNotificacao.STATUS_ATUALIZADO, "Aviso de teste", outra.getId()));
        assertTrue(notificacaoService.notificar(p, TipoNotificacao.STATUS_ATUALIZADO, "Aviso de teste", null));
        assertFalse(notificacaoService.notificar(p, TipoNotificacao.STATUS_ATUALIZADO, "Aviso de teste", null));
        assertEquals(4, naoLidas(p));
        // depois de lido, o mesmo aviso pode voltar a ser dado
        notificacaoService.marcarTodasLidas(p.getId());
        assertEquals(0, naoLidas(p));
        assertTrue(notificacaoService.notificar(p, TipoNotificacao.STATUS_ATUALIZADO, "Aviso de teste", s.getId()));
        assertEquals(1, naoLidas(p));
    }

    @Test
    void textoMuitoLongoECortadoEAindaNaoDuplica() {
        Pessoa p = novaPessoa("p");
        String longo = "x".repeat(700);
        assertTrue(notificacaoService.notificar(p, TipoNotificacao.GERAL, longo, null));
        assertFalse(notificacaoService.notificar(p, TipoNotificacao.GERAL, longo, null));
        assertEquals(500, todas(p).get(0).getTexto().length());
    }

    @Test
    void rodarAVerificacaoDeAtrasoSemVencimentoNaoCriaAvisos() throws Exception {
        Pessoa p = novaPessoa("p");
        Solicitacao s = abrir(p, "Rua A, 10", Prioridade.MEDIA);
        long antes = naoLidas(p);
        solicitacaoService.atualizarSolicitacoesAtrasadas();
        solicitacaoService.atualizarSolicitacoesAtrasadas();
        // nada venceu: nenhum aviso de atraso (e rodar duas vezes nao inventa aviso nenhum)
        assertEquals(antes, naoLidas(p));
        assertEquals(StatusSolicitacao.ABERTA, solicitacaoRepository.findById(s.getId()).orElseThrow().getStatus());
    }

    // ---------- ocorrencia proxima ----------

    @Test
    void ocorrenciaProximaAvisaSoQuemPediuEDentroDoRaio() throws Exception {
        Pessoa perto = novaPessoa("perto");       // pediu, base a ~450 m
        Pessoa longe = novaPessoa("longe");       // pediu, base a ~5,5 km
        Pessoa desligada = novaPessoa("deslig");  // base perto mas nao pediu
        Pessoa autor = novaPessoa("autor");       // pediu, base no proprio local: nao e avisada da propria ocorrencia
        preferencias(perto, ponto(LAT + 0.004, LON, 1.0), 200);
        preferencias(longe, ponto(LAT + 0.05, LON, 1.0), 200);
        preferencias(desligada, "{\"ocorrenciaProxima\":false,\"latitudeBase\":" + (LAT + 0.004) + ",\"longitudeBase\":" + LON + ",\"raioKm\":1.0}", 200);
        preferencias(autor, ponto(LAT, LON, 1.0), 200);

        Solicitacao nova = abrirEm(autor, "Rua das Flores, 100", LAT, LON);
        assertEquals(1, naoLidas(perto));
        assertEquals(0, naoLidas(longe));
        assertEquals(0, naoLidas(desligada));
        assertEquals(0, naoLidas(autor));
        Notificacao n = todas(perto).get(0);
        assertEquals(nova.getId(), n.getSolicitacaoId());
        assertTrue(n.getTexto().contains("Nova ocorrência") && n.getTexto().contains(String.format("#URB-%04d", nova.getId())) && n.getTexto().contains("Rua das Flores, 100"));
        assertTrue(n.getTexto().contains("m do seu ponto de referência") || n.getTexto().contains("km do seu ponto de referência"));
    }

    @Test
    void raioMenorExcluiAOcorrenciaMaisDistante() throws Exception {
        Pessoa p = novaPessoa("p");
        Pessoa autor = novaPessoa("autor");
        preferencias(p, ponto(LAT + 0.004, LON, 0.2), 200); // ocorrencia a ~450 m, raio de 200 m
        abrirEm(autor, "Rua A, 10", LAT, LON);
        assertEquals(0, naoLidas(p));
        preferencias(p, ponto(LAT + 0.004, LON, 0.6), 200); // agora cabe
        abrirEm(autor, "Rua B, 20", LAT, LON);
        assertEquals(1, naoLidas(p));
    }

    @Test
    void ocorrenciaSemCoordenadasNaoAvisaNinguemPorProximidade() throws Exception {
        Pessoa p = novaPessoa("p");
        Pessoa autor = novaPessoa("autor");
        preferencias(p, ponto(LAT, LON, 20.0), 200);
        abrir(autor, "Rua sem coordenadas, 1", Prioridade.MEDIA);
        assertEquals(0, naoLidas(p));
    }

    @Test
    void proximidadeExigeOPontoDeReferencia() throws Exception {
        Pessoa p = novaPessoa("p");
        preferencias(p, "{\"ocorrenciaProxima\":true,\"raioKm\":5.0}", 400); // pediu, mas nao informou onde fica
        mvc.perform(get("/notificacoes/preferencias").with(como(p))).andExpect(jsonPath("$.ocorrenciaProxima").value(false));
        // com o ponto informado, vale; e desligar a opcao depois nao exige mais o ponto
        preferencias(p, ponto(LAT, LON, 5.0), 200);
        preferencias(p, "{\"ocorrenciaProxima\":false}", 200);
    }

    @Test
    void preferenciasValidamRaioECoordenadas() throws Exception {
        Pessoa p = novaPessoa("p");
        preferencias(p, "{\"raioKm\":25}", 400);
        preferencias(p, "{\"raioKm\":0.01}", 400);
        preferencias(p, "{\"latitudeBase\":95,\"longitudeBase\":10}", 400);
        preferencias(p, "{\"latitudeBase\":10,\"longitudeBase\":190}", 400);
        mvc.perform(get("/notificacoes/preferencias").with(como(p))).andExpect(jsonPath("$.raioKm").value(1.0));
        preferencias(p, ponto(LAT, LON, 20.0), 200);
        mvc.perform(get("/notificacoes/preferencias").with(como(p))).andExpect(jsonPath("$.raioKm").value(20.0)).andExpect(jsonPath("$.latitudeBase").value(LAT));
        mvc.perform(get("/notificacoes/preferencias")).andExpect(status().isUnauthorized());
    }
}

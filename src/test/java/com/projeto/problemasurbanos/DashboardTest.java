package com.projeto.problemasurbanos;

import com.projeto.problemasurbanos.dto.SolicitacaoStatusUpdateDTO;
import com.projeto.problemasurbanos.entity.Atualizacao;
import com.projeto.problemasurbanos.entity.Bairro;
import com.projeto.problemasurbanos.entity.Equipe;
import com.projeto.problemasurbanos.entity.Pessoa;
import com.projeto.problemasurbanos.entity.Prioridade;
import com.projeto.problemasurbanos.entity.Solicitacao;
import com.projeto.problemasurbanos.entity.StatusSolicitacao;
import com.projeto.problemasurbanos.entity.TipoAtualizacao;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Dashboard da prefeitura: GET /dashboard/resumo (somente ADMIN) */
class DashboardTest extends TesteBase {

    private static final MediaType JSON = MediaType.APPLICATION_JSON;

    private Bairro bairro(String nome) {
        Bairro b = new Bairro();
        b.setNome(nome);
        return bairroRepository.save(b);
    }

    private Equipe equipe(String nome) {
        Equipe e = new Equipe();
        e.setNome(nome);
        e.setAtiva(true);
        return equipeRepository.save(e);
    }

    private Solicitacao ocorrencia(Pessoa p, String local, Prioridade prioridade, Bairro b, Equipe eq) {
        Solicitacao s = abrir(p, local, prioridade);
        if (b != null) {
            s.getProblema().setBairroOficial(b);
            problemaRepository.save(s.getProblema());
        }
        if (eq != null) {
            s.setEquipe(eq);
            solicitacaoRepository.save(s);
        }
        return s;
    }

    private void encerrar(Solicitacao s, LocalDateTime abertura, LocalDateTime conclusao) {
        Solicitacao x = solicitacaoRepository.findById(s.getId()).orElseThrow();
        x.setDataAbertura(abertura);
        x.setStatus(StatusSolicitacao.ENCERRADA);
        x.setConcluidoEm(conclusao);
        solicitacaoRepository.save(x);
    }

    private void atrasar(Solicitacao s, LocalDateTime abertura) {
        Solicitacao x = solicitacaoRepository.findById(s.getId()).orElseThrow();
        x.setDataAbertura(abertura);
        x.setStatus(StatusSolicitacao.ATRASADA);
        solicitacaoRepository.save(x);
    }

    private void emAndamento(Solicitacao s, LocalDateTime abertura) {
        Solicitacao x = solicitacaoRepository.findById(s.getId()).orElseThrow();
        x.setDataAbertura(abertura);
        x.setStatus(StatusSolicitacao.EM_ANDAMENTO);
        solicitacaoRepository.save(x);
    }

    @Test
    void semLoginRetorna401() throws Exception {
        mvc.perform(get("/dashboard/resumo")).andExpect(status().isUnauthorized());
    }

    @Test
    void moradorRetorna403() throws Exception {
        Pessoa p = novaPessoa("morador");
        mvc.perform(get("/dashboard/resumo").with(como(p))).andExpect(status().isForbidden());
    }

    @Test
    void adminRetorna200() throws Exception {
        mvc.perform(get("/dashboard/resumo").with(admin())).andExpect(status().isOk());
    }

    @Test
    void bancoComOcorrenciasTotaisPorStatusBat() throws Exception {
        Pessoa p = novaPessoa("p");
        Bairro centro = bairro("Centro");
        Equipe e1 = equipe("Iluminação");

        // 2 ABERTA
        ocorrencia(p, "Rua A, 10", Prioridade.ALTA, centro, e1);
        ocorrencia(p, "Rua B, 20", Prioridade.MEDIA, centro, null);
        // 1 EM_ANDAMENTO
        Solicitacao emAnd = ocorrencia(p, "Rua C, 30", Prioridade.BAIXA, centro, e1);
        emAndamento(emAnd, LocalDateTime.now().minusDays(2));
        // 2 ENCERRADA
        Solicitacao enc1 = ocorrencia(p, "Rua D, 40", Prioridade.ALTA, centro, e1);
        Solicitacao enc2 = ocorrencia(p, "Rua E, 50", Prioridade.MEDIA, null, null);
        encerrar(enc1, LocalDateTime.now().minusDays(10), LocalDateTime.now().minusDays(5));
        encerrar(enc2, LocalDateTime.now().minusDays(20), LocalDateTime.now().minusDays(15));
        // 1 ATRASADA
        Solicitacao atr = ocorrencia(p, "Rua F, 60", Prioridade.BAIXA, null, null);
        atrasar(atr, LocalDateTime.now().minusDays(30));

        MvcResult r = mvc.perform(get("/dashboard/resumo").with(admin())).andExpect(status().isOk())
                .andExpect(jsonPath("$.totais.total").value(6))
                .andExpect(jsonPath("$.totais.abertas").value(2))
                .andExpect(jsonPath("$.totais.emAndamento").value(1))
                .andExpect(jsonPath("$.totais.encerradas").value(2))
                .andExpect(jsonPath("$.totais.atrasadas").value(1))
                .andReturn();

        // percentuais: 2/6 = 33.3, 1/6 = 16.7
        String json = r.getResponse().getContentAsString();
        assertTrue(json.contains("\"percentualResolvidas\":33.3"));
        assertTrue(json.contains("\"percentualAtrasadas\":16.7"));
    }

    @Test
    void filtroPorBairroEReduzTotal() throws Exception {
        Pessoa p = novaPessoa("p");
        Bairro centro = bairro("Centro");
        Bairro norte = bairro("Norte");
        Equipe e1 = equipe("Iluminação");

        ocorrencia(p, "Rua A, 10", Prioridade.ALTA, centro, e1);
        ocorrencia(p, "Rua B, 20", Prioridade.MEDIA, centro, null);
        ocorrencia(p, "Rua C, 30", Prioridade.BAIXA, norte, e1);

        mvc.perform(get("/dashboard/resumo").with(admin()).param("bairroId", centro.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totais.total").value(2));

        mvc.perform(get("/dashboard/resumo").with(admin()).param("bairroId", norte.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totais.total").value(1));
    }

    @Test
    void filtroPorCategoriaReduzTotal() throws Exception {
        Pessoa p = novaPessoa("p");
        Bairro centro = bairro("Centro");

        // Precisamos criar problemas com categorias diferentes
        Solicitacao s1 = abrir(p, "Rua A, 10", Prioridade.ALTA);
        s1.getProblema().setCategoria("BURACO");
        s1.getProblema().setBairroOficial(centro);
        problemaRepository.save(s1.getProblema());

        Solicitacao s2 = abrir(p, "Rua B, 20", Prioridade.MEDIA);
        s2.getProblema().setCategoria("ILUMINACAO");
        s2.getProblema().setBairroOficial(centro);
        problemaRepository.save(s2.getProblema());

        mvc.perform(get("/dashboard/resumo").with(admin()).param("categoria", "BURACO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totais.total").value(1));

        mvc.perform(get("/dashboard/resumo").with(admin()).param("categoria", "ILUMINACAO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totais.total").value(1));
    }

    @Test
    void filtroDeAte() throws Exception {
        Pessoa p = novaPessoa("p");
        Bairro centro = bairro("Centro");

        LocalDateTime base = LocalDateTime.now();
        Solicitacao antiga = abrir(p, "Rua A, 10", Prioridade.ALTA);
        antiga.setDataAbertura(base.minusDays(10));
        solicitacaoRepository.save(antiga);

        Solicitacao nova = abrir(p, "Rua B, 20", Prioridade.MEDIA);
        nova.setDataAbertura(base.minusDays(2));
        solicitacaoRepository.save(nova);

        // filtro de=3 dias atrás até hoje: só a nova
        mvc.perform(get("/dashboard/resumo").with(admin())
                        .param("de", base.minusDays(3).toLocalDate().toString())
                        .param("ate", base.toLocalDate().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totais.total").value(1));

        // filtro de=15 dias atrás até 5 dias atrás: só a antiga
        mvc.perform(get("/dashboard/resumo").with(admin())
                        .param("de", base.minusDays(15).toLocalDate().toString())
                        .param("ate", base.minusDays(5).toLocalDate().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totais.total").value(1));
    }

    @Test
    void filtroDeMaiorQueAteRetorna400() throws Exception {
        LocalDate hoje = LocalDate.now();
        mvc.perform(get("/dashboard/resumo").with(admin())
                        .param("de", hoje.plusDays(1).toString())
                        .param("ate", hoje.toString()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void serieMensalSempreTem6Itens() throws Exception {
        mvc.perform(get("/dashboard/resumo").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.serieMensal.length()").value(6));
    }

    @Test
    void casoSemNenhumaOcorrenciaRetornaTotaisZeroSemErro500() throws Exception {
        mvc.perform(get("/dashboard/resumo").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totais.total").value(0))
                .andExpect(jsonPath("$.totais.abertas").value(0))
                .andExpect(jsonPath("$.totais.emAndamento").value(0))
                .andExpect(jsonPath("$.totais.encerradas").value(0))
                .andExpect(jsonPath("$.totais.atrasadas").value(0))
                .andExpect(jsonPath("$.percentualResolvidas").value(0.0))
                .andExpect(jsonPath("$.percentualAtrasadas").value(0.0))
                .andExpect(jsonPath("$.tempoMedioResolucaoDias").doesNotExist())
                .andExpect(jsonPath("$.porCategoria.length()").value(0))
                .andExpect(jsonPath("$.porBairro.length()").value(0))
                .andExpect(jsonPath("$.porPrioridade").isEmpty())
                .andExpect(jsonPath("$.porEquipe.length()").value(0))
                .andExpect(jsonPath("$.serieMensal.length()").value(6))
                .andExpect(jsonPath("$.avaliacaoMedia").doesNotExist())
                .andExpect(jsonPath("$.totalAvaliacoes").value(0));
    }

    @Test
    void tempoMedioResolucaoDiasCalculadoCorretamente() throws Exception {
        Pessoa p = novaPessoa("p");
        Bairro centro = bairro("Centro");

        // 2 encerradas com datas: 10 dias e 20 dias = média 15 dias
        Solicitacao e1 = abrir(p, "Rua A, 10", Prioridade.ALTA);
        e1.getProblema().setBairroOficial(centro);
        problemaRepository.save(e1.getProblema());
        encerrar(e1, LocalDateTime.now().minusDays(20), LocalDateTime.now().minusDays(10));

        Solicitacao e2 = abrir(p, "Rua B, 20", Prioridade.MEDIA);
        e2.getProblema().setBairroOficial(centro);
        problemaRepository.save(e2.getProblema());
        encerrar(e2, LocalDateTime.now().minusDays(30), LocalDateTime.now().minusDays(10));

        Solicitacao e3 = abrir(p, "Rua C, 30", Prioridade.BAIXA);
        e3.getProblema().setBairroOficial(centro);
        problemaRepository.save(e3.getProblema());
        // encerrada mas sem data de conclusão - não deve contar
        e3.setStatus(StatusSolicitacao.ENCERRADA);
        e3.setConcluidoEm(null);
        solicitacaoRepository.save(e3);

        MvcResult r = mvc.perform(get("/dashboard/resumo").with(admin())).andExpect(status().isOk()).andReturn();
        String json = r.getResponse().getContentAsString();
        assertTrue(json.contains("\"tempoMedioResolucaoDias\":15.0"));
    }

    @Test
    void porEquipeIncluiSemEquipe() throws Exception {
        Pessoa p = novaPessoa("p");
        Bairro centro = bairro("Centro");
        Equipe e1 = equipe("Iluminação");

        ocorrencia(p, "Rua A, 10", Prioridade.ALTA, centro, e1);
        ocorrencia(p, "Rua B, 20", Prioridade.MEDIA, centro, null);

        MvcResult r = mvc.perform(get("/dashboard/resumo").with(admin())).andExpect(status().isOk()).andReturn();
        String json = r.getResponse().getContentAsString();
        assertTrue(json.contains("\"equipe\":\"Iluminação\""));
        assertTrue(json.contains("\"equipe\":\"Sem equipe\""));
    }

    @Test
    void porBairroIncluiSemBairro() throws Exception {
        Pessoa p = novaPessoa("p");
        Bairro centro = bairro("Centro");

        ocorrencia(p, "Rua A, 10", Prioridade.ALTA, centro, null);
        Solicitacao s = abrir(p, "Rua B, 20", Prioridade.MEDIA);
        // sem bairro
        s.getProblema().setBairroOficial(null);
        problemaRepository.save(s.getProblema());

        MvcResult r = mvc.perform(get("/dashboard/resumo").with(admin())).andExpect(status().isOk()).andReturn();
        String json = r.getResponse().getContentAsString();
        assertTrue(json.contains("\"bairro\":\"Centro\""));
        assertTrue(json.contains("\"bairro\":\"Sem bairro\""));
    }

    @Test
    void encerradaComLinhaDoTempoGeraTempoMedioNaoNulo() throws Exception {
        Pessoa p = novaPessoa("p");
        Bairro centro = bairro("Centro");

        // Cria ocorrencia, muda para EM_ANDAMENTO, depois ENCERRADA com resolucao
        Solicitacao s = abrir(p, "Rua Teste, 10", Prioridade.ALTA);
        s.getProblema().setBairroOficial(centro);
        problemaRepository.save(s.getProblema());

        // Status -> EM_ANDAMENTO
        SolicitacaoStatusUpdateDTO dto1 = new SolicitacaoStatusUpdateDTO();
        dto1.setStatus(StatusSolicitacao.EM_ANDAMENTO);
        dto1.setResponsavel("Equipe Teste");
        solicitacaoService.atualizarStatus(s.getId(), dto1, ADMIN_EMAIL);

        // Status -> ENCERRADA com resolucao
        SolicitacaoStatusUpdateDTO dto2 = new SolicitacaoStatusUpdateDTO();
        dto2.setStatus(StatusSolicitacao.ENCERRADA);
        dto2.setResponsavel("Equipe Teste");
        dto2.setResolucao("Problema resolvido");
        solicitacaoService.atualizarStatus(s.getId(), dto2, ADMIN_EMAIL);

        // Empurra datas: abertura ha 15 dias, encerramento ha 5 dias = 10 dias de duracao
        Solicitacao x = solicitacaoRepository.findById(s.getId()).orElseThrow();
        LocalDateTime agora = LocalDateTime.now();
        x.setDataAbertura(agora.minusDays(15));
        // Atualiza a ultima atualizacao (encerramento) para ha 5 dias
        List<Atualizacao> ats = atualizacaoRepository.findBySolicitacaoIdOrderByDataAscIdAsc(s.getId());
        for (Atualizacao a : ats) {
            if (a.getTipo() == TipoAtualizacao.STATUS && a.getTexto().contains("Encerrada")) {
                a.setData(agora.minusDays(5));
                atualizacaoRepository.save(a);
            }
        }
        x.setConcluidoEm(agora.minusDays(5));
        solicitacaoRepository.save(x);

        MvcResult r = mvc.perform(get("/dashboard/resumo").with(admin())).andExpect(status().isOk()).andReturn();
        String json = r.getResponse().getContentAsString();
        assertTrue(json.contains("\"tempoMedioResolucaoDias\":10.0"), "JSON: " + json);
    }

    @Test
    void serieMensalEncerradasContaNoMesDeEncerramento() throws Exception {
        Pessoa p = novaPessoa("p");
        Bairro centro = bairro("Centro");

        // Cria ocorrencia aberta no mes anterior, encerrada no mes atual
        Solicitacao s = abrir(p, "Rua Teste, 10", Prioridade.ALTA);
        s.getProblema().setBairroOficial(centro);
        problemaRepository.save(s.getProblema());

        SolicitacaoStatusUpdateDTO dto1 = new SolicitacaoStatusUpdateDTO();
        dto1.setStatus(StatusSolicitacao.EM_ANDAMENTO);
        dto1.setResponsavel("Equipe Teste");
        solicitacaoService.atualizarStatus(s.getId(), dto1, ADMIN_EMAIL);

        SolicitacaoStatusUpdateDTO dto2 = new SolicitacaoStatusUpdateDTO();
        dto2.setStatus(StatusSolicitacao.ENCERRADA);
        dto2.setResponsavel("Equipe Teste");
        dto2.setResolucao("Resolvido");
        solicitacaoService.atualizarStatus(s.getId(), dto2, ADMIN_EMAIL);

        // Ajusta datas: abertura no mes passado, encerramento neste mes
        Solicitacao x = solicitacaoRepository.findById(s.getId()).orElseThrow();
        YearMonth mesAtual = YearMonth.now();
        YearMonth mesPassado = mesAtual.minusMonths(1);
        LocalDateTime abertura = mesPassado.atDay(15).atStartOfDay();
        LocalDateTime encerramento = mesAtual.atDay(10).atStartOfDay();
        x.setDataAbertura(abertura);
        x.setConcluidoEm(encerramento);
        // Atualiza a linha do tempo
        List<Atualizacao> ats = atualizacaoRepository.findBySolicitacaoIdOrderByDataAscIdAsc(s.getId());
        for (Atualizacao a : ats) {
            if (a.getTipo() == TipoAtualizacao.ABERTURA) {
                a.setData(abertura);
                atualizacaoRepository.save(a);
            } else if (a.getTipo() == TipoAtualizacao.STATUS && a.getTexto().contains("Encerrada")) {
                a.setData(encerramento);
                atualizacaoRepository.save(a);
            }
        }
        solicitacaoRepository.save(x);

        MvcResult r = mvc.perform(get("/dashboard/resumo").with(admin())).andExpect(status().isOk()).andReturn();
        String json = r.getResponse().getContentAsString();

        // Verifica que serieMensal tem o mes atual com 1 encerrada
        String mesAtualStr = mesAtual.format(DateTimeFormatter.ofPattern("yyyy-MM"));
        assertTrue(json.contains("\"mes\":\"" + mesAtualStr + "\""), "Mes atual nao encontrado: " + json);
        assertTrue(json.contains("\"encerradas\":1"), "Encerradas nao contadas no mes atual: " + json);
    }

    @Test
    void encerradaForaDoFiltroDePeriodoNaoEntra() throws Exception {
        Pessoa p = novaPessoa("p");
        Bairro centro = bairro("Centro");

        // Ocorrencia aberta ha 30 dias, encerrada ha 20 dias
        Solicitacao s = abrir(p, "Rua Teste, 10", Prioridade.ALTA);
        s.getProblema().setBairroOficial(centro);
        problemaRepository.save(s.getProblema());

        SolicitacaoStatusUpdateDTO dto1 = new SolicitacaoStatusUpdateDTO();
        dto1.setStatus(StatusSolicitacao.EM_ANDAMENTO);
        dto1.setResponsavel("Equipe Teste");
        solicitacaoService.atualizarStatus(s.getId(), dto1, ADMIN_EMAIL);

        SolicitacaoStatusUpdateDTO dto2 = new SolicitacaoStatusUpdateDTO();
        dto2.setStatus(StatusSolicitacao.ENCERRADA);
        dto2.setResponsavel("Equipe Teste");
        dto2.setResolucao("Resolvido");
        solicitacaoService.atualizarStatus(s.getId(), dto2, ADMIN_EMAIL);

        Solicitacao x = solicitacaoRepository.findById(s.getId()).orElseThrow();
        LocalDateTime agora = LocalDateTime.now();
        x.setDataAbertura(agora.minusDays(30));
        x.setConcluidoEm(agora.minusDays(20));
        solicitacaoRepository.save(x);

        // Filtro de=10 dias ate ate=5 dias atras: a ocorrencia (encerrada ha 20 dias) nao deve entrar
        LocalDate de = agora.minusDays(10).toLocalDate();
        LocalDate ate = agora.minusDays(5).toLocalDate();

        MvcResult r = mvc.perform(get("/dashboard/resumo").with(admin())
                        .param("de", de.toString())
                        .param("ate", ate.toString()))
                .andExpect(status().isOk())
                .andReturn();
        String json = r.getResponse().getContentAsString();
        assertTrue(json.contains("\"totais\":{\"total\":0"), "Deveria ser 0: " + json);
    }
}
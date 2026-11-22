package com.projeto.problemasurbanos;

import com.projeto.problemasurbanos.entity.Pessoa;
import com.projeto.problemasurbanos.entity.Prioridade;
import com.projeto.problemasurbanos.entity.Solicitacao;
import com.projeto.problemasurbanos.entity.StatusSolicitacao;
import com.projeto.problemasurbanos.service.AtrasoScheduler;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** RN4 em segundo plano: o endpoint publico nao grava nada; a tarefa agendada e quem aplica o atraso. */
class AtrasoAgendadoTest extends TesteBase {

    @Test
    void estatisticasPublicasNaoAlteramOBancoEATarefaAgendadaAplicaORn4() throws Exception {
        Pessoa p = novaPessoa("agenda");
        Solicitacao s = abrir(p, "Rua Agendada, 1", Prioridade.ALTA);
        Solicitacao vencida = solicitacaoRepository.findById(s.getId()).orElseThrow();
        vencida.setPrazo(LocalDate.now().minusDays(1));
        solicitacaoRepository.save(vencida);

        mvc.perform(get("/publico/estatisticas")).andExpect(status().isOk());
        assertEquals(StatusSolicitacao.ABERTA, solicitacaoRepository.findById(s.getId()).orElseThrow().getStatus());

        new AtrasoScheduler(solicitacaoService).verificarPrazos();
        assertEquals(StatusSolicitacao.ATRASADA, solicitacaoRepository.findById(s.getId()).orElseThrow().getStatus());
    }
}

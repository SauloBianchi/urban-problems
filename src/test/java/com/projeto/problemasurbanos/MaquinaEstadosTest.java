package com.projeto.problemasurbanos;

import com.projeto.problemasurbanos.dto.SolicitacaoResponseDTO;
import com.projeto.problemasurbanos.dto.SolicitacaoStatusUpdateDTO;
import com.projeto.problemasurbanos.entity.Atualizacao;
import com.projeto.problemasurbanos.entity.Pessoa;
import com.projeto.problemasurbanos.entity.Prioridade;
import com.projeto.problemasurbanos.entity.Solicitacao;
import com.projeto.problemasurbanos.entity.StatusSolicitacao;
import com.projeto.problemasurbanos.entity.TipoAtualizacao;
import com.projeto.problemasurbanos.exception.BusinessException;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Máquina de estados para StatusSolicitacao: transições permitidas, proibidas, RN1, RN4 e DTO. */
class MaquinaEstadosTest extends TesteBase {

    @Test
    void transicoesPermitidas_pelaTabela() {
        // ABERTA -> EM_ANDAMENTO, ENCERRADA
        assertTrue(StatusSolicitacao.ABERTA.podeIrPara(StatusSolicitacao.EM_ANDAMENTO));
        assertTrue(StatusSolicitacao.ABERTA.podeIrPara(StatusSolicitacao.ENCERRADA));
        // EM_ANDAMENTO -> ENCERRADA, ABERTA
        assertTrue(StatusSolicitacao.EM_ANDAMENTO.podeIrPara(StatusSolicitacao.ENCERRADA));
        assertTrue(StatusSolicitacao.EM_ANDAMENTO.podeIrPara(StatusSolicitacao.ABERTA));
        // ATRASADA -> EM_ANDAMENTO, ENCERRADA
        assertTrue(StatusSolicitacao.ATRASADA.podeIrPara(StatusSolicitacao.EM_ANDAMENTO));
        assertTrue(StatusSolicitacao.ATRASADA.podeIrPara(StatusSolicitacao.ENCERRADA));
        // ENCERRADA -> ABERTA
        assertTrue(StatusSolicitacao.ENCERRADA.podeIrPara(StatusSolicitacao.ABERTA));
    }

    @Test
    void transicoesProibidas_naoPassamNaValidacao() {
        // ABERTA -> ATRASADA (manual)
        assertFalse(StatusSolicitacao.ABERTA.podeIrPara(StatusSolicitacao.ATRASADA));
        // ENCERRADA -> EM_ANDAMENTO
        assertFalse(StatusSolicitacao.ENCERRADA.podeIrPara(StatusSolicitacao.EM_ANDAMENTO));
        // ATRASADA -> ABERTA
        assertFalse(StatusSolicitacao.ATRASADA.podeIrPara(StatusSolicitacao.ABERTA));
        // Mesmo status (qualquer)
        assertFalse(StatusSolicitacao.ABERTA.podeIrPara(StatusSolicitacao.ABERTA));
        assertFalse(StatusSolicitacao.EM_ANDAMENTO.podeIrPara(StatusSolicitacao.EM_ANDAMENTO));
        assertFalse(StatusSolicitacao.ENCERRADA.podeIrPara(StatusSolicitacao.ENCERRADA));
        assertFalse(StatusSolicitacao.ATRASADA.podeIrPara(StatusSolicitacao.ATRASADA));
    }

    @Test
    void atualizarStatus_transicaoInvalidaLancaBusinessException() {
        Pessoa p = novaPessoa("maquina");
        Solicitacao s = abrir(p, "Rua Teste, 1", Prioridade.MEDIA); // ABERTA

        // ABERTA -> ATRASADA manual deve falhar
        BusinessException erro = assertThrows(BusinessException.class,
                () -> solicitacaoService.atualizarStatus(s.getId(), dtoStatus(StatusSolicitacao.ATRASADA), ADMIN_EMAIL));
        assertTrue(erro.getMessage().contains("Nao e possivel mudar de Aberta para Atrasada"));
    }

    @Test
    void atualizarStatus_mesmoStatusComMudancaDeResponsavel_sucesso() {
        Pessoa p = novaPessoa("mesmo");
        Solicitacao s = abrir(p, "Rua Teste, 2", Prioridade.MEDIA); // ABERTA

        // Mesmo status (ABERTA) com responsável novo: deve funcionar
        SolicitacaoStatusUpdateDTO dto = dtoStatus(StatusSolicitacao.ABERTA);
        dto.setResponsavel("Equipe Nova");
        Solicitacao atualizada = solicitacaoService.atualizarStatus(s.getId(), dto, ADMIN_EMAIL);

        assertEquals(StatusSolicitacao.ABERTA, atualizada.getStatus());
        assertEquals("Equipe Nova", atualizada.getResponsavel());

        // Linha do tempo registra só o responsável, não status
        List<Atualizacao> historico = atualizacaoRepository.findBySolicitacaoIdOrderByDataAscIdAsc(s.getId());
        assertEquals(2, historico.size()); // ABERTURA + STATUS
        Atualizacao statusChange = historico.get(1);
        assertEquals(TipoAtualizacao.STATUS, statusChange.getTipo());
        assertTrue(statusChange.getTexto().contains("Responsável: Equipe Nova"));
        assertFalse(statusChange.getTexto().contains("Status:"));
    }

    @Test
    void rn4_aoSairDeAtrasadaParaEmAndamento_recarregaPrazo() {
        Pessoa p = novaPessoa("rn4-prazo");
        Solicitacao s = abrir(p, "Rua Atrasada, 1", Prioridade.ALTA); // prazo = hoje + 2

        // Envelhece a solicitação para ficar ATRASADA via RN4
        Solicitacao vencida = solicitacaoRepository.findById(s.getId()).orElseThrow();
        vencida.setPrazo(LocalDate.now().minusDays(1));
        solicitacaoRepository.save(vencida);
        solicitacaoService.atualizarSolicitacoesAtrasadas(); // vira ATRASADA

        Solicitacao atrasada = solicitacaoRepository.findById(s.getId()).orElseThrow();
        assertEquals(StatusSolicitacao.ATRASADA, atrasada.getStatus());
        LocalDate prazoVencido = atrasada.getPrazo();

        // ATRASADA -> EM_ANDAMENTO recalcula prazo a partir de HOJE
        SolicitacaoStatusUpdateDTO dto = dtoStatus(StatusSolicitacao.EM_ANDAMENTO);
        dto.setResponsavel("Equipe Teste");
        Solicitacao atualizada = solicitacaoService.atualizarStatus(s.getId(), dto, ADMIN_EMAIL);

        assertEquals(StatusSolicitacao.EM_ANDAMENTO, atualizada.getStatus());
        assertEquals(LocalDate.now().plusDays(2), atualizada.getPrazo(), "Prazo deve ser recalculado a partir de hoje (ALTA = 2 dias)");
        assertNotEquals(prazoVencido, atualizada.getPrazo(), "Prazo não pode ser o vencido");
    }

    @Test
    void rn4_automaticaAindaLevaAbertaVencidaParaAtrasada() {
        Pessoa p = novaPessoa("rn4-auto");
        Solicitacao s = abrir(p, "Rua Auto, 1", Prioridade.MEDIA);

        // Envelhece
        Solicitacao vencida = solicitacaoRepository.findById(s.getId()).orElseThrow();
        vencida.setPrazo(LocalDate.now().minusDays(1));
        solicitacaoRepository.save(vencida);

        // Qualquer consulta dispara RN4
        solicitacaoService.listarTodas();

        assertEquals(StatusSolicitacao.ATRASADA, solicitacaoRepository.findById(s.getId()).orElseThrow().getStatus());
    }

    @Test
    void dtoTrazTransicoesPermitidasCoerentesComStatusAtual() {
        Pessoa p = novaPessoa("dto-estados");
        Solicitacao s = abrir(p, "Rua DTO, 1", Prioridade.MEDIA); // ABERTA

        SolicitacaoResponseDTO dto = new SolicitacaoResponseDTO(s);

        assertEquals(StatusSolicitacao.ABERTA, dto.getStatus());
        assertTrue(dto.getTransicoesPermitidas().contains("EM_ANDAMENTO"));
        assertTrue(dto.getTransicoesPermitidas().contains("ENCERRADA"));
        assertFalse(dto.getTransicoesPermitidas().contains("ATRASADA"));
        assertFalse(dto.getTransicoesPermitidas().contains("ABERTA"));
        assertEquals(2, dto.getTransicoesPermitidas().size());
    }

    @Test
    void linhaDoTempoRegistraMudancaDeStatusComAnteriorENovo() {
        Pessoa p = novaPessoa("historico");
        Solicitacao s = abrir(p, "Rua Historico, 1", Prioridade.MEDIA); // ABERTA

        // ABERTA -> EM_ANDAMENTO
        SolicitacaoStatusUpdateDTO dto = dtoStatus(StatusSolicitacao.EM_ANDAMENTO);
        dto.setResponsavel("Equipe Norte");
        solicitacaoService.atualizarStatus(s.getId(), dto, ADMIN_EMAIL);

        List<Atualizacao> historico = atualizacaoRepository.findBySolicitacaoIdOrderByDataAscIdAsc(s.getId());
        assertEquals(2, historico.size()); // ABERTURA + STATUS
        Atualizacao statusChange = historico.get(1);
        assertEquals(TipoAtualizacao.STATUS, statusChange.getTipo());
        assertTrue(statusChange.getTexto().contains("Aberta"), "Texto deve conter status anterior");
        assertTrue(statusChange.getTexto().contains("Em andamento"), "Texto deve conter status novo");
        assertTrue(statusChange.getTexto().contains("→"), "Texto deve conter seta de transição");
    }

    @Test
    void atualizarStatus_atrasadaMesmoStatusComResponsavelNovo_sucessoPrazoNaoRenova() {
        Pessoa p = novaPessoa("atrasada-mesmo");
        Solicitacao s = abrir(p, "Rua Atrasada, 2", Prioridade.ALTA); // prazo = hoje + 2

        // Envelhece para ATRASADA via RN4
        Solicitacao vencida = solicitacaoRepository.findById(s.getId()).orElseThrow();
        vencida.setPrazo(LocalDate.now().minusDays(1));
        solicitacaoRepository.save(vencida);
        solicitacaoService.atualizarSolicitacoesAtrasadas();

        Solicitacao atrasada = solicitacaoRepository.findById(s.getId()).orElseThrow();
        LocalDate prazoOriginal = atrasada.getPrazo();

        // ATRASADA -> ATRASADA só com responsável novo
        SolicitacaoStatusUpdateDTO dto = dtoStatus(StatusSolicitacao.ATRASADA);
        dto.setResponsavel("Equipe Teste");
        Solicitacao atualizada = solicitacaoService.atualizarStatus(s.getId(), dto, ADMIN_EMAIL);

        assertEquals(StatusSolicitacao.ATRASADA, atualizada.getStatus());
        assertEquals("Equipe Teste", atualizada.getResponsavel());
        assertEquals(prazoOriginal, atualizada.getPrazo(), "Prazo NÃO deve ser renovado quando status não muda");
    }

    @Test
    void atualizarStatus_encerradaMesmoStatusComResolucaoNova_sucesso() {
        Pessoa p = novaPessoa("encerrada-mesmo");
        Solicitacao s = abrir(p, "Rua Encerrada, 1", Prioridade.MEDIA);

        // Fecha a solicitação
        SolicitacaoStatusUpdateDTO fechar = dtoStatus(StatusSolicitacao.ENCERRADA);
        fechar.setResolucao("Resolvido");
        solicitacaoService.atualizarStatus(s.getId(), fechar, ADMIN_EMAIL);

        // ENCERRADA -> ENCERRADA só com resolução nova
        SolicitacaoStatusUpdateDTO dto = dtoStatus(StatusSolicitacao.ENCERRADA);
        dto.setResolucao("Resolvido definitivamente");
        Solicitacao atualizada = solicitacaoService.atualizarStatus(s.getId(), dto, ADMIN_EMAIL);

        assertEquals(StatusSolicitacao.ENCERRADA, atualizada.getStatus());
        assertEquals("Resolvido definitivamente", atualizada.getResolucao());

        // Linha do tempo registra a nova resolução
        List<Atualizacao> historico = atualizacaoRepository.findBySolicitacaoIdOrderByDataAscIdAsc(s.getId());
        assertEquals(3, historico.size()); // ABERTURA + STATUS(encerrar) + STATUS(resolução nova)
        Atualizacao ultima = historico.get(2);
        assertTrue(ultima.getTexto().contains("Resolução: Resolvido definitivamente"));
        assertFalse(ultima.getTexto().contains("Status:"));
    }

    @Test
    void atualizarStatus_fecharDefineConcluidoEm() {
        Pessoa p = novaPessoa("fecha-concluido");
        Solicitacao s = abrir(p, "Rua Fecha, 1", Prioridade.MEDIA);

        // ABERTA -> ENCERRADA
        SolicitacaoStatusUpdateDTO dto = dtoStatus(StatusSolicitacao.ENCERRADA);
        dto.setResolucao("Resolvido");
        Solicitacao fechada = solicitacaoService.atualizarStatus(s.getId(), dto, ADMIN_EMAIL);

        assertEquals(StatusSolicitacao.ENCERRADA, fechada.getStatus());
        assertNotNull(fechada.getConcluidoEm(), "Ao encerrar, concluidoEm deve ser preenchido");
        // concluidoEm deve ser aproximadamente agora (dentro de poucos segundos)
        assertTrue(fechada.getConcluidoEm().isAfter(LocalDateTime.now().minusSeconds(10)),
                "concluidoEm deve ser timestamp recente");
    }

    @Test
    void atualizarStatus_reabrirLimpaConcluidoEm() {
        Pessoa p = novaPessoa("reabre-limpa");
        Solicitacao s = abrir(p, "Rua Reabre, 1", Prioridade.MEDIA);

        // Fecha primeiro
        SolicitacaoStatusUpdateDTO fechar = dtoStatus(StatusSolicitacao.ENCERRADA);
        fechar.setResolucao("Resolvido");
        Solicitacao fechada = solicitacaoService.atualizarStatus(s.getId(), fechar, ADMIN_EMAIL);
        assertNotNull(fechada.getConcluidoEm(), "concluidoEm deve estar preenchido após fechar");

        // Reabre (ENCERRADA -> ABERTA com justificativa)
        SolicitacaoStatusUpdateDTO reabrir = dtoStatus(StatusSolicitacao.ABERTA);
        reabrir.setJustificativaReabertura("Problema reapareceu");
        Solicitacao reaberta = solicitacaoService.atualizarStatus(s.getId(), reabrir, ADMIN_EMAIL);

        assertEquals(StatusSolicitacao.ABERTA, reaberta.getStatus());
        assertNull(reaberta.getConcluidoEm(), "Ao reabrir, concluidoEm deve ser limpo (null)");
        // Novo prazo deve ter sido recalculado a partir de hoje
        assertNotNull(reaberta.getPrazo());
    }

    @Test
    void atualizarStatus_atualizarApenasResolucaoNaoMudaConcluidoEm() {
        Pessoa p = novaPessoa("atualiza-resolucao");
        Solicitacao s = abrir(p, "Rua Resolucao, 1", Prioridade.MEDIA);

        // Fecha com resolução inicial
        SolicitacaoStatusUpdateDTO fechar = dtoStatus(StatusSolicitacao.ENCERRADA);
        fechar.setResolucao("Resolvido inicialmente");
        Solicitacao fechada = solicitacaoService.atualizarStatus(s.getId(), fechar, ADMIN_EMAIL);
        LocalDateTime concluidoEmOriginal = fechada.getConcluidoEm();
        assertNotNull(concluidoEmOriginal);

        // Atualiza APENAS a resolução (mesmo status ENCERRADA)
        SolicitacaoStatusUpdateDTO dto = dtoStatus(StatusSolicitacao.ENCERRADA);
        dto.setResolucao("Resolvido definitivamente com mais detalhes");
        Solicitacao atualizada = solicitacaoService.atualizarStatus(s.getId(), dto, ADMIN_EMAIL);

        assertEquals(StatusSolicitacao.ENCERRADA, atualizada.getStatus());
        assertEquals("Resolvido definitivamente com mais detalhes", atualizada.getResolucao());
        // concluidoEm NÃO deve mudar (tolerância para precisão de nanossegundos no H2)
        // H2 pode truncar nanossegundos diferentemente em leituras subsequentes
        java.time.Duration diff = java.time.Duration.between(concluidoEmOriginal, atualizada.getConcluidoEm()).abs();
        assertTrue(diff.getSeconds() <= 1,
                "concluidoEm não deve mudar (diferença <= 1s). Original: " + concluidoEmOriginal + " vs Atual: " + atualizada.getConcluidoEm());
    }
}
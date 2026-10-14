package com.projeto.problemasurbanos;

import com.projeto.problemasurbanos.dto.PessoaRequestDTO;
import com.projeto.problemasurbanos.dto.SolicitacaoStatusUpdateDTO;
import com.projeto.problemasurbanos.entity.*;
import com.projeto.problemasurbanos.exception.BusinessException;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Regras de negocio RN1 a RN4 e correcoes de integridade (chamando os servicos direto, sem HTTP). */
class RegrasDeNegocioTest extends TesteBase {

    // ---------- RN3 ----------

    @Test
    void rn3_prazoDependeDaPrioridade() {
        Pessoa p = novaPessoa("rn3");
        assertEquals(LocalDate.now().plusDays(2), abrir(p, "Rua Alta, 1", Prioridade.ALTA).getPrazo());
        assertEquals(LocalDate.now().plusDays(5), abrir(p, "Rua Media, 2", Prioridade.MEDIA).getPrazo());
        assertEquals(LocalDate.now().plusDays(10), abrir(p, "Rua Baixa, 3", Prioridade.BAIXA).getPrazo());
    }

    @Test
    void solicitacaoNasceAbertaEComHistoricoDeAbertura() {
        Pessoa p = novaPessoa("abertura");
        Solicitacao s = abrir(p, "Rua Nova, 10", Prioridade.MEDIA);
        assertEquals(StatusSolicitacao.ABERTA, s.getStatus());
        List<Atualizacao> historico = atualizacaoRepository.findBySolicitacaoIdOrderByDataAscIdAsc(s.getId());
        assertEquals(1, historico.size());
        assertEquals(TipoAtualizacao.ABERTURA, historico.get(0).getTipo());
    }

    // ---------- RN2 ----------

    @Test
    void rn2_quartaSolicitacaoIgualEmUmDiaEBloqueada() {
        Pessoa p = novaPessoa("rn2");
        for (int i = 0; i < 3; i++) {
            abrir(p, "Rua Repetida, 10", Prioridade.MEDIA);
        }
        BusinessException erro = assertThrows(BusinessException.class, () -> abrir(p, "Rua Repetida, 10", Prioridade.MEDIA));
        assertTrue(erro.getMessage().contains("Limite"));

        assertNotNull(abrir(p, "Outra Rua, 20", Prioridade.MEDIA), "outro local nao conta no limite");
        assertNotNull(abrir(novaPessoa("rn2b"), "Rua Repetida, 10", Prioridade.MEDIA), "outra pessoa tem o proprio limite");
    }

    @Test
    void falhaNaRegraNaoDeixaProblemaOrfao() {
        Pessoa p = novaPessoa("orfao");
        for (int i = 0; i < 3; i++) {
            abrir(p, "Rua Orfa, 5", Prioridade.ALTA);
        }
        long antes = problemaRepository.count();
        assertThrows(BusinessException.class, () -> abrir(p, "Rua Orfa, 5", Prioridade.ALTA));
        assertEquals(antes, problemaRepository.count(), "a transacao deve desfazer o problema criado");
    }

    @Test
    void categoriaInvalidaOuDesativadaNaoRegistra() {
        Pessoa p = novaPessoa("categoria");
        var dto = problema("Rua Qualquer, 1", Prioridade.BAIXA);
        dto.setCategoria("NAO_EXISTE");
        assertThrows(BusinessException.class, () -> solicitacaoService.registrarCompleto(dto, p.getEmail()));
        assertEquals(0, problemaRepository.count());
    }

    // ---------- RN1 ----------

    @Test
    void rn1_encerradaSoVoltaParaAbertaComJustificativa() {
        Pessoa p = novaPessoa("rn1");
        Solicitacao s = abrir(p, "Rua Reabrir, 1", Prioridade.ALTA);
        SolicitacaoStatusUpdateDTO encerrar = dtoStatus(StatusSolicitacao.ENCERRADA);
        encerrar.setResolucao("Buraco tapado");
        solicitacaoService.atualizarStatus(s.getId(), encerrar, ADMIN_EMAIL);

        // nao pode ir para outro status
        assertThrows(BusinessException.class,
                () -> solicitacaoService.atualizarStatus(s.getId(), dtoStatus(StatusSolicitacao.EM_ANDAMENTO), ADMIN_EMAIL));
        // reabrir sem justificativa
        assertThrows(BusinessException.class,
                () -> solicitacaoService.atualizarStatus(s.getId(), dtoStatus(StatusSolicitacao.ABERTA), ADMIN_EMAIL));
        SolicitacaoStatusUpdateDTO branca = dtoStatus(StatusSolicitacao.ABERTA);
        branca.setJustificativaReabertura("   ");
        assertThrows(BusinessException.class, () -> solicitacaoService.atualizarStatus(s.getId(), branca, ADMIN_EMAIL));

        // com justificativa: reabre e recalcula o prazo
        SolicitacaoStatusUpdateDTO reabrir = dtoStatus(StatusSolicitacao.ABERTA);
        reabrir.setJustificativaReabertura("O buraco voltou a abrir");
        Solicitacao reaberta = solicitacaoService.atualizarStatus(s.getId(), reabrir, ADMIN_EMAIL);
        assertEquals(StatusSolicitacao.ABERTA, reaberta.getStatus());
        assertEquals("O buraco voltou a abrir", reaberta.getJustificativaReabertura());
        assertEquals(LocalDate.now().plusDays(2), reaberta.getPrazo());
    }

    @Test
    void mudancaDeStatusFicaNaLinhaDoTempoENotificaOMunicipe() {
        Pessoa p = novaPessoa("notifica");
        Solicitacao s = abrir(p, "Rua Aviso, 3", Prioridade.MEDIA);
        SolicitacaoStatusUpdateDTO d = dtoStatus(StatusSolicitacao.EM_ANDAMENTO);
        d.setResponsavel("Equipe Sul");
        solicitacaoService.atualizarStatus(s.getId(), d, ADMIN_EMAIL);

        List<Atualizacao> historico = atualizacaoRepository.findBySolicitacaoIdOrderByDataAscIdAsc(s.getId());
        assertEquals(2, historico.size());
        assertTrue(historico.get(1).getTexto().contains("Equipe Sul"));

        List<Notificacao> avisos = notificacaoRepository.findTop30ByPessoaIdOrderByDataDescIdDesc(p.getId());
        assertEquals(1, avisos.size());
        assertTrue(avisos.get(0).getTexto().contains("atualizada"));
    }

    // ---------- RN4 ----------

    @Test
    void rn4_prazoVencidoViraAtrasadaMasEncerradaNao() {
        Pessoa p = novaPessoa("rn4");
        Solicitacao vencida = abrir(p, "Rua Vencida, 1", Prioridade.ALTA);
        Solicitacao encerrada = abrir(p, "Rua Encerrada, 2", Prioridade.ALTA);
        solicitacaoService.atualizarStatus(encerrada.getId(), dtoStatus(StatusSolicitacao.ENCERRADA), ADMIN_EMAIL);
        atrasarPrazo(vencida.getId());
        atrasarPrazo(encerrada.getId());

        solicitacaoService.listarTodas(); // a RN4 roda em toda consulta

        assertEquals(StatusSolicitacao.ATRASADA, solicitacaoRepository.findById(vencida.getId()).orElseThrow().getStatus());
        assertEquals(StatusSolicitacao.ENCERRADA, solicitacaoRepository.findById(encerrada.getId()).orElseThrow().getStatus());
        assertTrue(atualizacaoRepository.findBySolicitacaoIdOrderByDataAscIdAsc(vencida.getId()).stream()
                .anyMatch(a -> a.getTexto().contains("vencido")));
        assertFalse(notificacaoRepository.findTop30ByPessoaIdOrderByDataDescIdDesc(p.getId()).isEmpty());
    }

    @Test
    void rn4_tambemAtualizaAoBuscarPorId() {
        Pessoa p = novaPessoa("rn4id");
        Solicitacao s = abrir(p, "Rua Id, 1", Prioridade.MEDIA);
        atrasarPrazo(s.getId());
        Solicitacao lida = solicitacaoService.buscarPorId(s.getId(), p.getEmail(), false);
        assertEquals(StatusSolicitacao.ATRASADA, lida.getStatus());
    }

    // ---------- bloqueio, exclusao e comunidade ----------

    @Test
    void contaBloqueadaNaoAbreSolicitacaoAteDesbloquear() {
        Pessoa p = novaPessoa("bloqueio");
        pessoaService.bloquear(p.getId(), 7);
        BusinessException erro = assertThrows(BusinessException.class, () -> abrir(p, "Rua Bloqueada, 1", Prioridade.BAIXA));
        assertTrue(erro.getMessage().contains("bloqueada"));
        assertEquals(0, problemaRepository.count());

        pessoaService.bloquear(p.getId(), 0);
        assertNotNull(abrir(p, "Rua Bloqueada, 1", Prioridade.BAIXA));
    }

    @Test
    void administradorNaoPodeSerBloqueadoNemExcluido() {
        PessoaRequestDTO dto = new PessoaRequestDTO();
        dto.setNome("Admin Teste");
        dto.setEmail(ADMIN_EMAIL);
        dto.setCpf("99999999999");
        dto.setTelefone("(11) 98412-7634");
        dto.setSenha(SENHA);
        Pessoa admin = pessoaService.cadastrar(dto);

        assertThrows(BusinessException.class, () -> pessoaService.bloquear(admin.getId(), 7));
        assertThrows(BusinessException.class, () -> pessoaService.excluir(admin.getId()));
    }

    @Test
    void excluirPessoaSemSolicitacaoLimpaApoiosENotificacoes() {
        Pessoa dona = novaPessoa("dona");
        Pessoa apoiadora = novaPessoa("apoiadora");
        Solicitacao s = abrir(dona, "Rua Apoio, 7", Prioridade.MEDIA);
        comunidadeService.alternarApoio(s.getId(), apoiadora.getEmail());
        notificacaoService.notificar(apoiadora, "aviso qualquer", null);
        assertEquals(1, apoioRepository.count());

        pessoaService.excluir(apoiadora.getId()); // antes dava erro de chave estrangeira

        assertFalse(pessoaRepository.existsById(apoiadora.getId()));
        assertEquals(0, apoioRepository.count());
        assertTrue(notificacaoRepository.findTop30ByPessoaIdOrderByDataDescIdDesc(apoiadora.getId()).isEmpty());
    }

    @Test
    void pessoaComSolicitacoesNaoPodeSerExcluida() {
        Pessoa p = novaPessoa("comhistorico");
        abrir(p, "Rua Historico, 1", Prioridade.ALTA);
        BusinessException erro = assertThrows(BusinessException.class, () -> pessoaService.excluir(p.getId()));
        assertTrue(erro.getMessage().contains("bloqueio"));
        assertTrue(pessoaRepository.existsById(p.getId()));
    }

    @Test
    void apoioAlternaEnaoVaiNaPropriaOcorrencia() {
        Pessoa dona = novaPessoa("dona2");
        Pessoa outra = novaPessoa("outra");
        Pessoa terceira = novaPessoa("terceira");
        Solicitacao s = abrir(dona, "Rua Comunidade, 9", Prioridade.MEDIA);

        assertThrows(BusinessException.class, () -> comunidadeService.alternarApoio(s.getId(), dona.getEmail()));

        Map<String, Object> primeiro = comunidadeService.alternarApoio(s.getId(), outra.getEmail());
        assertEquals(true, primeiro.get("apoiou"));
        assertEquals(1L, ((Number) primeiro.get("apoios")).longValue());

        Map<String, Object> segundo = comunidadeService.alternarApoio(s.getId(), terceira.getEmail());
        assertEquals(2L, ((Number) segundo.get("apoios")).longValue());

        Map<String, Object> desfeito = comunidadeService.alternarApoio(s.getId(), outra.getEmail()); // apoiar de novo desfaz
        assertEquals(false, desfeito.get("apoiou"));
        assertEquals(1L, ((Number) desfeito.get("apoios")).longValue());
    }

    // ---------- auxiliares ----------

    private void atrasarPrazo(Long solicitacaoId) {
        Solicitacao s = solicitacaoRepository.findById(solicitacaoId).orElseThrow();
        s.setPrazo(LocalDate.now().minusDays(1));
        solicitacaoRepository.save(s);
    }
}

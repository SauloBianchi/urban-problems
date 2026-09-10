package com.projeto.problemasurbanos.service;

import com.projeto.problemasurbanos.dto.SolicitacaoRequestDTO;
import com.projeto.problemasurbanos.dto.SolicitacaoStatusUpdateDTO;
import com.projeto.problemasurbanos.entity.*;
import com.projeto.problemasurbanos.exception.BusinessException;
import com.projeto.problemasurbanos.exception.ResourceNotFoundException;
import com.projeto.problemasurbanos.repository.PessoaRepository;
import com.projeto.problemasurbanos.repository.ProblemaRepository;
import com.projeto.problemasurbanos.repository.SolicitacaoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class SolicitacaoService {

    // RN2 - limite de solicitacoes iguais por pessoa dentro dessa janela de tempo
    private static final int LIMITE_SOLICITACOES_IGUAIS = 3;
    private static final int JANELA_HORAS_LIMITE = 24;

    private final SolicitacaoRepository solicitacaoRepository;
    private final ProblemaRepository problemaRepository;
    private final PessoaRepository pessoaRepository;

    public SolicitacaoService(SolicitacaoRepository solicitacaoRepository,
                               ProblemaRepository problemaRepository,
                               PessoaRepository pessoaRepository) {
        this.solicitacaoRepository = solicitacaoRepository;
        this.problemaRepository = problemaRepository;
        this.pessoaRepository = pessoaRepository;
    }

    @Transactional
    public Solicitacao registrar(SolicitacaoRequestDTO dto) {
        Problema problema = problemaRepository.findById(dto.getProblemaId())
                .orElseThrow(() -> new ResourceNotFoundException("Problema nao encontrado com id: " + dto.getProblemaId()));
        Pessoa pessoa = pessoaRepository.findById(dto.getPessoaId())
                .orElseThrow(() -> new ResourceNotFoundException("Pessoa nao encontrada com id: " + dto.getPessoaId()));

        // RN2 - Limites: pessoa nao pode abrir dezenas de solicitacoes iguais em pouco tempo
        validarLimiteDeSolicitacoesIguais(pessoa, problema);

        Solicitacao solicitacao = new Solicitacao();
        solicitacao.setProblema(problema);
        solicitacao.setPessoa(pessoa);
        solicitacao.setStatus(StatusSolicitacao.ABERTA);

        // RN3 - Calculos automaticos: prazo calculado a partir da prioridade, nunca recebido via JSON
        solicitacao.setPrazo(calcularPrazo(LocalDate.now(), problema.getPrioridade()));

        return solicitacaoRepository.save(solicitacao);
    }

    // RN2
    private void validarLimiteDeSolicitacoesIguais(Pessoa pessoa, Problema problema) {
        // Janela de tempo em dias, pois o controle de data e feito em LocalDate.
        // Se quiser granularidade em horas, troque o campo dataAbertura para LocalDateTime.
        LocalDate desde = LocalDate.now().minusDays(JANELA_HORAS_LIMITE / 24);
        long quantidade = solicitacaoRepository
                .countByPessoaIdAndProblema_CategoriaIgnoreCaseAndProblema_LocalizacaoIgnoreCaseAndDataAberturaGreaterThanEqual(
                        pessoa.getId(), problema.getCategoria(), problema.getLocalizacao(), desde);

        if (quantidade >= LIMITE_SOLICITACOES_IGUAIS) {
            throw new BusinessException(
                    "Limite de solicitacoes iguais atingido para esta pessoa nesta regiao nas ultimas " + JANELA_HORAS_LIMITE + "h.");
        }
    }

    // RN3
    private LocalDate calcularPrazo(LocalDate dataAbertura, Prioridade prioridade) {
        // RN1 (regra de disponibilidade/negocio original): prioridade alta = prazo menor
        return switch (prioridade) {
            case ALTA -> dataAbertura.plusDays(2);
            case MEDIA -> dataAbertura.plusDays(5);
            case BAIXA -> dataAbertura.plusDays(10);
        };
    }

    public List<Solicitacao> listarTodas() {
        return solicitacaoRepository.findAll();
    }

    public Solicitacao buscarPorId(Long id) {
        return solicitacaoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Solicitacao nao encontrada com id: " + id));
    }

    public List<Solicitacao> listarPorPessoa(Long pessoaId) {
        return solicitacaoRepository.findByPessoaId(pessoaId);
    }

    public List<Solicitacao> listarPorProblema(Long problemaId) {
        return solicitacaoRepository.findByProblemaId(problemaId);
    }

    @Transactional
    public Solicitacao atualizarStatus(Long id, SolicitacaoStatusUpdateDTO dto) {
        Solicitacao solicitacao = buscarPorId(id);

        // RN1 - Disponibilidade/Status: solicitacao encerrada so pode voltar para aberta com justificativa
        if (solicitacao.getStatus() == StatusSolicitacao.ENCERRADA
                && dto.getStatus() == StatusSolicitacao.ABERTA) {
            if (dto.getJustificativaReabertura() == null || dto.getJustificativaReabertura().isBlank()) {
                throw new BusinessException(
                        "Uma solicitacao encerrada so pode ser reaberta com uma justificativa.");
            }
            solicitacao.setJustificativaReabertura(dto.getJustificativaReabertura());
        }

        solicitacao.setStatus(dto.getStatus());

        if (dto.getResponsavel() != null) {
            solicitacao.setResponsavel(dto.getResponsavel());
        }
        if (dto.getResolucao() != null) {
            solicitacao.setResolucao(dto.getResolucao());
        }

        return solicitacaoRepository.save(solicitacao);
    }

    // RN4 - Penalidades/Condicionais complexas: solicitacoes com prazo vencido mudam de status
    // automaticamente para ATRASADA. Chamado ao listar/consultar (poderia tambem virar um @Scheduled).
    @Transactional
    public void atualizarSolicitacoesAtrasadas() {
        List<Solicitacao> vencidas = solicitacaoRepository.findByStatusInAndPrazoBefore(
                List.of(StatusSolicitacao.ABERTA, StatusSolicitacao.EM_ANDAMENTO), LocalDate.now());

        for (Solicitacao solicitacao : vencidas) {
            solicitacao.setStatus(StatusSolicitacao.ATRASADA);
        }
        solicitacaoRepository.saveAll(vencidas);
    }
}

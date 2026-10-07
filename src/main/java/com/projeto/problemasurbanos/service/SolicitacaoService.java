package com.projeto.problemasurbanos.service;

import com.projeto.problemasurbanos.dto.SolicitacaoRequestDTO;
import com.projeto.problemasurbanos.dto.SolicitacaoStatusUpdateDTO;
import com.projeto.problemasurbanos.entity.*;
import com.projeto.problemasurbanos.exception.BusinessException;
import com.projeto.problemasurbanos.exception.ResourceNotFoundException;
import com.projeto.problemasurbanos.repository.PessoaRepository;
import com.projeto.problemasurbanos.repository.ProblemaRepository;
import com.projeto.problemasurbanos.repository.SolicitacaoRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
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
    public Solicitacao registrar(SolicitacaoRequestDTO dto, String emailAutenticado) {
        Problema problema = problemaRepository.findById(dto.getProblemaId())
                .orElseThrow(() -> new ResourceNotFoundException("Problema nao encontrado com id: " + dto.getProblemaId()));
        Pessoa pessoa = pessoaRepository.findById(dto.getPessoaId())
                .orElseThrow(() -> new ResourceNotFoundException("Pessoa nao encontrada com id: " + dto.getPessoaId()));

        // Ninguem abre solicitacao em nome de outra pessoa
        if (!pessoa.getEmail().equalsIgnoreCase(emailAutenticado)) {
            throw new AccessDeniedException("Voce so pode abrir solicitacoes em seu proprio nome.");
        }

        // RN2 - pessoa nao pode abrir dezenas de solicitacoes iguais em pouco tempo
        validarLimiteDeSolicitacoesIguais(pessoa, problema);

        Solicitacao solicitacao = new Solicitacao();
        solicitacao.setProblema(problema);
        solicitacao.setPessoa(pessoa);
        solicitacao.setStatus(StatusSolicitacao.ABERTA);

        // RN3 - prazo calculado a partir da prioridade, nunca recebido via JSON
        solicitacao.setPrazo(calcularPrazo(LocalDate.now(), problema.getPrioridade()));

        return solicitacaoRepository.save(solicitacao);
    }

    // RN2 - Limite de solicitacoes iguais (mesma pessoa + mesma categoria + mesma localizacao) em 24h
    private void validarLimiteDeSolicitacoesIguais(Pessoa pessoa, Problema problema) {
        LocalDateTime desde = LocalDateTime.now().minusHours(JANELA_HORAS_LIMITE);
        long quantidade = solicitacaoRepository
                .countByPessoaIdAndProblema_CategoriaAndProblema_LocalizacaoIgnoreCaseAndDataAberturaGreaterThanEqual(
                        pessoa.getId(), problema.getCategoria(), problema.getLocalizacao(), desde);

        if (quantidade >= LIMITE_SOLICITACOES_IGUAIS) {
            throw new BusinessException(
                    "Limite de " + LIMITE_SOLICITACOES_IGUAIS + " solicitacoes iguais atingido para esta pessoa "
                            + "nesta regiao nas ultimas " + JANELA_HORAS_LIMITE + "h.");
        }
    }

    // RN3 - prioridade mais alta = prazo menor
    private LocalDate calcularPrazo(LocalDate dataBase, Prioridade prioridade) {
        return switch (prioridade) {
            case ALTA -> dataBase.plusDays(2);
            case MEDIA -> dataBase.plusDays(5);
            case BAIXA -> dataBase.plusDays(10);
        };
    }

    // ---- Consultas: todas passam pela RN4 antes de devolver os dados ----

    @Transactional
    public List<Solicitacao> listarTodas() {
        atualizarSolicitacoesAtrasadas();
        return solicitacaoRepository.findAll();
    }

    @Transactional
    public Solicitacao buscarPorId(Long id) {
        atualizarSolicitacoesAtrasadas();
        return obterPorId(id);
    }

    @Transactional
    public List<Solicitacao> listarPorPessoa(Long pessoaId) {
        atualizarSolicitacoesAtrasadas();
        return solicitacaoRepository.findByPessoaId(pessoaId);
    }

    @Transactional
    public List<Solicitacao> listarPorProblema(Long problemaId) {
        atualizarSolicitacoesAtrasadas();
        return solicitacaoRepository.findByProblemaId(problemaId);
    }

    @Transactional
    public List<Solicitacao> listarPorStatus(StatusSolicitacao status) {
        atualizarSolicitacoesAtrasadas();
        return solicitacaoRepository.findByStatus(status);
    }

    // Busca interna, sem efeitos colaterais (usada ao atualizar)
    private Solicitacao obterPorId(Long id) {
        return solicitacaoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Solicitacao nao encontrada com id: " + id));
    }

    @Transactional
    public Solicitacao atualizarStatus(Long id, SolicitacaoStatusUpdateDTO dto) {
        Solicitacao solicitacao = obterPorId(id);
        StatusSolicitacao novoStatus = dto.getStatus();

        // RN1 - solicitacao encerrada so pode voltar para ABERTA, e somente com justificativa
        if (solicitacao.getStatus() == StatusSolicitacao.ENCERRADA
                && novoStatus != StatusSolicitacao.ENCERRADA) {
            if (novoStatus != StatusSolicitacao.ABERTA) {
                throw new BusinessException(
                        "Uma solicitacao encerrada so pode voltar para ABERTA, e somente com justificativa.");
            }
            if (dto.getJustificativaReabertura() == null || dto.getJustificativaReabertura().isBlank()) {
                throw new BusinessException(
                        "Uma solicitacao encerrada so pode ser reaberta com uma justificativa.");
            }
            solicitacao.setJustificativaReabertura(dto.getJustificativaReabertura());
            // Novo prazo a partir da reabertura; senao ela voltaria ja vencida e viraria ATRASADA na hora (RN4)
            solicitacao.setPrazo(calcularPrazo(LocalDate.now(), solicitacao.getProblema().getPrioridade()));
        }

        solicitacao.setStatus(novoStatus);

        if (dto.getResponsavel() != null) {
            solicitacao.setResponsavel(dto.getResponsavel());
        }
        if (dto.getResolucao() != null) {
            solicitacao.setResolucao(dto.getResolucao());
        }

        return solicitacaoRepository.save(solicitacao);
    }

    // RN4 - solicitacoes com prazo vencido (e ainda nao encerradas) mudam para ATRASADA automaticamente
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

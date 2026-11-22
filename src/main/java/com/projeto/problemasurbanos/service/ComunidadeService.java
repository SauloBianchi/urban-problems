package com.projeto.problemasurbanos.service;

import com.projeto.problemasurbanos.dto.OcorrenciaComunidadeDTO;
import com.projeto.problemasurbanos.entity.Apoio;
import com.projeto.problemasurbanos.entity.Pessoa;
import com.projeto.problemasurbanos.entity.Problema;
import com.projeto.problemasurbanos.entity.Solicitacao;
import com.projeto.problemasurbanos.entity.StatusSolicitacao;
import com.projeto.problemasurbanos.exception.AuthenticationFailedException;
import com.projeto.problemasurbanos.exception.BusinessException;
import com.projeto.problemasurbanos.exception.ResourceNotFoundException;
import com.projeto.problemasurbanos.repository.ApoioRepository;
import com.projeto.problemasurbanos.repository.PessoaRepository;
import com.projeto.problemasurbanos.repository.SolicitacaoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** Ocorrencias em aberto na cidade e o "apoio" da comunidade (cada pessoa apoia uma vez, nunca a propria). */
@Service
public class ComunidadeService {

    private final SolicitacaoRepository solicitacaoRepository;
    private final ApoioRepository apoioRepository;
    private final PessoaRepository pessoaRepository;

    public ComunidadeService(SolicitacaoRepository solicitacaoRepository, ApoioRepository apoioRepository,
                             PessoaRepository pessoaRepository) {
        this.solicitacaoRepository = solicitacaoRepository;
        this.apoioRepository = apoioRepository;
        this.pessoaRepository = pessoaRepository;
    }

    @Transactional(readOnly = true)
    public List<OcorrenciaComunidadeDTO> listar(String email) {
        Pessoa eu = pessoa(email);
        Set<Long> meusApoios = apoioRepository.findByPessoaId(eu.getId()).stream()
                .map(a -> a.getSolicitacao().getId()).collect(Collectors.toSet());
        Map<Long, Long> contagem = new java.util.HashMap<>();
        for (Object[] linha : apoioRepository.contarPorSolicitacao()) {
            contagem.put((Long) linha[0], (Long) linha[1]);
        }

        return solicitacaoRepository.findAll().stream()
                .filter(s -> s.getStatus() != StatusSolicitacao.ENCERRADA)
                .map(s -> {
                    Problema p = s.getProblema();
                    String desc = p.getDescricao().length() > 240 ? p.getDescricao().substring(0, 240) + "…" : p.getDescricao();
                    return new OcorrenciaComunidadeDTO(s.getId(), p.getCategoria(), p.getLocalizacao(), desc, p.getPrioridade(),
                            s.getStatus(), p.getLatitude(), p.getLongitude(), s.getDataAbertura(),
                            contagem.getOrDefault(s.getId(), 0L), meusApoios.contains(s.getId()),
                            s.getPessoa().getId().equals(eu.getId()));
                })
                .sorted(Comparator.comparingLong(OcorrenciaComunidadeDTO::apoios).reversed()
                        .thenComparing(Comparator.comparing(OcorrenciaComunidadeDTO::id).reversed()))
                .toList();
    }

    // Apoia; se ja apoiava, desfaz
    @Transactional
    public Map<String, Object> alternarApoio(Long solicitacaoId, String email) {
        Solicitacao s = solicitacaoRepository.findById(solicitacaoId)
                .orElseThrow(() -> new ResourceNotFoundException("Solicitacao nao encontrada com id: " + solicitacaoId));
        Pessoa eu = pessoa(email);
        if (s.getPessoa().getId().equals(eu.getId())) {
            throw new BusinessException("Voce nao pode apoiar a propria ocorrencia.");
        }
        if (s.getStatus() == StatusSolicitacao.ENCERRADA) {
            throw new BusinessException("Esta ocorrencia ja foi encerrada.");
        }
        var existente = apoioRepository.findBySolicitacaoIdAndPessoaId(s.getId(), eu.getId());
        boolean apoiou;
        if (existente.isPresent()) {
            apoioRepository.delete(existente.get());
            apoiou = false;
        } else {
            Apoio a = new Apoio();
            a.setSolicitacao(s);
            a.setPessoa(eu);
            apoioRepository.save(a);
            apoiou = true;
        }
        return Map.of("apoiou", apoiou, "apoios", apoioRepository.countBySolicitacaoId(s.getId()));
    }

    private Pessoa pessoa(String email) {
        return pessoaRepository.findByEmail(email)
                .orElseThrow(() -> new AuthenticationFailedException("Sessao invalida. Entre novamente."));
    }
}

package com.projeto.problemasurbanos.service;

import com.projeto.problemasurbanos.dto.AvaliacaoRequestDTO;
import com.projeto.problemasurbanos.dto.ResumoAvaliacoesDTO;
import com.projeto.problemasurbanos.entity.Atualizacao;
import com.projeto.problemasurbanos.entity.Avaliacao;
import com.projeto.problemasurbanos.entity.Solicitacao;
import com.projeto.problemasurbanos.entity.StatusSolicitacao;
import com.projeto.problemasurbanos.entity.TipoAtualizacao;
import com.projeto.problemasurbanos.exception.BusinessException;
import com.projeto.problemasurbanos.exception.ResourceNotFoundException;
import com.projeto.problemasurbanos.repository.AtualizacaoRepository;
import com.projeto.problemasurbanos.repository.AvaliacaoRepository;
import com.projeto.problemasurbanos.repository.SolicitacaoRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Regras (decisao conservadora, documentada no README): so quem registrou avalia; so depois de ENCERRADA; uma avaliacao por
 * solicitacao (mesmo que ela seja reaberta e encerrada de novo); a restricao unica do banco cobre cliques simultaneos.
 */
@Service
public class AvaliacaoService {

    private final AvaliacaoRepository avaliacaoRepository;
    private final SolicitacaoRepository solicitacaoRepository;
    private final AtualizacaoRepository atualizacaoRepository;

    public AvaliacaoService(AvaliacaoRepository avaliacaoRepository, SolicitacaoRepository solicitacaoRepository,
                            AtualizacaoRepository atualizacaoRepository) {
        this.avaliacaoRepository = avaliacaoRepository;
        this.solicitacaoRepository = solicitacaoRepository;
        this.atualizacaoRepository = atualizacaoRepository;
    }

    @Transactional
    public Avaliacao avaliar(Long solicitacaoId, AvaliacaoRequestDTO dto, String email) {
        Solicitacao solicitacao = obter(solicitacaoId);
        if (!solicitacao.getPessoa().getEmail().equalsIgnoreCase(email)) {
            throw new AccessDeniedException("Somente quem registrou a ocorrencia pode avaliar o atendimento.");
        }
        if (solicitacao.getStatus() != StatusSolicitacao.ENCERRADA) {
            throw new BusinessException("O atendimento so pode ser avaliado depois que a solicitacao for encerrada.");
        }
        if (avaliacaoRepository.existsBySolicitacaoId(solicitacaoId)) {
            throw new BusinessException("Esta solicitacao ja foi avaliada.");
        }
        Avaliacao avaliacao = new Avaliacao();
        avaliacao.setSolicitacao(solicitacao);
        avaliacao.setPessoa(solicitacao.getPessoa());
        avaliacao.setNota(dto.getNota());
        avaliacao.setComentario(dto.getComentario());
        Avaliacao salva = avaliacaoRepository.save(avaliacao);

        Atualizacao linha = new Atualizacao();
        linha.setSolicitacao(solicitacao);
        linha.setTipo(TipoAtualizacao.COMENTARIO);
        linha.setTexto("Avaliação do atendimento: " + dto.getNota() + " de 5 estrelas");
        linha.setAutor(solicitacao.getPessoa().getNome());
        atualizacaoRepository.save(linha);
        return salva;
    }

    // Dono ou administrador; vazio quando ainda nao foi avaliada
    @Transactional(readOnly = true)
    public Optional<Avaliacao> buscar(Long solicitacaoId, String email, boolean admin) {
        Solicitacao solicitacao = obter(solicitacaoId);
        if (!admin && !solicitacao.getPessoa().getEmail().equalsIgnoreCase(email)) {
            throw new AccessDeniedException("Voce nao tem acesso a esta solicitacao.");
        }
        return avaliacaoRepository.findBySolicitacaoId(solicitacaoId);
    }

    @Transactional(readOnly = true)
    public ResumoAvaliacoesDTO resumo() {
        Map<Integer, Long> porNota = new LinkedHashMap<>();
        for (int nota = 1; nota <= 5; nota++) {
            porNota.put(nota, 0L);
        }
        long total = 0;
        for (Object[] linha : avaliacaoRepository.distribuicao()) {
            long quantidade = (Long) linha[1];
            porNota.put((Integer) linha[0], quantidade);
            total += quantidade;
        }
        Double media = avaliacaoRepository.mediaGeral();
        return new ResumoAvaliacoesDTO(total, media == null ? null : Math.round(media * 100.0) / 100.0, porNota);
    }

    private Solicitacao obter(Long id) {
        return solicitacaoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Solicitacao nao encontrada com id: " + id));
    }
}

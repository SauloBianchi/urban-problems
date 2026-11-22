package com.projeto.problemasurbanos.service;

import com.projeto.problemasurbanos.dto.IntervencaoRequestDTO;
import com.projeto.problemasurbanos.dto.IntervencaoResponseDTO;
import com.projeto.problemasurbanos.entity.Equipe;
import com.projeto.problemasurbanos.entity.Infraestrutura;
import com.projeto.problemasurbanos.entity.Intervencao;
import com.projeto.problemasurbanos.entity.Obra;
import com.projeto.problemasurbanos.entity.Pessoa;
import com.projeto.problemasurbanos.entity.Solicitacao;
import com.projeto.problemasurbanos.exception.BusinessException;
import com.projeto.problemasurbanos.exception.ResourceNotFoundException;
import com.projeto.problemasurbanos.repository.EquipeRepository;
import com.projeto.problemasurbanos.repository.InfraestruturaRepository;
import com.projeto.problemasurbanos.repository.IntervencaoRepository;
import com.projeto.problemasurbanos.repository.ObraRepository;
import com.projeto.problemasurbanos.repository.PessoaRepository;
import com.projeto.problemasurbanos.repository.SolicitacaoRepository;
import com.projeto.problemasurbanos.repository.UsoMaterialRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Historico de manutencoes de uma infraestrutura (so administracao). Uma intervencao pode ter nascido de uma obra
 * e/ou de uma ocorrencia; se a ocorrencia ja estiver ligada a OUTRA infraestrutura, o registro e recusado.
 * Intervencoes com materiais lancados nao podem ser excluidas.
 */
@Service
public class IntervencaoService {

    private final IntervencaoRepository intervencaoRepository;
    private final InfraestruturaRepository infraestruturaRepository;
    private final ObraRepository obraRepository;
    private final SolicitacaoRepository solicitacaoRepository;
    private final EquipeRepository equipeRepository;
    private final PessoaRepository pessoaRepository;
    private final UsoMaterialRepository usoMaterialRepository;

    public IntervencaoService(IntervencaoRepository intervencaoRepository, InfraestruturaRepository infraestruturaRepository,
                              ObraRepository obraRepository, SolicitacaoRepository solicitacaoRepository,
                              EquipeRepository equipeRepository, PessoaRepository pessoaRepository,
                              UsoMaterialRepository usoMaterialRepository) {
        this.intervencaoRepository = intervencaoRepository;
        this.infraestruturaRepository = infraestruturaRepository;
        this.obraRepository = obraRepository;
        this.solicitacaoRepository = solicitacaoRepository;
        this.equipeRepository = equipeRepository;
        this.pessoaRepository = pessoaRepository;
        this.usoMaterialRepository = usoMaterialRepository;
    }

    @Transactional
    public IntervencaoResponseDTO criar(Long infraestruturaId, IntervencaoRequestDTO dto, String emailAutor) {
        Infraestrutura infra = infraestruturaRepository.findById(infraestruturaId)
                .orElseThrow(() -> new ResourceNotFoundException("Infraestrutura nao encontrada com id: " + infraestruturaId));
        if (!infra.isAtivo()) {
            throw new BusinessException("A infraestrutura esta desativada: reative-a antes de registrar intervencoes.");
        }
        Intervencao i = new Intervencao();
        i.setInfraestrutura(infra);
        i.setAutor(pessoaRepository.findByEmail(emailAutor).map(Pessoa::getNome).orElse(emailAutor));
        aplicar(i, dto);
        return new IntervencaoResponseDTO(intervencaoRepository.save(i));
    }

    @Transactional
    public IntervencaoResponseDTO atualizar(Long id, IntervencaoRequestDTO dto) {
        Intervencao i = obter(id);
        aplicar(i, dto);
        return new IntervencaoResponseDTO(intervencaoRepository.save(i));
    }

    @Transactional
    public void excluir(Long id) {
        Intervencao i = obter(id);
        if (usoMaterialRepository.countByIntervencaoId(id) > 0) {
            throw new BusinessException("Esta intervencao tem materiais lancados: remova os lancamentos antes de exclui-la.");
        }
        intervencaoRepository.delete(i);
    }

    private Intervencao obter(Long id) {
        return intervencaoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Intervencao nao encontrada com id: " + id));
    }

    private void aplicar(Intervencao i, IntervencaoRequestDTO dto) {
        Obra obra = null;
        if (dto.getObraId() != null) {
            obra = obraRepository.findById(dto.getObraId())
                    .orElseThrow(() -> new ResourceNotFoundException("Obra nao encontrada com id: " + dto.getObraId()));
        }
        Solicitacao solicitacao = null;
        if (dto.getSolicitacaoId() != null) {
            solicitacao = solicitacaoRepository.findById(dto.getSolicitacaoId())
                    .orElseThrow(() -> new ResourceNotFoundException("Solicitacao nao encontrada com id: " + dto.getSolicitacaoId()));
            if (solicitacao.getInfraestrutura() != null && !solicitacao.getInfraestrutura().getId().equals(i.getInfraestrutura().getId())) {
                throw new BusinessException("A ocorrencia ja esta ligada a outra infraestrutura ("
                        + solicitacao.getInfraestrutura().getCodigo() + ").");
            }
        }
        Equipe equipe = null;
        if (dto.getEquipeId() != null) {
            equipe = equipeRepository.findById(dto.getEquipeId())
                    .orElseThrow(() -> new ResourceNotFoundException("Equipe nao encontrada com id: " + dto.getEquipeId()));
            if ((i.getEquipe() == null || !i.getEquipe().getId().equals(equipe.getId())) && !equipe.isAtiva()) {
                throw new BusinessException("A equipe escolhida esta desativada.");
            }
        }
        // Materiais ja lancados herdam a obra da intervencao: trocar a obra depois deixaria os lancamentos desencontrados
        Long obraAtual = i.getObra() != null ? i.getObra().getId() : null;
        Long obraNova = obra != null ? obra.getId() : null;
        if (i.getId() != null && !java.util.Objects.equals(obraAtual, obraNova) && usoMaterialRepository.countByIntervencaoId(i.getId()) > 0) {
            throw new BusinessException("Esta intervencao tem materiais lancados: a obra dela nao pode ser alterada.");
        }
        i.setData(dto.getData());
        i.setTipo(dto.getTipo());
        i.setDescricao(dto.getDescricao());
        i.setObra(obra);
        i.setSolicitacao(solicitacao);
        i.setEquipe(equipe);
    }
}

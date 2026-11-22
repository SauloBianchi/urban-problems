package com.projeto.problemasurbanos.service;

import com.projeto.problemasurbanos.dto.EquipeRequestDTO;
import com.projeto.problemasurbanos.dto.EquipeResponseDTO;
import com.projeto.problemasurbanos.entity.Equipe;
import com.projeto.problemasurbanos.entity.Funcionario;
import com.projeto.problemasurbanos.entity.Solicitacao;
import com.projeto.problemasurbanos.entity.StatusSolicitacao;
import com.projeto.problemasurbanos.exception.BusinessException;
import com.projeto.problemasurbanos.exception.ResourceNotFoundException;
import com.projeto.problemasurbanos.repository.CategoriaRepository;
import com.projeto.problemasurbanos.repository.EquipeRepository;
import com.projeto.problemasurbanos.repository.FuncionarioRepository;
import com.projeto.problemasurbanos.repository.SolicitacaoRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
public class EquipeService {

    // Solicitacoes que ainda exigem trabalho da equipe
    static final List<StatusSolicitacao> EM_ABERTO =
            List.of(StatusSolicitacao.ABERTA, StatusSolicitacao.EM_ANDAMENTO, StatusSolicitacao.ATRASADA);

    private final EquipeRepository equipeRepository;
    private final FuncionarioRepository funcionarioRepository;
    private final SolicitacaoRepository solicitacaoRepository;
    private final CategoriaRepository categoriaRepository;

    public EquipeService(EquipeRepository equipeRepository, FuncionarioRepository funcionarioRepository,
                         SolicitacaoRepository solicitacaoRepository, CategoriaRepository categoriaRepository) {
        this.equipeRepository = equipeRepository;
        this.funcionarioRepository = funcionarioRepository;
        this.solicitacaoRepository = solicitacaoRepository;
        this.categoriaRepository = categoriaRepository;
    }

    @Transactional(readOnly = true)
    public List<EquipeResponseDTO> listar() {
        return equipeRepository.findAllByOrderByNomeAsc().stream().map(this::resposta).toList();
    }

    @Transactional(readOnly = true)
    public EquipeResponseDTO buscar(Long id) {
        return resposta(obter(id));
    }

    @Transactional
    public EquipeResponseDTO criar(EquipeRequestDTO dto) {
        if (equipeRepository.existsByNomeIgnoreCase(dto.getNome())) {
            throw new BusinessException("Ja existe uma equipe com este nome.");
        }
        Equipe equipe = new Equipe();
        aplicar(equipe, dto);
        return resposta(equipeRepository.save(equipe));
    }

    @Transactional
    public EquipeResponseDTO atualizar(Long id, EquipeRequestDTO dto) {
        Equipe equipe = obter(id);
        if (equipeRepository.existsByNomeIgnoreCaseAndIdNot(dto.getNome(), id)) {
            throw new BusinessException("Ja existe outra equipe com este nome.");
        }
        aplicar(equipe, dto);
        return resposta(equipeRepository.save(equipe));
    }

    // Equipes nao sao apagadas (o historico das solicitacoes aponta para elas): sao desativadas
    @Transactional
    public EquipeResponseDTO alterarSituacao(Long id, boolean ativa) {
        Equipe equipe = obter(id);
        if (!ativa && solicitacaoRepository.countByEquipeIdAndStatusIn(id, EM_ABERTO) > 0) {
            throw new BusinessException("A equipe ainda tem solicitacoes em aberto. Encaminhe-as para outra equipe antes de desativar.");
        }
        equipe.setAtiva(ativa);
        return resposta(equipeRepository.save(equipe));
    }

    @Transactional(readOnly = true)
    public List<Solicitacao> solicitacoesDaEquipe(Long equipeId) {
        obter(equipeId);
        return solicitacaoRepository.findByEquipeId(equipeId);
    }

    // Funcionario ve so as solicitacoes da propria equipe. O vinculo e conferido no banco (nao so pelo papel da sessao),
    // para que um desligamento valha imediatamente.
    @Transactional(readOnly = true)
    public List<Solicitacao> solicitacoesDaMinhaEquipe(String email) {
        Funcionario f = funcionarioRepository.findByPessoaEmailIgnoreCaseAndAtivoTrue(email)
                .orElseThrow(() -> new AccessDeniedException("Voce nao esta vinculado a uma equipe ativa."));
        return solicitacaoRepository.findByEquipeId(f.getEquipe().getId());
    }

    Equipe obter(Long id) {
        return equipeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Equipe nao encontrada com id: " + id));
    }

    private void aplicar(Equipe equipe, EquipeRequestDTO dto) {
        Set<String> codigos = new LinkedHashSet<>();
        for (String codigo : dto.getEspecialidades()) {
            String c = codigo == null ? "" : codigo.trim();
            if (c.isEmpty()) {
                continue;
            }
            if (!categoriaRepository.existsByCodigo(c)) {
                throw new BusinessException("Categoria desconhecida: " + c);
            }
            codigos.add(c);
        }
        equipe.setNome(dto.getNome());
        equipe.setDescricao(dto.getDescricao());
        equipe.getEspecialidades().clear();
        equipe.getEspecialidades().addAll(codigos);
    }

    private EquipeResponseDTO resposta(Equipe e) {
        return new EquipeResponseDTO(e, funcionarioRepository.countByEquipeIdAndAtivoTrue(e.getId()),
                solicitacaoRepository.countByEquipeIdAndStatusIn(e.getId(), EM_ABERTO));
    }
}

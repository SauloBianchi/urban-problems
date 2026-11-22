package com.projeto.problemasurbanos.service;

import com.projeto.problemasurbanos.dto.ServicoPublicoRequestDTO;
import com.projeto.problemasurbanos.dto.ServicoPublicoResponseDTO;
import com.projeto.problemasurbanos.entity.Categoria;
import com.projeto.problemasurbanos.entity.Secretaria;
import com.projeto.problemasurbanos.entity.ServicoPublico;
import com.projeto.problemasurbanos.exception.BusinessException;
import com.projeto.problemasurbanos.exception.ResourceNotFoundException;
import com.projeto.problemasurbanos.repository.AvisoRepository;
import com.projeto.problemasurbanos.repository.CategoriaRepository;
import com.projeto.problemasurbanos.repository.SecretariaRepository;
import com.projeto.problemasurbanos.repository.ServicoPublicoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Catalogo de servicos publicos. Todos veem os ativos; so a administracao cria, edita e desativa.
 * Servico citado em avisos nao e excluido (so desativado). O pedido do servico e uma ocorrencia comum
 * (a tela leva ao registro com a categoria ou o grupo ja escolhidos).
 */
@Service
public class ServicoPublicoService {

    private final ServicoPublicoRepository servicoRepository;
    private final CategoriaRepository categoriaRepository;
    private final SecretariaRepository secretariaRepository;
    private final AvisoRepository avisoRepository;

    public ServicoPublicoService(ServicoPublicoRepository servicoRepository, CategoriaRepository categoriaRepository,
                                 SecretariaRepository secretariaRepository, AvisoRepository avisoRepository) {
        this.servicoRepository = servicoRepository;
        this.categoriaRepository = categoriaRepository;
        this.secretariaRepository = secretariaRepository;
        this.avisoRepository = avisoRepository;
    }

    @Transactional(readOnly = true)
    public List<ServicoPublicoResponseDTO> listar(boolean incluirInativos) {
        List<ServicoPublico> lista = incluirInativos ? servicoRepository.findAllByOrderByNomeAsc() : servicoRepository.findByAtivoTrueOrderByNomeAsc();
        return lista.stream().map(this::resposta).toList();
    }

    // Morador nao enxerga servico desativado, nem pelo id
    @Transactional(readOnly = true)
    public ServicoPublicoResponseDTO buscar(Long id, boolean admin) {
        ServicoPublico s = obter(id);
        if (!admin && !s.isAtivo()) {
            throw new ResourceNotFoundException("Servico nao encontrado com id: " + id);
        }
        return resposta(s);
    }

    @Transactional
    public ServicoPublicoResponseDTO criar(ServicoPublicoRequestDTO dto) {
        if (servicoRepository.existsByNomeIgnoreCase(dto.getNome())) {
            throw new BusinessException("Ja existe um servico com este nome.");
        }
        ServicoPublico s = new ServicoPublico();
        aplicar(s, dto);
        return resposta(servicoRepository.save(s));
    }

    @Transactional
    public ServicoPublicoResponseDTO atualizar(Long id, ServicoPublicoRequestDTO dto) {
        ServicoPublico s = obter(id);
        if (servicoRepository.existsByNomeIgnoreCaseAndIdNot(dto.getNome(), id)) {
            throw new BusinessException("Ja existe um servico com este nome.");
        }
        aplicar(s, dto);
        return resposta(servicoRepository.save(s));
    }

    @Transactional
    public ServicoPublicoResponseDTO alterarSituacao(Long id, boolean ativo) {
        ServicoPublico s = obter(id);
        s.setAtivo(ativo);
        return resposta(servicoRepository.save(s));
    }

    @Transactional
    public void excluir(Long id) {
        ServicoPublico s = obter(id);
        if (avisoRepository.countByServicoId(id) > 0) {
            throw new BusinessException("Este servico e citado em avisos: desative em vez de excluir.");
        }
        servicoRepository.delete(s);
    }

    private ServicoPublico obter(Long id) {
        return servicoRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Servico nao encontrado com id: " + id));
    }

    private ServicoPublicoResponseDTO resposta(ServicoPublico s) {
        String nomeCategoria = s.getCategoriaCodigo() == null ? null
                : categoriaRepository.findByCodigo(s.getCategoriaCodigo()).map(Categoria::getNome).orElse(null);
        return new ServicoPublicoResponseDTO(s, nomeCategoria);
    }

    private void aplicar(ServicoPublico s, ServicoPublicoRequestDTO dto) {
        if (dto.getCategoriaCodigo() != null && !categoriaRepository.existsByCodigo(dto.getCategoriaCodigo())) {
            throw new BusinessException("Categoria de ocorrencia inexistente: " + dto.getCategoriaCodigo());
        }
        Secretaria secretaria = null;
        if (dto.getSecretariaId() != null) {
            secretaria = secretariaRepository.findById(dto.getSecretariaId())
                    .orElseThrow(() -> new ResourceNotFoundException("Secretaria nao encontrada com id: " + dto.getSecretariaId()));
            if (!secretaria.isAtiva() && (s.getSecretaria() == null || !s.getSecretaria().getId().equals(secretaria.getId()))) {
                throw new BusinessException("A secretaria escolhida esta desativada.");
            }
        }
        s.setNome(dto.getNome());
        s.setDescricao(dto.getDescricao());
        s.setRequisitos(dto.getRequisitos());
        s.setInformacoesNecessarias(dto.getInformacoesNecessarias());
        s.setOrientacoes(dto.getOrientacoes());
        s.setCategoriaCodigo(dto.getCategoriaCodigo());
        s.setGrupoCategoria(dto.getGrupoCategoria());
        s.setSecretaria(secretaria);
    }
}

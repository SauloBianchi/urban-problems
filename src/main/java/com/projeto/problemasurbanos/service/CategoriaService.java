package com.projeto.problemasurbanos.service;

import com.projeto.problemasurbanos.dto.CategoriaRequestDTO;
import com.projeto.problemasurbanos.dto.CategoriaResponseDTO;
import com.projeto.problemasurbanos.entity.Categoria;
import com.projeto.problemasurbanos.exception.BusinessException;
import com.projeto.problemasurbanos.exception.ResourceNotFoundException;
import com.projeto.problemasurbanos.repository.CategoriaRepository;
import com.projeto.problemasurbanos.repository.ProblemaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.List;

@Service
public class CategoriaService {

    private final CategoriaRepository categoriaRepository;
    private final ProblemaRepository problemaRepository;

    public CategoriaService(CategoriaRepository categoriaRepository, ProblemaRepository problemaRepository) {
        this.categoriaRepository = categoriaRepository;
        this.problemaRepository = problemaRepository;
    }

    @Transactional(readOnly = true)
    public List<CategoriaResponseDTO> listar() {
        return categoriaRepository.findAllByOrderByNomeAsc().stream().map(this::paraDto).toList();
    }

    @Transactional
    public CategoriaResponseDTO criar(CategoriaRequestDTO dto) {
        String nome = dto.getNome().trim();
        if (categoriaRepository.findByNomeIgnoreCase(nome).isPresent()) {
            throw new BusinessException("Ja existe uma categoria com este nome.");
        }
        Categoria c = new Categoria();
        c.setCodigo(gerarCodigo(nome));
        c.setNome(nome);
        c.setIcone(dto.getIcone());
        c.setGrupo(grupoDe(dto));
        c.setAtiva(dto.getAtiva() == null || dto.getAtiva());
        return paraDto(categoriaRepository.save(c));
    }

    // O codigo nunca muda (as ocorrencias antigas apontam para ele); so nome, icone e situacao
    @Transactional
    public CategoriaResponseDTO atualizar(Long id, CategoriaRequestDTO dto) {
        Categoria c = obter(id);
        String nome = dto.getNome().trim();
        categoriaRepository.findByNomeIgnoreCase(nome).filter(o -> !o.getId().equals(id)).ifPresent(o -> {
            throw new BusinessException("Ja existe uma categoria com este nome.");
        });
        c.setNome(nome);
        c.setIcone(dto.getIcone());
        if (dto.getGrupo() != null) {
            c.setGrupo(grupoDe(dto)); // ausente nao mexe: outras telas editam so nome, icone e situacao
        }
        if (dto.getAtiva() != null) {
            c.setAtiva(dto.getAtiva());
        }
        return paraDto(categoriaRepository.save(c));
    }

    @Transactional
    public void excluir(Long id) {
        Categoria c = obter(id);
        if (problemaRepository.countByCategoria(c.getCodigo()) > 0) {
            throw new BusinessException("Categoria usada por ocorrencias registradas: desative em vez de excluir.");
        }
        categoriaRepository.delete(c);
    }

    // Usada ao registrar/editar ocorrencias: a categoria precisa existir e estar ativa
    @Transactional(readOnly = true)
    public Categoria exigirAtiva(String codigo) {
        Categoria c = categoriaRepository.findByCodigo(codigo)
                .orElseThrow(() -> new BusinessException("Categoria invalida: " + codigo));
        if (!c.isAtiva()) {
            throw new BusinessException("Esta categoria esta desativada.");
        }
        return c;
    }

    @Transactional(readOnly = true)
    public String nome(String codigo) {
        return categoriaRepository.findByCodigo(codigo).map(Categoria::getNome).orElse(codigo);
    }

    // Catalogo padrao: cria a categoria se o nome ainda nao existe. Se ja existe e esta sem grupo, so preenche o grupo.
    // Nunca altera nome, icone, situacao nem codigo de uma categoria existente.
    @Transactional
    public boolean garantirNoCatalogo(String grupo, String nome, String icone) {
        java.util.Optional<Categoria> existente = categoriaRepository.findByNomeIgnoreCase(nome);
        if (existente.isPresent()) {
            Categoria atual = existente.get();
            if (atual.getGrupo() == null) {
                atual.setGrupo(grupo);
                categoriaRepository.save(atual);
            }
            return false;
        }
        Categoria c = new Categoria();
        c.setCodigo(gerarCodigo(nome));
        c.setNome(nome);
        c.setIcone(icone);
        c.setGrupo(grupo);
        categoriaRepository.save(c);
        return true;
    }

    // Categorias originais (codigo fixo): so recebem o grupo se ainda nao tiverem um
    @Transactional
    public void agruparSeVazio(String codigo, String grupo) {
        categoriaRepository.findByCodigo(codigo).filter(c -> c.getGrupo() == null).ifPresent(c -> {
            c.setGrupo(grupo);
            categoriaRepository.save(c);
        });
    }

    private String grupoDe(CategoriaRequestDTO dto) {
        return dto.getGrupo() == null || dto.getGrupo().isBlank() ? null : dto.getGrupo().trim();
    }

    private Categoria obter(Long id) {
        return categoriaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Categoria nao encontrada com id: " + id));
    }

    private CategoriaResponseDTO paraDto(Categoria c) {
        return new CategoriaResponseDTO(c.getId(), c.getCodigo(), c.getNome(), c.getIcone(), c.isAtiva(),
                problemaRepository.countByCategoria(c.getCodigo()), c.getGrupo());
    }

    // "Queda de Árvore" -> QUEDA_DE_ARVORE (com sufixo _2, _3... se ja existir)
    private String gerarCodigo(String nome) {
        String base = Normalizer.normalize(nome, Normalizer.Form.NFD).replaceAll("\\p{M}", "")
                .toUpperCase().replaceAll("[^A-Z0-9]+", "_").replaceAll("^_+|_+$", "");
        if (base.isEmpty()) base = "CATEGORIA";
        if (base.length() > 34) base = base.substring(0, 34);
        String codigo = base;
        int i = 2;
        while (categoriaRepository.existsByCodigo(codigo)) {
            codigo = base + "_" + i++;
        }
        return codigo;
    }
}

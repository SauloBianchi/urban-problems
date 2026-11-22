package com.projeto.problemasurbanos.service;

import com.projeto.problemasurbanos.dto.SecretariaRequestDTO;
import com.projeto.problemasurbanos.dto.SecretariaResponseDTO;
import com.projeto.problemasurbanos.entity.Secretaria;
import com.projeto.problemasurbanos.exception.BusinessException;
import com.projeto.problemasurbanos.exception.ResourceNotFoundException;
import com.projeto.problemasurbanos.repository.CategoriaRepository;
import com.projeto.problemasurbanos.repository.SecretariaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
public class SecretariaService {

    private final SecretariaRepository secretariaRepository;
    private final CategoriaRepository categoriaRepository;
    private final com.projeto.problemasurbanos.repository.EquipamentoRepository equipamentoRepository;
    private final com.projeto.problemasurbanos.repository.ObraRepository obraRepository;
    private final com.projeto.problemasurbanos.repository.AvisoRepository avisoRepository;
    private final com.projeto.problemasurbanos.repository.ServicoPublicoRepository servicoPublicoRepository;
    private final com.projeto.problemasurbanos.repository.AtividadeProgramadaRepository atividadeRepository;
    private final com.projeto.problemasurbanos.repository.OcorrenciaDetalheRepository detalheRepository;

    public SecretariaService(SecretariaRepository secretariaRepository, CategoriaRepository categoriaRepository,
                             com.projeto.problemasurbanos.repository.EquipamentoRepository equipamentoRepository,
                             com.projeto.problemasurbanos.repository.ObraRepository obraRepository, com.projeto.problemasurbanos.repository.AvisoRepository avisoRepository,
                             com.projeto.problemasurbanos.repository.ServicoPublicoRepository servicoPublicoRepository,
                             com.projeto.problemasurbanos.repository.AtividadeProgramadaRepository atividadeRepository,
                             com.projeto.problemasurbanos.repository.OcorrenciaDetalheRepository detalheRepository) {
        this.detalheRepository = detalheRepository;
        this.atividadeRepository = atividadeRepository;
        this.avisoRepository = avisoRepository;
        this.servicoPublicoRepository = servicoPublicoRepository;
        this.equipamentoRepository = equipamentoRepository;
        this.obraRepository = obraRepository;
        this.secretariaRepository = secretariaRepository;
        this.categoriaRepository = categoriaRepository;
    }

    @Transactional(readOnly = true)
    public List<SecretariaResponseDTO> listar(boolean incluirInativas) {
        List<Secretaria> lista = incluirInativas ? secretariaRepository.findAllByOrderByNomeAsc() : secretariaRepository.findByAtivaTrueOrderByNomeAsc();
        return lista.stream().map(SecretariaResponseDTO::new).toList();
    }

    @Transactional(readOnly = true)
    public SecretariaResponseDTO buscar(Long id, boolean admin) {
        Secretaria s = obter(id);
        if (!s.isAtiva() && !admin) {
            throw new ResourceNotFoundException("Secretaria nao encontrada com id: " + id);
        }
        return new SecretariaResponseDTO(s);
    }

    @Transactional
    public SecretariaResponseDTO criar(SecretariaRequestDTO dto) {
        if (secretariaRepository.existsByNomeIgnoreCase(dto.getNome())) {
            throw new BusinessException("Ja existe uma secretaria com este nome.");
        }
        Secretaria s = new Secretaria();
        aplicar(s, dto);
        return new SecretariaResponseDTO(secretariaRepository.save(s));
    }

    @Transactional
    public SecretariaResponseDTO atualizar(Long id, SecretariaRequestDTO dto) {
        Secretaria s = obter(id);
        if (secretariaRepository.existsByNomeIgnoreCaseAndIdNot(dto.getNome(), id)) {
            throw new BusinessException("Ja existe outra secretaria com este nome.");
        }
        aplicar(s, dto);
        return new SecretariaResponseDTO(secretariaRepository.save(s));
    }

    @Transactional
    public SecretariaResponseDTO alterarSituacao(Long id, boolean ativa) {
        Secretaria s = obter(id);
        s.setAtiva(ativa);
        return new SecretariaResponseDTO(secretariaRepository.save(s));
    }

    // Secretaria usada por equipamentos ou obras nao e excluida (so desativada). Novos modulos que apontem para ela entram aqui.
    @Transactional
    public void excluir(Long id) {
        Secretaria s = obter(id);
        if (equipamentoRepository.countBySecretariaId(id) > 0 || obraRepository.countBySecretariaId(id) > 0
                || avisoRepository.countBySecretariaId(id) > 0 || servicoPublicoRepository.countBySecretariaId(id) > 0
                || atividadeRepository.countBySecretariaId(id) > 0 || detalheRepository.countBySecretariaResponsavelId(id) > 0) {
            throw new BusinessException("Esta secretaria esta em uso por equipamentos, obras, avisos, servicos, atividades programadas ou ocorrencias: desative em vez de excluir.");
        }
        secretariaRepository.delete(s);
    }

    Secretaria obter(Long id) {
        return secretariaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Secretaria nao encontrada com id: " + id));
    }

    private void aplicar(Secretaria s, SecretariaRequestDTO dto) {
        Set<String> codigos = new LinkedHashSet<>();
        for (String codigo : dto.getCategorias()) {
            String c = codigo == null ? "" : codigo.trim();
            if (c.isEmpty()) {
                continue;
            }
            if (!categoriaRepository.existsByCodigo(c)) {
                throw new BusinessException("Categoria desconhecida: " + c);
            }
            codigos.add(c);
        }
        s.setNome(dto.getNome());
        s.setSigla(dto.getSigla());
        s.setDescricao(dto.getDescricao());
        s.setResponsavel(dto.getResponsavel());
        s.setEmail(dto.getEmail());
        s.setTelefone(dto.getTelefone());
        s.getCategorias().clear();
        s.getCategorias().addAll(codigos);
    }
}

package com.projeto.problemasurbanos.service;

import com.projeto.problemasurbanos.dto.AvisoRequestDTO;
import com.projeto.problemasurbanos.dto.AvisoResponseDTO;
import com.projeto.problemasurbanos.dto.PaginaDTO;
import com.projeto.problemasurbanos.entity.Aviso;
import com.projeto.problemasurbanos.entity.Bairro;
import com.projeto.problemasurbanos.entity.CategoriaAviso;
import com.projeto.problemasurbanos.entity.Obra;
import com.projeto.problemasurbanos.entity.Pessoa;
import com.projeto.problemasurbanos.entity.Secretaria;
import com.projeto.problemasurbanos.entity.ServicoPublico;
import com.projeto.problemasurbanos.exception.BusinessException;
import com.projeto.problemasurbanos.exception.ResourceNotFoundException;
import com.projeto.problemasurbanos.repository.AvisoRepository;
import com.projeto.problemasurbanos.repository.BairroRepository;
import com.projeto.problemasurbanos.repository.ObraRepository;
import com.projeto.problemasurbanos.repository.PessoaRepository;
import com.projeto.problemasurbanos.repository.SecretariaRepository;
import com.projeto.problemasurbanos.repository.ServicoPublicoRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Avisos e interdicoes. Moradores veem SO avisos publicados e vigentes hoje (inclusive ao abrir um aviso pelo id);
 * a administracao ve e gerencia todos. Aviso sem bairros vale para a cidade toda. A situacao e derivada, nao gravada.
 */
@Service
public class AvisoService {

    private final AvisoRepository avisoRepository;
    private final BairroRepository bairroRepository;
    private final SecretariaRepository secretariaRepository;
    private final ObraRepository obraRepository;
    private final ServicoPublicoRepository servicoRepository;
    private final PessoaRepository pessoaRepository;

    public AvisoService(AvisoRepository avisoRepository, BairroRepository bairroRepository, SecretariaRepository secretariaRepository,
                        ObraRepository obraRepository, ServicoPublicoRepository servicoRepository, PessoaRepository pessoaRepository) {
        this.avisoRepository = avisoRepository;
        this.bairroRepository = bairroRepository;
        this.secretariaRepository = secretariaRepository;
        this.obraRepository = obraRepository;
        this.servicoRepository = servicoRepository;
        this.pessoaRepository = pessoaRepository;
    }

    @Transactional(readOnly = true)
    public PaginaDTO<AvisoResponseDTO> listar(boolean admin, boolean todos, CategoriaAviso categoria, Long bairroId, String busca,
                                              int pagina, int tamanho) {
        LocalDate hoje = LocalDate.now();
        String b = (busca == null || busca.isBlank()) ? null : busca.trim();
        PageRequest pr = PageRequest.of(Math.max(0, pagina), Math.min(Math.max(1, tamanho), 50),
                Sort.by(Sort.Order.desc("inicio"), Sort.Order.desc("id")));
        // "todos" so vale para a administracao
        return new PaginaDTO<>(avisoRepository.filtrar(admin && todos, hoje, categoria, bairroId, b, pr), a -> new AvisoResponseDTO(a, admin, hoje));
    }

    @Transactional(readOnly = true)
    public AvisoResponseDTO buscar(Long id, boolean admin) {
        LocalDate hoje = LocalDate.now();
        Aviso a = obter(id);
        if (!admin && !visivelAoMorador(a, hoje)) {
            throw new ResourceNotFoundException("Aviso nao encontrado com id: " + id);
        }
        return new AvisoResponseDTO(a, admin, hoje);
    }

    @Transactional
    public AvisoResponseDTO criar(AvisoRequestDTO dto, String emailAutor) {
        Aviso a = new Aviso();
        a.setAutor(pessoaRepository.findByEmail(emailAutor).map(Pessoa::getNome).orElse(emailAutor));
        aplicar(a, dto);
        return new AvisoResponseDTO(avisoRepository.save(a), true, LocalDate.now());
    }

    @Transactional
    public AvisoResponseDTO atualizar(Long id, AvisoRequestDTO dto) {
        Aviso a = obter(id);
        aplicar(a, dto);
        return new AvisoResponseDTO(avisoRepository.save(a), true, LocalDate.now());
    }

    @Transactional
    public AvisoResponseDTO publicar(Long id, boolean publicado) {
        Aviso a = obter(id);
        a.setPublicado(publicado);
        return new AvisoResponseDTO(avisoRepository.save(a), true, LocalDate.now());
    }

    @Transactional
    public void excluir(Long id) {
        avisoRepository.delete(obter(id));
    }

    private Aviso obter(Long id) {
        return avisoRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Aviso nao encontrado com id: " + id));
    }

    private boolean visivelAoMorador(Aviso a, LocalDate hoje) {
        return a.isPublicado() && !a.getInicio().isAfter(hoje) && (a.getFim() == null || !a.getFim().isBefore(hoje));
    }

    private void aplicar(Aviso a, AvisoRequestDTO dto) {
        LocalDate inicio = dto.getInicio() != null ? dto.getInicio() : LocalDate.now();
        if (dto.getFim() != null && dto.getFim().isBefore(inicio)) {
            throw new BusinessException("A data final do aviso nao pode ser anterior a data inicial.");
        }
        // bairros: ids repetidos valem uma vez; bairro desativado so e recusado se for NOVO neste aviso
        Set<Bairro> bairros = new LinkedHashSet<>();
        if (dto.getBairroIds() != null) {
            for (Long bid : new LinkedHashSet<>(dto.getBairroIds())) {
                Bairro b = bairroRepository.findById(bid).orElseThrow(() -> new ResourceNotFoundException("Bairro nao encontrado com id: " + bid));
                if (!b.isAtivo() && !a.getBairros().contains(b)) {
                    throw new BusinessException("O bairro " + b.getNome() + " esta desativado.");
                }
                bairros.add(b);
            }
        }
        Secretaria secretaria = null;
        if (dto.getSecretariaId() != null) {
            secretaria = secretariaRepository.findById(dto.getSecretariaId())
                    .orElseThrow(() -> new ResourceNotFoundException("Secretaria nao encontrada com id: " + dto.getSecretariaId()));
            if (!secretaria.isAtiva() && (a.getSecretaria() == null || !a.getSecretaria().getId().equals(secretaria.getId()))) {
                throw new BusinessException("A secretaria escolhida esta desativada.");
            }
        }
        Obra obra = null;
        if (dto.getObraId() != null) {
            obra = obraRepository.findById(dto.getObraId()).orElseThrow(() -> new ResourceNotFoundException("Obra nao encontrada com id: " + dto.getObraId()));
        }
        ServicoPublico servico = null;
        if (dto.getServicoId() != null) {
            servico = servicoRepository.findById(dto.getServicoId())
                    .orElseThrow(() -> new ResourceNotFoundException("Servico nao encontrado com id: " + dto.getServicoId()));
            if (!servico.isAtivo() && (a.getServico() == null || !a.getServico().getId().equals(servico.getId()))) {
                throw new BusinessException("O servico escolhido esta desativado.");
            }
        }
        a.setTitulo(dto.getTitulo());
        a.setDescricao(dto.getDescricao());
        a.setCategoria(dto.getCategoria());
        a.getBairros().clear();
        a.getBairros().addAll(bairros);
        a.setInicio(inicio);
        a.setFim(dto.getFim());
        a.setPublicado(Boolean.TRUE.equals(dto.getPublicado()));
        a.setSecretaria(secretaria);
        a.setObra(obra);
        a.setServico(servico);
    }
}

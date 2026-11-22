package com.projeto.problemasurbanos.service;

import com.projeto.problemasurbanos.dto.ProblemaRequestDTO;
import com.projeto.problemasurbanos.entity.Prioridade;
import com.projeto.problemasurbanos.entity.Problema;
import com.projeto.problemasurbanos.exception.BusinessException;
import com.projeto.problemasurbanos.exception.ResourceNotFoundException;
import com.projeto.problemasurbanos.repository.ProblemaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ProblemaService {

    private final ProblemaRepository problemaRepository;
    private final CategoriaService categoriaService;

    private final BairroService bairroService;

    public ProblemaService(ProblemaRepository problemaRepository, CategoriaService categoriaService, BairroService bairroService) {
        this.problemaRepository = problemaRepository;
        this.categoriaService = categoriaService;
        this.bairroService = bairroService;
    }

    @Transactional
    public Problema cadastrar(ProblemaRequestDTO dto) {
        Problema problema = new Problema();
        if (dto.getCodigo() != null) {
            if (problemaRepository.existsByCodigo(dto.getCodigo())) {
                throw new BusinessException("Ja existe um problema com o codigo " + dto.getCodigo() + ".");
            }
            problema.setCodigo(dto.getCodigo());
        } else {
            problema.setCodigo(gerarCodigoUnico());
        }
        problema.setCategoria(categoriaService.exigirAtiva(dto.getCategoria()).getCodigo());
        problema.setLocalizacao(dto.getLocalizacao());
        problema.setComplemento(dto.getComplemento());
        problema.setLatitude(dto.getLatitude());
        problema.setBairro(dto.getBairro());
        vincularBairro(problema);
        problema.setLongitude(dto.getLongitude());
        problema.setDescricao(dto.getDescricao());
        problema.setPrioridade(dto.getPrioridade());
        return problemaRepository.save(problema);
    }

    public List<Problema> listarTodos() {
        return problemaRepository.findAll();
    }

    public Problema buscarPorId(Long id) {
        return problemaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Problema nao encontrado com id: " + id));
    }

    public List<Problema> buscarPorLocalizacao(String localizacao) {
        return problemaRepository.findByLocalizacaoContainingIgnoreCase(localizacao);
    }

    public List<Problema> listarPorCategoria(String categoria) {
        return problemaRepository.findByCategoria(categoria);
    }

    public List<Problema> listarPorPrioridade(Prioridade prioridade) {
        return problemaRepository.findByPrioridade(prioridade);
    }

    @Transactional
    public Problema atualizar(Long id, ProblemaRequestDTO dto) {
        Problema problema = buscarPorId(id);
        if (dto.getCodigo() != null && !dto.getCodigo().equals(problema.getCodigo())) {
            if (problemaRepository.existsByCodigoAndIdNot(dto.getCodigo(), id)) {
                throw new BusinessException("Ja existe outro problema com o codigo " + dto.getCodigo() + ".");
            }
            problema.setCodigo(dto.getCodigo());
        }
        if (!dto.getCategoria().equals(problema.getCategoria())) { // so exige categoria ativa se ela mudou
            problema.setCategoria(categoriaService.exigirAtiva(dto.getCategoria()).getCodigo());
        }
        problema.setLocalizacao(dto.getLocalizacao());
        problema.setComplemento(dto.getComplemento());
        problema.setLatitude(dto.getLatitude());
        problema.setBairro(dto.getBairro());
        vincularBairro(problema);
        problema.setLongitude(dto.getLongitude());
        problema.setDescricao(dto.getDescricao());
        problema.setPrioridade(dto.getPrioridade());
        return problemaRepository.save(problema);
    }

    // Gera um codigo curto aleatorio ("PRB-" + 6 caracteres) e repete ate achar um que ainda nao exista
    private String gerarCodigoUnico() {
        final String alfabeto = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"; // sem O/0/I/1 para nao confundir
        java.security.SecureRandom sorteio = new java.security.SecureRandom();
        String codigo;
        do {
            StringBuilder sb = new StringBuilder("PRB-");
            for (int i = 0; i < 6; i++) {
                sb.append(alfabeto.charAt(sorteio.nextInt(alfabeto.length())));
            }
            codigo = sb.toString();
        } while (problemaRepository.existsByCodigo(codigo));
        return codigo;
    }

    @Transactional
    public void excluir(Long id) {
        Problema problema = buscarPorId(id);
        if (!problema.getSolicitacoes().isEmpty()) {
            throw new BusinessException("Nao e possivel excluir: problema esta vinculado a solicitacoes existentes.");
        }
        problemaRepository.delete(problema);
    }

    // Se o bairro informado e um bairro cadastrado (ignorando caixa e acentos), liga ao cadastro e usa o nome oficial;
    // senao guarda so o texto informado (nunca inventa nem descarta o que o morador escreveu)
    private void vincularBairro(Problema problema) {
        problema.setBairroOficial(null);
        bairroService.localizar(problema.getBairro()).ifPresent(b -> {
            problema.setBairroOficial(b);
            problema.setBairro(b.getNome());
        });
    }
}

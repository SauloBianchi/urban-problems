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

    public ProblemaService(ProblemaRepository problemaRepository, CategoriaService categoriaService) {
        this.problemaRepository = problemaRepository;
        this.categoriaService = categoriaService;
    }

    @Transactional
    public Problema cadastrar(ProblemaRequestDTO dto) {
        Problema problema = new Problema();
        problema.setCategoria(categoriaService.exigirAtiva(dto.getCategoria()).getCodigo());
        problema.setLocalizacao(dto.getLocalizacao());
        problema.setComplemento(dto.getComplemento());
        problema.setLatitude(dto.getLatitude());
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
        if (!dto.getCategoria().equals(problema.getCategoria())) { // so exige categoria ativa se ela mudou
            problema.setCategoria(categoriaService.exigirAtiva(dto.getCategoria()).getCodigo());
        }
        problema.setLocalizacao(dto.getLocalizacao());
        problema.setComplemento(dto.getComplemento());
        problema.setLatitude(dto.getLatitude());
        problema.setLongitude(dto.getLongitude());
        problema.setDescricao(dto.getDescricao());
        problema.setPrioridade(dto.getPrioridade());
        return problemaRepository.save(problema);
    }

    @Transactional
    public void excluir(Long id) {
        Problema problema = buscarPorId(id);
        if (!problema.getSolicitacoes().isEmpty()) {
            throw new BusinessException("Nao e possivel excluir: problema esta vinculado a solicitacoes existentes.");
        }
        problemaRepository.delete(problema);
    }
}

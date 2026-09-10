package com.projeto.problemasurbanos.service;

import com.projeto.problemasurbanos.dto.PessoaRequestDTO;
import com.projeto.problemasurbanos.entity.Pessoa;
import com.projeto.problemasurbanos.exception.BusinessException;
import com.projeto.problemasurbanos.exception.ResourceNotFoundException;
import com.projeto.problemasurbanos.repository.PessoaRepository;
import com.projeto.problemasurbanos.repository.SolicitacaoRepository;
import com.projeto.problemasurbanos.entity.StatusSolicitacao;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PessoaService {

    private final PessoaRepository pessoaRepository;
    private final SolicitacaoRepository solicitacaoRepository;

    public PessoaService(PessoaRepository pessoaRepository, SolicitacaoRepository solicitacaoRepository) {
        this.pessoaRepository = pessoaRepository;
        this.solicitacaoRepository = solicitacaoRepository;
    }

    @Transactional
    public Pessoa cadastrar(PessoaRequestDTO dto) {
        if (pessoaRepository.existsByEmail(dto.getEmail())) {
            throw new BusinessException("Ja existe uma pessoa cadastrada com este e-mail.");
        }
        if (pessoaRepository.existsByCpf(dto.getCpf())) {
            throw new BusinessException("Ja existe uma pessoa cadastrada com este CPF.");
        }
        Pessoa pessoa = new Pessoa();
        pessoa.setNome(dto.getNome());
        pessoa.setEmail(dto.getEmail());
        pessoa.setCpf(dto.getCpf());
        return pessoaRepository.save(pessoa);
    }

    public List<Pessoa> listarTodas() {
        return pessoaRepository.findAll();
    }

    public Pessoa buscarPorId(Long id) {
        return pessoaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Pessoa nao encontrada com id: " + id));
    }

    @Transactional
    public Pessoa atualizar(Long id, PessoaRequestDTO dto) {
        Pessoa pessoa = buscarPorId(id);
        pessoa.setNome(dto.getNome());
        pessoa.setEmail(dto.getEmail());
        pessoa.setCpf(dto.getCpf());
        return pessoaRepository.save(pessoa);
    }

    @Transactional
    public void excluir(Long id) {
        Pessoa pessoa = buscarPorId(id);
        boolean possuiHistoricoAtivo = solicitacaoRepository.findByPessoaId(id).stream()
                .anyMatch(s -> s.getStatus() == StatusSolicitacao.ABERTA
                        || s.getStatus() == StatusSolicitacao.EM_ANDAMENTO
                        || s.getStatus() == StatusSolicitacao.ATRASADA);
        if (possuiHistoricoAtivo) {
            throw new BusinessException("Nao e possivel excluir: pessoa possui solicitacoes ativas.");
        }
        pessoaRepository.delete(pessoa);
    }
}

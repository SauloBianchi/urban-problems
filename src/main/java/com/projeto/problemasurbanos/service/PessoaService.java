package com.projeto.problemasurbanos.service;

import com.projeto.problemasurbanos.dto.PessoaRequestDTO;
import com.projeto.problemasurbanos.entity.Pessoa;
import com.projeto.problemasurbanos.exception.BusinessException;
import com.projeto.problemasurbanos.exception.ResourceNotFoundException;
import com.projeto.problemasurbanos.repository.PessoaRepository;
import com.projeto.problemasurbanos.repository.SolicitacaoRepository;
import com.projeto.problemasurbanos.entity.StatusSolicitacao;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PessoaService {

    private final PessoaRepository pessoaRepository;
    private final SolicitacaoRepository solicitacaoRepository;
    private final PasswordEncoder passwordEncoder;

    public PessoaService(PessoaRepository pessoaRepository, SolicitacaoRepository solicitacaoRepository,
                         PasswordEncoder passwordEncoder) {
        this.pessoaRepository = pessoaRepository;
        this.solicitacaoRepository = solicitacaoRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // Guarda apenas digitos: "384.912.408-11" e "38491240811" passam a ser o mesmo CPF
    private String somenteDigitos(String valor) {
        return valor.replaceAll("\\D", "");
    }

    @Transactional
    public Pessoa cadastrar(PessoaRequestDTO dto) {
        String cpf = somenteDigitos(dto.getCpf());
        if (pessoaRepository.existsByEmail(dto.getEmail())) {
            throw new BusinessException("Ja existe uma pessoa cadastrada com este e-mail.");
        }
        if (pessoaRepository.existsByCpf(cpf)) {
            throw new BusinessException("Ja existe uma pessoa cadastrada com este CPF.");
        }
        if (dto.getSenha() == null) {
            throw new BusinessException("A senha e obrigatoria (minimo 8 caracteres).");
        }
        Pessoa pessoa = new Pessoa();
        pessoa.setSenhaHash(passwordEncoder.encode(dto.getSenha()));
        pessoa.setNome(dto.getNome());
        pessoa.setEmail(dto.getEmail());
        pessoa.setCpf(cpf);
        pessoa.setTelefone(somenteDigitos(dto.getTelefone()));
        return pessoaRepository.save(pessoa);
    }

    public List<Pessoa> listarTodas() {
        return pessoaRepository.findAll();
    }

    public Pessoa buscarPorId(Long id) {
        return pessoaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Pessoa nao encontrada com id: " + id));
    }

    public Pessoa buscarPorEmail(String email) {
        return pessoaRepository.findByEmail(email.trim())
                .orElseThrow(() -> new ResourceNotFoundException("Nenhuma pessoa cadastrada com este e-mail."));
    }

    // Cadastro de quem entrou pelo Google/GitHub: e-mail ja verificado pelo provedor, sem senha
    @Transactional
    public Pessoa cadastrarViaOAuth(String email, String nome, String cpfInformado, String telefoneInformado) {
        String cpf = somenteDigitos(cpfInformado);
        if (pessoaRepository.existsByEmail(email)) {
            throw new BusinessException("Ja existe uma pessoa cadastrada com este e-mail.");
        }
        if (pessoaRepository.existsByCpf(cpf)) {
            throw new BusinessException("Ja existe uma pessoa cadastrada com este CPF.");
        }
        Pessoa pessoa = new Pessoa();
        pessoa.setNome(nome.trim());
        pessoa.setEmail(email);
        pessoa.setCpf(cpf);
        pessoa.setTelefone(somenteDigitos(telefoneInformado));
        return pessoaRepository.save(pessoa); // senhaHash fica nulo: o acesso e sempre pelo provedor
    }

    @Transactional
    public Pessoa atualizar(Long id, PessoaRequestDTO dto) {
        Pessoa pessoa = buscarPorId(id);
        String cpf = somenteDigitos(dto.getCpf());
        if (pessoaRepository.existsByEmailAndIdNot(dto.getEmail(), id)) {
            throw new BusinessException("Ja existe outra pessoa cadastrada com este e-mail.");
        }
        if (pessoaRepository.existsByCpfAndIdNot(cpf, id)) {
            throw new BusinessException("Ja existe outra pessoa cadastrada com este CPF.");
        }
        if (dto.getSenha() != null) {
            pessoa.setSenhaHash(passwordEncoder.encode(dto.getSenha()));
        }
        pessoa.setNome(dto.getNome());
        pessoa.setEmail(dto.getEmail());
        pessoa.setCpf(cpf);
        pessoa.setTelefone(somenteDigitos(dto.getTelefone()));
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

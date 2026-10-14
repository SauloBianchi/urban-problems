package com.projeto.problemasurbanos.service;

import com.projeto.problemasurbanos.dto.PessoaRequestDTO;
import com.projeto.problemasurbanos.entity.Pessoa;
import com.projeto.problemasurbanos.exception.BusinessException;
import com.projeto.problemasurbanos.exception.ResourceNotFoundException;
import com.projeto.problemasurbanos.repository.ApoioRepository;
import com.projeto.problemasurbanos.repository.NotificacaoRepository;
import com.projeto.problemasurbanos.repository.PessoaRepository;
import com.projeto.problemasurbanos.repository.SolicitacaoRepository;
import com.projeto.problemasurbanos.entity.StatusSolicitacao;
import com.projeto.problemasurbanos.security.Papeis;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PessoaService {

    private final PessoaRepository pessoaRepository;
    private final SolicitacaoRepository solicitacaoRepository;
    private final PasswordEncoder passwordEncoder;
    private final Papeis papeis;
    private final ApoioRepository apoioRepository;
    private final NotificacaoRepository notificacaoRepository;

    public PessoaService(PessoaRepository pessoaRepository, SolicitacaoRepository solicitacaoRepository,
                         PasswordEncoder passwordEncoder, Papeis papeis,
                         ApoioRepository apoioRepository, NotificacaoRepository notificacaoRepository) {
        this.pessoaRepository = pessoaRepository;
        this.solicitacaoRepository = solicitacaoRepository;
        this.passwordEncoder = passwordEncoder;
        this.papeis = papeis;
        this.apoioRepository = apoioRepository;
        this.notificacaoRepository = notificacaoRepository;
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

    // Municipe edita so nome e telefone da propria conta (e-mail e CPF nao mudam por aqui)
    @Transactional
    public Pessoa atualizarPerfil(String email, String nome, String telefone) {
        Pessoa pessoa = buscarPorEmail(email);
        pessoa.setNome(nome.trim());
        pessoa.setTelefone(somenteDigitos(telefone));
        return pessoaRepository.save(pessoa);
    }

    public Pessoa buscarPorEmail(String email) {
        return pessoaRepository.findByEmail(email.trim())
                .orElseThrow(() -> new ResourceNotFoundException("Nenhuma pessoa cadastrada com este e-mail."));
    }

    // Cadastro de quem entrou pelo Google/GitHub: e-mail ja verificado pelo provedor, sem senha
    @Transactional
    public Pessoa cadastrarViaOAuth(String emailInformado, String nome, String cpfInformado, String telefoneInformado) {
        String email = emailInformado.toLowerCase();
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

    // Bloqueia a pessoa de abrir novas solicitacoes por N dias (0 = desbloqueia)
    @Transactional
    public Pessoa bloquear(Long id, int dias) {
        Pessoa pessoa = buscarPorId(id);
        if (papeis.ehAdmin(pessoa.getEmail())) {
            throw new BusinessException("Administradores nao podem ser bloqueados.");
        }
        pessoa.setBloqueadaAte(dias > 0 ? java.time.LocalDate.now().plusDays(dias) : null);
        return pessoaRepository.save(pessoa);
    }

    @Transactional
    public void excluir(Long id) {
        Pessoa pessoa = buscarPorId(id);
        if (papeis.ehAdmin(pessoa.getEmail())) {
            throw new BusinessException("Administradores nao podem ser excluidos.");
        }
        // Quem ja registrou ocorrencias nao e apagado (o historico da cidade e preservado): use o bloqueio
        if (!solicitacaoRepository.findByPessoaId(id).isEmpty()) {
            throw new BusinessException("Nao e possivel excluir: a pessoa possui solicitacoes registradas. Use o bloqueio.");
        }
        // Apoios dados e notificacoes recebidas pertencem so a essa conta: saem junto (senao a chave estrangeira impede)
        apoioRepository.deleteByPessoaId(id);
        notificacaoRepository.deleteByPessoaId(id);
        pessoaRepository.delete(pessoa);
    }
}

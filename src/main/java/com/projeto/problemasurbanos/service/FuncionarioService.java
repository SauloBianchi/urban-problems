package com.projeto.problemasurbanos.service;

import com.projeto.problemasurbanos.dto.FuncionarioAtualizacaoDTO;
import com.projeto.problemasurbanos.dto.FuncionarioRequestDTO;
import com.projeto.problemasurbanos.dto.FuncionarioResponseDTO;
import com.projeto.problemasurbanos.entity.Equipe;
import com.projeto.problemasurbanos.entity.Funcionario;
import com.projeto.problemasurbanos.entity.Pessoa;
import com.projeto.problemasurbanos.exception.BusinessException;
import com.projeto.problemasurbanos.exception.ResourceNotFoundException;
import com.projeto.problemasurbanos.repository.EquipeRepository;
import com.projeto.problemasurbanos.repository.FuncionarioRepository;
import com.projeto.problemasurbanos.repository.PessoaRepository;
import com.projeto.problemasurbanos.security.Papeis;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Funcionarios sao contas comuns (cadastradas pela propria pessoa) vinculadas a uma equipe. O vinculo acrescenta o papel
 * FUNCIONARIO no proximo login; ele NAO da acesso administrativo.
 */
@Service
public class FuncionarioService {

    private final FuncionarioRepository funcionarioRepository;
    private final EquipeRepository equipeRepository;
    private final PessoaRepository pessoaRepository;
    private final Papeis papeis;

    public FuncionarioService(FuncionarioRepository funcionarioRepository, EquipeRepository equipeRepository,
                              PessoaRepository pessoaRepository, Papeis papeis) {
        this.funcionarioRepository = funcionarioRepository;
        this.equipeRepository = equipeRepository;
        this.pessoaRepository = pessoaRepository;
        this.papeis = papeis;
    }

    @Transactional(readOnly = true)
    public List<FuncionarioResponseDTO> listar(Long equipeId) {
        List<Funcionario> lista = equipeId == null
                ? funcionarioRepository.findAllByOrderByPessoaNomeAsc()
                : funcionarioRepository.findByEquipeIdOrderByPessoaNomeAsc(equipeId);
        return lista.stream().map(FuncionarioResponseDTO::new).toList();
    }

    @Transactional
    public FuncionarioResponseDTO vincular(FuncionarioRequestDTO dto) {
        Pessoa pessoa = pessoaRepository.findByEmail(dto.getEmailPessoa())
                .orElseThrow(() -> new ResourceNotFoundException("Nenhuma conta com este e-mail. A pessoa precisa se cadastrar antes."));
        if (papeis.ehAdmin(pessoa.getEmail())) {
            throw new BusinessException("Administradores ja tem acesso completo e nao precisam ser vinculados a uma equipe.");
        }
        if (funcionarioRepository.findByPessoaId(pessoa.getId()).isPresent()) {
            throw new BusinessException("Esta pessoa ja esta vinculada a uma equipe. Edite o vinculo existente.");
        }
        Equipe equipe = equipeAtiva(dto.getEquipeId());
        Funcionario f = new Funcionario();
        f.setPessoa(pessoa);
        f.setEquipe(equipe);
        f.setCargo(dto.getCargo());
        return new FuncionarioResponseDTO(funcionarioRepository.save(f));
    }

    @Transactional
    public FuncionarioResponseDTO atualizar(Long id, FuncionarioAtualizacaoDTO dto) {
        Funcionario f = obter(id);
        if (dto.getEquipeId() != null && !dto.getEquipeId().equals(f.getEquipe().getId())) {
            f.setEquipe(equipeAtiva(dto.getEquipeId()));
        }
        if (dto.getCargo() != null) {
            f.setCargo(dto.getCargo());
        }
        if (dto.getAtivo() != null) {
            f.setAtivo(dto.getAtivo());
        }
        return new FuncionarioResponseDTO(funcionarioRepository.save(f));
    }

    // Remove so o vinculo: a conta da pessoa e o historico das solicitacoes continuam
    @Transactional
    public void remover(Long id) {
        funcionarioRepository.delete(obter(id));
    }

    private Funcionario obter(Long id) {
        return funcionarioRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Funcionario nao encontrado com id: " + id));
    }

    private Equipe equipeAtiva(Long equipeId) {
        Equipe equipe = equipeRepository.findById(equipeId)
                .orElseThrow(() -> new ResourceNotFoundException("Equipe nao encontrada com id: " + equipeId));
        if (!equipe.isAtiva()) {
            throw new BusinessException("A equipe esta desativada.");
        }
        return equipe;
    }
}

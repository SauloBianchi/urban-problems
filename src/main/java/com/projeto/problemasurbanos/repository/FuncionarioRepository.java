package com.projeto.problemasurbanos.repository;

import com.projeto.problemasurbanos.entity.Funcionario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FuncionarioRepository extends JpaRepository<Funcionario, Long> {
    List<Funcionario> findAllByOrderByPessoaNomeAsc();
    List<Funcionario> findByEquipeIdOrderByPessoaNomeAsc(Long equipeId);
    Optional<Funcionario> findByPessoaId(Long pessoaId);
    Optional<Funcionario> findByPessoaEmailIgnoreCaseAndAtivoTrue(String email);
    boolean existsByPessoaEmailIgnoreCaseAndAtivoTrue(String email);
    long countByEquipeIdAndAtivoTrue(Long equipeId);
    void deleteByPessoaId(Long pessoaId);
}

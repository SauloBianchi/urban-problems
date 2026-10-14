package com.projeto.problemasurbanos.repository;

import com.projeto.problemasurbanos.entity.Apoio;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ApoioRepository extends JpaRepository<Apoio, Long> {
    Optional<Apoio> findBySolicitacaoIdAndPessoaId(Long solicitacaoId, Long pessoaId);
    long countBySolicitacaoId(Long solicitacaoId);
    List<Apoio> findByPessoaId(Long pessoaId);
    void deleteByPessoaId(Long pessoaId);
}

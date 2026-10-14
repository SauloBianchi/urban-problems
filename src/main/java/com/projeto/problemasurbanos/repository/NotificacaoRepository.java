package com.projeto.problemasurbanos.repository;

import com.projeto.problemasurbanos.entity.Notificacao;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificacaoRepository extends JpaRepository<Notificacao, Long> {
    List<Notificacao> findTop30ByPessoaIdOrderByDataDescIdDesc(Long pessoaId);
    long countByPessoaIdAndLidaFalse(Long pessoaId);
    List<Notificacao> findByPessoaIdAndLidaFalse(Long pessoaId);
    void deleteByPessoaId(Long pessoaId);
}

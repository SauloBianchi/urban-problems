package com.projeto.problemasurbanos.repository;

import com.projeto.problemasurbanos.entity.HistoricoAlteracao;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HistoricoAlteracaoRepository extends JpaRepository<HistoricoAlteracao, Long> {

    List<HistoricoAlteracao> findByEntidadeAndEntidadeIdOrderByDataDescIdDesc(String entidade, Long entidadeId, Pageable pageable);
}

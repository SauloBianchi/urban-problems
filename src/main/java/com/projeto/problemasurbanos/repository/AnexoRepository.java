package com.projeto.problemasurbanos.repository;

import com.projeto.problemasurbanos.entity.Anexo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AnexoRepository extends JpaRepository<Anexo, Long> {
    List<Anexo> findBySolicitacaoIdOrderByIdAsc(Long solicitacaoId);
    long countBySolicitacaoId(Long solicitacaoId);
}

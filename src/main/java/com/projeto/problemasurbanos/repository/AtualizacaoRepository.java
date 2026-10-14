package com.projeto.problemasurbanos.repository;

import com.projeto.problemasurbanos.entity.Atualizacao;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AtualizacaoRepository extends JpaRepository<Atualizacao, Long> {

    List<Atualizacao> findBySolicitacaoIdOrderByDataAscIdAsc(Long solicitacaoId);
}

package com.projeto.problemasurbanos.repository;

import com.projeto.problemasurbanos.entity.Intervencao;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface IntervencaoRepository extends JpaRepository<Intervencao, Long> {

    @EntityGraph(attributePaths = {"infraestrutura", "obra", "solicitacao", "equipe"})
    List<Intervencao> findByInfraestruturaIdOrderByDataDescIdDesc(Long infraestruturaId);

    @EntityGraph(attributePaths = {"infraestrutura"})
    List<Intervencao> findByObraIdOrderByDataDescIdDesc(Long obraId);

    @EntityGraph(attributePaths = {"infraestrutura"})
    List<Intervencao> findBySolicitacaoIdOrderByDataDescIdDesc(Long solicitacaoId);

    long countByInfraestruturaId(Long infraestruturaId);
    long countByObraId(Long obraId);
}

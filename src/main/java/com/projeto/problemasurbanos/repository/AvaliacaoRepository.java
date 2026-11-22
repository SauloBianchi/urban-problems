package com.projeto.problemasurbanos.repository;

import com.projeto.problemasurbanos.entity.Avaliacao;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface AvaliacaoRepository extends JpaRepository<Avaliacao, Long> {
    Optional<Avaliacao> findBySolicitacaoId(Long solicitacaoId);
    boolean existsBySolicitacaoId(Long solicitacaoId);

    // Media calculada no banco (null quando ainda nao ha avaliacoes)
    @Query("select avg(a.nota) from Avaliacao a")
    Double mediaGeral();

    // [nota, quantidade]
    @Query("select a.nota, count(a) from Avaliacao a group by a.nota")
    List<Object[]> distribuicao();
}

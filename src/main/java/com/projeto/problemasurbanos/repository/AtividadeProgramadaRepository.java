package com.projeto.problemasurbanos.repository;

import com.projeto.problemasurbanos.entity.AtividadeProgramada;
import com.projeto.problemasurbanos.entity.SituacaoAtividade;
import com.projeto.problemasurbanos.entity.TipoAtividade;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;

public interface AtividadeProgramadaRepository extends JpaRepository<AtividadeProgramada, Long> {

    // "todas" (so equipe) inclui as nao publicas e as canceladas. As datas chegam sempre preenchidas (o service usa
    // limites amplos quando o filtro nao e informado). "cancelada" e passada como parametro para nao depender de literal de enum.
    @Query("select a from AtividadeProgramada a where (:todas = true or (a.publica = true and a.situacao <> :cancelada))"
            + " and a.dataPrevista >= :de and a.dataPrevista <= :ate"
            + " and (:bairroId is null or a.bairro.id = :bairroId)"
            + " and (:situacao is null or a.situacao = :situacao)"
            + " and (:tipo is null or a.tipo = :tipo)"
            + " and (:equipeId is null or a.equipe.id = :equipeId)"
            + " and (:busca is null or lower(a.titulo) like lower(concat('%', :busca, '%'))"
            + "      or lower(a.local) like lower(concat('%', :busca, '%')))")
    Page<AtividadeProgramada> filtrar(@Param("todas") boolean todas, @Param("cancelada") SituacaoAtividade cancelada,
                                      @Param("de") LocalDate de, @Param("ate") LocalDate ate, @Param("bairroId") Long bairroId,
                                      @Param("situacao") SituacaoAtividade situacao, @Param("tipo") TipoAtividade tipo,
                                      @Param("equipeId") Long equipeId, @Param("busca") String busca, Pageable pageable);

    Page<AtividadeProgramada> findBySecretariaIdOrderByDataPrevistaDesc(Long secretariaId, Pageable pageable);

    long countByBairroId(Long bairroId);
    long countBySecretariaId(Long secretariaId);
}

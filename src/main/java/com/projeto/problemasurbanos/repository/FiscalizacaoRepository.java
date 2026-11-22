package com.projeto.problemasurbanos.repository;

import com.projeto.problemasurbanos.entity.Fiscalizacao;
import com.projeto.problemasurbanos.entity.ResultadoFiscalizacao;
import com.projeto.problemasurbanos.entity.TipoIrregularidade;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;

public interface FiscalizacaoRepository extends JpaRepository<Fiscalizacao, Long> {

    // Filtros opcionais (parametro nulo = sem filtro). As datas chegam sempre preenchidas (o service usa limites amplos).
    @Query("select f from Fiscalizacao f where f.dataHora >= :de and f.dataHora <= :ate"
            + " and (:bairroId is null or f.bairro.id = :bairroId)"
            + " and (:tipo is null or f.tipo = :tipo)"
            + " and (:resultado is null or f.resultado = :resultado)"
            + " and (:fiscal is null or lower(f.fiscal) like lower(concat('%', :fiscal, '%')))"
            + " and (:busca is null or lower(f.local) like lower(concat('%', :busca, '%'))"
            + "      or lower(f.descricao) like lower(concat('%', :busca, '%')))")
    Page<Fiscalizacao> filtrar(@Param("de") LocalDateTime de, @Param("ate") LocalDateTime ate, @Param("bairroId") Long bairroId,
                               @Param("tipo") TipoIrregularidade tipo, @Param("resultado") ResultadoFiscalizacao resultado,
                               @Param("fiscal") String fiscal, @Param("busca") String busca, Pageable pageable);

    java.util.List<Fiscalizacao> findBySolicitacaoIdOrderByDataHoraDesc(Long solicitacaoId);

    long countByBairroId(Long bairroId);
}

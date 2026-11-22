package com.projeto.problemasurbanos.repository;

import com.projeto.problemasurbanos.entity.Obra;
import com.projeto.problemasurbanos.entity.StatusObra;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ObraRepository extends JpaRepository<Obra, Long> {

    // Filtros opcionais (parametro nulo = sem filtro). "todas" inclui as nao publicas (so administracao).
    @Query("select o from Obra o where (:todas = true or o.publica = true)"
            + " and (:status is null or o.status = :status)"
            + " and (:bairroId is null or o.bairro.id = :bairroId)"
            + " and (:secretariaId is null or o.secretaria.id = :secretariaId)"
            + " and (:equipeId is null or o.equipe.id = :equipeId)"
            + " and (:busca is null or lower(o.titulo) like lower(concat('%', :busca, '%')))")
    Page<Obra> filtrar(@Param("todas") boolean todas, @Param("status") StatusObra status, @Param("bairroId") Long bairroId,
                       @Param("secretariaId") Long secretariaId, @Param("equipeId") Long equipeId,
                       @Param("busca") String busca, Pageable pageable);

    long countByBairroId(Long bairroId);
    long countBySecretariaId(Long secretariaId);
    long countByEquipeIdAndStatusIn(Long equipeId, java.util.Collection<StatusObra> status);
}

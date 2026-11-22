package com.projeto.problemasurbanos.repository;

import com.projeto.problemasurbanos.entity.Aviso;
import com.projeto.problemasurbanos.entity.CategoriaAviso;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;

public interface AvisoRepository extends JpaRepository<Aviso, Long> {

    // "todos" (so administracao) ignora a regra de visibilidade; sem ele so entram avisos publicados e vigentes hoje.
    // Filtro por bairro: o aviso do bairro OU o da cidade toda (sem bairros).
    @Query("select a from Aviso a where (:todos = true or (a.publicado = true and a.inicio <= :hoje and (a.fim is null or a.fim >= :hoje)))"
            + " and (:categoria is null or a.categoria = :categoria)"
            + " and (:bairroId is null or a.bairros is empty or exists (select b.id from a.bairros b where b.id = :bairroId))"
            + " and (:busca is null or lower(a.titulo) like lower(concat('%', :busca, '%')))")
    Page<Aviso> filtrar(@Param("todos") boolean todos, @Param("hoje") LocalDate hoje, @Param("categoria") CategoriaAviso categoria,
                        @Param("bairroId") Long bairroId, @Param("busca") String busca, Pageable pageable);

    List<Aviso> findByObraIdOrderByIdDesc(Long obraId);
    Page<Aviso> findBySecretariaIdOrderByIdDesc(Long secretariaId, Pageable pageable);

    long countByBairrosId(Long bairroId);
    long countByObraId(Long obraId);
    long countBySecretariaId(Long secretariaId);
    long countByServicoId(Long servicoId);
}

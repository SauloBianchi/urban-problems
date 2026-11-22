package com.projeto.problemasurbanos.repository;

import com.projeto.problemasurbanos.entity.CategoriaEquipamento;
import com.projeto.problemasurbanos.entity.Conservacao;
import com.projeto.problemasurbanos.entity.Equipamento;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EquipamentoRepository extends JpaRepository<Equipamento, Long> {

    // Filtros opcionais (parametro nulo = sem filtro). "todos" inclui os desativados (so administracao).
    @Query("select e from Equipamento e where (:todos = true or e.ativo = true)"
            + " and (:categoria is null or e.categoria = :categoria)"
            + " and (:bairroId is null or e.bairro.id = :bairroId)"
            + " and (:conservacao is null or e.conservacao = :conservacao)"
            + " and (:busca is null or lower(e.nome) like lower(concat('%', :busca, '%'))"
            + "      or lower(e.endereco) like lower(concat('%', :busca, '%')))")
    Page<Equipamento> filtrar(@Param("todos") boolean todos, @Param("categoria") CategoriaEquipamento categoria,
                              @Param("bairroId") Long bairroId, @Param("conservacao") Conservacao conservacao,
                              @Param("busca") String busca, Pageable pageable);

    Page<Equipamento> findBySecretariaIdOrderByNomeAsc(Long secretariaId, Pageable pageable);

    long countByBairroId(Long bairroId);
    long countBySecretariaId(Long secretariaId);
}

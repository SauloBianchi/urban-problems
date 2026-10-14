package com.projeto.problemasurbanos.repository;

import com.projeto.problemasurbanos.entity.Categoria;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CategoriaRepository extends JpaRepository<Categoria, Long> {
    Optional<Categoria> findByCodigo(String codigo);
    Optional<Categoria> findByNomeIgnoreCase(String nome);
    boolean existsByCodigo(String codigo);
    List<Categoria> findAllByOrderByNomeAsc();
}

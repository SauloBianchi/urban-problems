package com.projeto.problemasurbanos.repository;

import com.projeto.problemasurbanos.entity.Bairro;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BairroRepository extends JpaRepository<Bairro, Long> {
    Optional<Bairro> findByNomeIgnoreCase(String nome);
    List<Bairro> findAllByOrderByNomeAsc();
    List<Bairro> findByAtivoTrueOrderByNomeAsc();
}

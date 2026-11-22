package com.projeto.problemasurbanos.repository;

import com.projeto.problemasurbanos.entity.Secretaria;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SecretariaRepository extends JpaRepository<Secretaria, Long> {
    boolean existsByNomeIgnoreCase(String nome);
    boolean existsByNomeIgnoreCaseAndIdNot(String nome, Long id);
    List<Secretaria> findAllByOrderByNomeAsc();
    List<Secretaria> findByAtivaTrueOrderByNomeAsc();
}

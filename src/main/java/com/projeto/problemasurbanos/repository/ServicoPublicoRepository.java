package com.projeto.problemasurbanos.repository;

import com.projeto.problemasurbanos.entity.ServicoPublico;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ServicoPublicoRepository extends JpaRepository<ServicoPublico, Long> {

    List<ServicoPublico> findAllByOrderByNomeAsc();
    List<ServicoPublico> findByAtivoTrueOrderByNomeAsc();
    boolean existsByNomeIgnoreCase(String nome);
    boolean existsByNomeIgnoreCaseAndIdNot(String nome, Long id);
    org.springframework.data.domain.Page<ServicoPublico> findBySecretariaIdOrderByNomeAsc(Long secretariaId, org.springframework.data.domain.Pageable pageable);

    long countBySecretariaId(Long secretariaId);
}

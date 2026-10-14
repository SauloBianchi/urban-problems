package com.projeto.problemasurbanos.repository;

import com.projeto.problemasurbanos.entity.Pessoa;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PessoaRepository extends JpaRepository<Pessoa, Long> {

    Optional<Pessoa> findByEmail(String email);

    Optional<Pessoa> findByCpf(String cpf);

    java.util.Optional<Pessoa> findFirstByOrderByIdAsc();

    boolean existsByEmail(String email);

    boolean existsByCpf(String cpf);

    // Usados no PUT: permitem manter o proprio e-mail/CPF sem acusar duplicidade
    boolean existsByEmailAndIdNot(String email, Long id);

    boolean existsByCpfAndIdNot(String cpf, Long id);
}

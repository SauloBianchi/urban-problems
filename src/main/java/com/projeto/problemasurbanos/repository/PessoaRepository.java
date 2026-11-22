package com.projeto.problemasurbanos.repository;

import com.projeto.problemasurbanos.entity.Pessoa;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PessoaRepository extends JpaRepository<Pessoa, Long> {

    // Trava a linha da pessoa ate o fim da transacao: serializa os cadastros dela e torna a contagem da RN2 confiavel
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select p from Pessoa p where p.id = :id")
    java.util.Optional<Pessoa> buscarComTrava(@org.springframework.data.repository.query.Param("id") Long id);


    Optional<Pessoa> findByEmail(String email);

    long countByBairroId(Long bairroId);

    Optional<Pessoa> findByCpf(String cpf);

    java.util.Optional<Pessoa> findFirstByOrderByIdAsc();

    boolean existsByEmail(String email);

    boolean existsByCpf(String cpf);

    // Usados no PUT: permitem manter o proprio e-mail/CPF sem acusar duplicidade
    boolean existsByEmailAndIdNot(String email, Long id);

    boolean existsByCpfAndIdNot(String cpf, Long id);
}

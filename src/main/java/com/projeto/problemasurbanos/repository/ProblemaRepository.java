package com.projeto.problemasurbanos.repository;

import com.projeto.problemasurbanos.entity.CategoriaProblema;
import com.projeto.problemasurbanos.entity.Prioridade;
import com.projeto.problemasurbanos.entity.Problema;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProblemaRepository extends JpaRepository<Problema, Long> {

    // Query method obrigatorio: busca por atributo de texto
    List<Problema> findByLocalizacaoContainingIgnoreCase(String localizacao);

    List<Problema> findByCategoria(CategoriaProblema categoria);

    List<Problema> findByPrioridade(Prioridade prioridade);
}

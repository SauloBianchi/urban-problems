package com.projeto.problemasurbanos.repository;

import com.projeto.problemasurbanos.entity.Prioridade;
import com.projeto.problemasurbanos.entity.Problema;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProblemaRepository extends JpaRepository<Problema, Long> {

    // Query method obrigatorio: busca por atributo de texto
    List<Problema> findByLocalizacaoContainingIgnoreCase(String localizacao);

    List<Problema> findByCategoria(String categoria);

    long countByCategoria(String categoria);

    long countByBairroOficialId(Long bairroId);
    // Campo unico: usado para validar duplicidade no cadastro
    boolean existsByCodigo(String codigo);
    boolean existsByCodigoAndIdNot(String codigo, Long id);

    List<Problema> findByPrioridade(Prioridade prioridade);
}

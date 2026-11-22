package com.projeto.problemasurbanos.repository;

import com.projeto.problemasurbanos.entity.Conservacao;
import com.projeto.problemasurbanos.entity.Infraestrutura;
import com.projeto.problemasurbanos.entity.TipoInfraestrutura;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface InfraestruturaRepository extends JpaRepository<Infraestrutura, Long> {

    // Filtros opcionais (parametro nulo = sem filtro). "todas" inclui as desativadas.
    @Query("select i from Infraestrutura i where (:todas = true or i.ativo = true)"
            + " and (:tipo is null or i.tipo = :tipo)"
            + " and (:bairroId is null or i.bairro.id = :bairroId)"
            + " and (:conservacao is null or i.conservacao = :conservacao)"
            + " and (:busca is null or lower(i.codigo) like lower(concat('%', :busca, '%'))"
            + "      or lower(i.endereco) like lower(concat('%', :busca, '%'))"
            + "      or lower(i.descricao) like lower(concat('%', :busca, '%')))")
    Page<Infraestrutura> filtrar(@Param("todas") boolean todas, @Param("tipo") TipoInfraestrutura tipo,
                                 @Param("bairroId") Long bairroId, @Param("conservacao") Conservacao conservacao,
                                 @Param("busca") String busca, Pageable pageable);

    boolean existsByCodigoIgnoreCase(String codigo);

    // Codigos que comecam com "PREFIXO-": usado para gerar o proximo numero
    @Query("select i.codigo from Infraestrutura i where i.codigo like concat(:prefixo, '%')")
    List<String> codigosComPrefixo(@Param("prefixo") String prefixo);

    long countByBairroId(Long bairroId);
}

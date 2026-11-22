package com.projeto.problemasurbanos.repository;

import com.projeto.problemasurbanos.entity.UsoMaterial;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface UsoMaterialRepository extends JpaRepository<UsoMaterial, Long> {

    // Juncoes e filtros compartilhados pela listagem e pelos totais (mesmo conjunto de linhas nos dois).
    // O bairro vale pela obra OU pela infraestrutura da intervencao. As datas chegam sempre preenchidas
    // (o service usa limites amplos quando o filtro nao e informado).
    String FILTRO = "from UsoMaterial u left join u.obra o left join o.bairro ob left join u.equipe eq"
            + " left join u.intervencao iv left join iv.infraestrutura inf left join inf.bairro ib"
            + " where (:obraId is null or o.id = :obraId)"
            + " and (:bairroId is null or ob.id = :bairroId or ib.id = :bairroId)"
            + " and (:equipeId is null or eq.id = :equipeId)"
            + " and u.dataUtilizacao >= :de and u.dataUtilizacao <= :ate"
            + " and (:busca is null or lower(u.material) like lower(concat('%', :busca, '%')))";

    @Query(value = "select u " + FILTRO, countQuery = "select count(u) " + FILTRO)
    Page<UsoMaterial> filtrar(@Param("obraId") Long obraId, @Param("bairroId") Long bairroId, @Param("equipeId") Long equipeId,
                              @Param("de") LocalDate de, @Param("ate") LocalDate ate, @Param("busca") String busca,
                              Pageable pageable);

    // Quantidade e custo unitario de todas as linhas do filtro: o service soma os totais ja arredondados por linha
    @Query("select u.quantidade, u.custoUnitario " + FILTRO)
    List<Object[]> valoresDoFiltro(@Param("obraId") Long obraId, @Param("bairroId") Long bairroId, @Param("equipeId") Long equipeId,
                                   @Param("de") LocalDate de, @Param("ate") LocalDate ate, @Param("busca") String busca);

    // Materiais usados nas intervencoes ligadas a uma ocorrencia
    @Query("select u from UsoMaterial u where u.intervencao.solicitacao.id = :solicitacaoId order by u.dataUtilizacao desc, u.id desc")
    List<UsoMaterial> porSolicitacao(@Param("solicitacaoId") Long solicitacaoId);

    long countByObraId(Long obraId);
    long countByIntervencaoId(Long intervencaoId);
}

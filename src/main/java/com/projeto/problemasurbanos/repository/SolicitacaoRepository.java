package com.projeto.problemasurbanos.repository;

import com.projeto.problemasurbanos.entity.Solicitacao;
import com.projeto.problemasurbanos.entity.StatusSolicitacao;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public interface SolicitacaoRepository extends JpaRepository<Solicitacao, Long> {

    // RN4: troca o status so se ele ainda for o esperado. Devolve 1 para quem "ganhou" e 0 para quem chegou depois
    // (agendador e consultas podem rodar ao mesmo tempo), assim cada atraso gera um unico historico e aviso.
    @org.springframework.data.jpa.repository.Modifying(flushAutomatically = true)
    @org.springframework.data.jpa.repository.Query("update Solicitacao s set s.status = :novo where s.id = :id and s.status = :anterior")
    int mudarStatusSe(@org.springframework.data.repository.query.Param("id") Long id,
                      @org.springframework.data.repository.query.Param("anterior") StatusSolicitacao anterior,
                      @org.springframework.data.repository.query.Param("novo") StatusSolicitacao novo);

    // As listas montam DTOs com problema e pessoa: busca tudo junto (um SELECT) em vez de uma consulta por linha (N+1)
    @Override
    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"problema", "pessoa", "equipe"})
    List<Solicitacao> findAll();

    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"problema", "pessoa"})
    List<Solicitacao> findByPessoaId(Long pessoaId);

    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"problema", "pessoa", "equipe"})
    List<Solicitacao> findByEquipeId(Long equipeId);

    // Ficha da infraestrutura: ocorrencias ligadas a ela (mais recentes primeiro)
    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"problema", "infraestrutura"})
    List<Solicitacao> findByInfraestruturaIdOrderByDataAberturaDescIdDesc(Long infraestruturaId);

    long countByInfraestruturaId(Long infraestruturaId);

    // ---- Pagina inicial publica (agregados e dados anonimos) ----
    @Query("select s from Solicitacao s join fetch s.problema p left join fetch p.bairroOficial where s.status <> :encerrada order by s.dataAbertura desc, s.id desc")
    List<Solicitacao> abertasMaisRecentes(@Param("encerrada") StatusSolicitacao encerrada, Pageable pageable);

    long countByStatusNot(StatusSolicitacao status);

    long countByStatusAndConcluidoEmGreaterThanEqual(StatusSolicitacao status, java.time.LocalDateTime desde);

    // [abertura, conclusao] das encerradas desde "desde", para o tempo medio de resolucao
    @Query("select s.dataAbertura, s.concluidoEm from Solicitacao s where s.status = :encerrada and s.concluidoEm is not null and s.concluidoEm >= :desde")
    List<Object[]> temposDeResolucao(@Param("encerrada") StatusSolicitacao encerrada, @Param("desde") java.time.LocalDateTime desde);

    // ---- Deteccao de duplicados: ocorrencias ABERTAS da mesma categoria, perto ou no mesmo endereco ----
    @Query("select s from Solicitacao s join fetch s.problema p where p.categoria = :categoria and s.status <> :encerrada"
            + " and p.latitude between :latMin and :latMax and p.longitude between :lonMin and :lonMax order by s.dataAbertura desc, s.id desc")
    List<Solicitacao> abertasNaCaixa(@Param("categoria") String categoria, @Param("encerrada") StatusSolicitacao encerrada,
                                     @Param("latMin") double latMin, @Param("latMax") double latMax,
                                     @Param("lonMin") double lonMin, @Param("lonMax") double lonMax, Pageable pageable);

    @Query("select s from Solicitacao s join fetch s.problema p where p.categoria = :categoria and s.status <> :encerrada order by s.dataAbertura desc, s.id desc")
    List<Solicitacao> abertasDaCategoria(@Param("categoria") String categoria, @Param("encerrada") StatusSolicitacao encerrada, Pageable pageable);

    // ---- Navegacao entre registros relacionados (so equipe) ----
    @Query("select s from Solicitacao s join fetch s.problema p where p.bairroOficial.id = :bairroId order by s.dataAbertura desc")
    List<Solicitacao> recentesDoBairro(@Param("bairroId") Long bairroId, Pageable pageable);

    // ---- "Meu bairro" (sempre sem dados da pessoa; o bairro e o bairro oficial do problema) ----
    @Query("select s from Solicitacao s join fetch s.problema p where p.bairroOficial.id = :bairroId and s.status <> :encerrada order by s.dataAbertura desc")
    List<Solicitacao> abertasDoBairro(@Param("bairroId") Long bairroId, @Param("encerrada") StatusSolicitacao encerrada, Pageable pageable);

    @Query("select count(s) from Solicitacao s where s.problema.bairroOficial.id = :bairroId and s.status <> :encerrada")
    long contarAbertasDoBairro(@Param("bairroId") Long bairroId, @Param("encerrada") StatusSolicitacao encerrada);

    @Query("select s from Solicitacao s join fetch s.problema p where p.bairroOficial.id = :bairroId and s.status = :encerrada and s.concluidoEm >= :desde order by s.concluidoEm desc")
    List<Solicitacao> resolvidasDoBairro(@Param("bairroId") Long bairroId, @Param("encerrada") StatusSolicitacao encerrada,
                                         @Param("desde") java.time.LocalDateTime desde, Pageable pageable);

    @Query("select count(s) from Solicitacao s where s.problema.bairroOficial.id = :bairroId and s.status = :encerrada and s.concluidoEm >= :desde")
    long contarResolvidasDoBairro(@Param("bairroId") Long bairroId, @Param("encerrada") StatusSolicitacao encerrada,
                                  @Param("desde") java.time.LocalDateTime desde);

    // Categorias com 2 ou mais ocorrencias abertas desde "desde" no bairro: [categoria, quantidade], mais frequentes primeiro
    @Query("select p.categoria, count(s) from Solicitacao s join s.problema p where p.bairroOficial.id = :bairroId and s.dataAbertura >= :desde"
            + " group by p.categoria having count(s) >= 2 order by count(s) desc, p.categoria asc")
    List<Object[]> categoriasRecorrentes(@Param("bairroId") Long bairroId, @Param("desde") java.time.LocalDateTime desde, Pageable pageable);

    long countByProblemaBairroOficialId(Long bairroId);

    long countByProblemaBairroOficialIdAndStatusIn(Long bairroId, java.util.Collection<StatusSolicitacao> status);

    long countByEquipeIdAndStatusIn(Long equipeId, java.util.Collection<StatusSolicitacao> status);

    List<Solicitacao> findByProblemaId(Long problemaId);

    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"problema", "pessoa"})
    List<Solicitacao> findByStatus(StatusSolicitacao status);

    // Usado na RN2: conta quantas solicitacoes a pessoa abriu para a mesma categoria/localizacao
    // desde um instante de corte (agora - 24h)
    long countByPessoaIdAndProblema_CategoriaAndProblema_LocalizacaoIgnoreCaseAndDataAberturaGreaterThanEqual(
            Long pessoaId, String categoria, String localizacao, LocalDateTime desde);

    // Usado na RN4: encontra solicitacoes com prazo vencido que ainda nao estao encerradas/atrasadas
    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"problema", "pessoa"})
    List<Solicitacao> findByStatusInAndPrazoBefore(List<StatusSolicitacao> statusList, LocalDate hoje);
}

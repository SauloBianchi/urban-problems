package com.projeto.problemasurbanos.repository;

import com.projeto.problemasurbanos.entity.Apoio;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ApoioRepository extends JpaRepository<Apoio, Long> {
    Optional<Apoio> findBySolicitacaoIdAndPessoaId(Long solicitacaoId, Long pessoaId);
    long countBySolicitacaoId(Long solicitacaoId);

    // [id da solicitacao, quantidade de apoios] calculado no banco
    @org.springframework.data.jpa.repository.Query("select a.solicitacao.id, count(a) from Apoio a group by a.solicitacao.id")
    List<Object[]> contarPorSolicitacao();
    // [id da solicitacao, apoios] das ocorrencias que ainda nao foram encerradas, mais apoiadas primeiro
    @org.springframework.data.jpa.repository.Query("select a.solicitacao.id, count(a) from Apoio a where a.solicitacao.status <> :encerrada"
            + " group by a.solicitacao.id order by count(a) desc, a.solicitacao.id desc")
    List<Object[]> maisApoiadasAbertas(@org.springframework.data.repository.query.Param("encerrada") com.projeto.problemasurbanos.entity.StatusSolicitacao encerrada,
                                       org.springframework.data.domain.Pageable pageable);

    List<Apoio> findByPessoaId(Long pessoaId);
    void deleteByPessoaId(Long pessoaId);
}

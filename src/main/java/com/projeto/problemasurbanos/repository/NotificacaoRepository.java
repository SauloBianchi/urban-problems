package com.projeto.problemasurbanos.repository;

import com.projeto.problemasurbanos.entity.Notificacao;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificacaoRepository extends JpaRepository<Notificacao, Long> {
    List<Notificacao> findTop30ByPessoaIdOrderByDataDescIdDesc(Long pessoaId);
    long countByPessoaIdAndLidaFalse(Long pessoaId);
    List<Notificacao> findByPessoaIdAndLidaFalse(Long pessoaId);
    void deleteByPessoaId(Long pessoaId);

    // Ja existe um aviso IGUAL (mesmo texto e mesma ocorrencia) ainda nao lido, recebido desde "desde"? Entao nao se repete.
    @org.springframework.data.jpa.repository.Query("select count(n) > 0 from Notificacao n where n.pessoa.id = :pessoaId and n.texto = :texto and n.lida = false"
            + " and n.data >= :desde and ((:solicitacaoId is null and n.solicitacaoId is null) or n.solicitacaoId = :solicitacaoId)")
    boolean existeIgualNaoLida(@org.springframework.data.repository.query.Param("pessoaId") Long pessoaId, @org.springframework.data.repository.query.Param("texto") String texto,
                               @org.springframework.data.repository.query.Param("solicitacaoId") Long solicitacaoId, @org.springframework.data.repository.query.Param("desde") java.time.LocalDateTime desde);
}

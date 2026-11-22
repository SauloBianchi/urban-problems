package com.projeto.problemasurbanos.repository;

import com.projeto.problemasurbanos.entity.PreferenciaNotificacao;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PreferenciaNotificacaoRepository extends JpaRepository<PreferenciaNotificacao, Long> {
    Optional<PreferenciaNotificacao> findByPessoaId(Long pessoaId);
    void deleteByPessoaId(Long pessoaId);

    // Quem ligou "ocorrencia proxima" e tem ponto de referencia dentro da faixa de latitude (o service confere a distancia exata)
    @org.springframework.data.jpa.repository.Query("select p from PreferenciaNotificacao p join fetch p.pessoa where p.ocorrenciaProxima = true"
            + " and p.latitudeBase is not null and p.longitudeBase is not null and p.latitudeBase between :latMin and :latMax")
    java.util.List<PreferenciaNotificacao> interessadasNaFaixa(@org.springframework.data.repository.query.Param("latMin") double latMin,
                                                              @org.springframework.data.repository.query.Param("latMax") double latMax);
}

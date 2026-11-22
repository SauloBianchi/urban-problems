package com.projeto.problemasurbanos.repository;

import com.projeto.problemasurbanos.entity.Anexo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AnexoRepository extends JpaRepository<Anexo, Long> {
    List<Anexo> findBySolicitacaoIdOrderByIdAsc(Long solicitacaoId);
    long countBySolicitacaoId(Long solicitacaoId);

    // Nomes dos arquivos registrados (sem carregar as solicitacoes): usado na limpeza de arquivos orfaos
    @org.springframework.data.jpa.repository.Query("select a.arquivo from Anexo a")
    List<String> nomesDeArquivos();
}

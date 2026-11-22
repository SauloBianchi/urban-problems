package com.projeto.problemasurbanos.repository;

import com.projeto.problemasurbanos.entity.FiscalizacaoHistorico;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public interface FiscalizacaoHistoricoRepository extends JpaRepository<FiscalizacaoHistorico, Long> {

    List<FiscalizacaoHistorico> findByFiscalizacaoIdOrderByDataDescIdDesc(Long fiscalizacaoId);

    @Transactional
    void deleteByFiscalizacaoId(Long fiscalizacaoId);
}

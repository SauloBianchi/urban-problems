package com.projeto.problemasurbanos.repository;

import com.projeto.problemasurbanos.entity.ObraAtualizacao;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ObraAtualizacaoRepository extends JpaRepository<ObraAtualizacao, Long> {
    List<ObraAtualizacao> findByObraIdOrderByDataDescIdDesc(Long obraId);
    void deleteByObraId(Long obraId);
}

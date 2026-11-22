package com.projeto.problemasurbanos.repository;

import com.projeto.problemasurbanos.entity.OcorrenciaDetalhe;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface OcorrenciaDetalheRepository extends JpaRepository<OcorrenciaDetalhe, Long> {

    Optional<OcorrenciaDetalhe> findBySolicitacaoId(Long solicitacaoId);

    long countBySecretariaResponsavelId(Long secretariaId);
}

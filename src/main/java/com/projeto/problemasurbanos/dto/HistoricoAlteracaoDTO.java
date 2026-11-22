package com.projeto.problemasurbanos.dto;

import com.projeto.problemasurbanos.entity.HistoricoAlteracao;

import java.time.LocalDateTime;

public record HistoricoAlteracaoDTO(Long id, String campo, String valorAnterior, String valorNovo, String autor, LocalDateTime data) {

    public HistoricoAlteracaoDTO(HistoricoAlteracao h) {
        this(h.getId(), h.getCampo(), h.getValorAnterior(), h.getValorNovo(), h.getAutor(), h.getData());
    }
}

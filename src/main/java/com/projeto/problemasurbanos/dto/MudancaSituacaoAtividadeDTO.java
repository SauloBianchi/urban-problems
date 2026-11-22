package com.projeto.problemasurbanos.dto;

import com.projeto.problemasurbanos.entity.SituacaoAtividade;
import jakarta.validation.constraints.NotNull;

public class MudancaSituacaoAtividadeDTO {

    @NotNull(message = "Informe a nova situacao")
    private SituacaoAtividade situacao;

    public SituacaoAtividade getSituacao() { return situacao; }
    public void setSituacao(SituacaoAtividade situacao) { this.situacao = situacao; }
}

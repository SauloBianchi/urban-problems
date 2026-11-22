package com.projeto.problemasurbanos.dto;

import jakarta.validation.constraints.NotNull;

public class SituacaoAtivoDTO {

    @NotNull(message = "Informe se o registro fica ativo")
    private Boolean ativo;

    public Boolean getAtivo() { return ativo; }
    public void setAtivo(Boolean ativo) { this.ativo = ativo; }
}

package com.projeto.problemasurbanos.dto;

import jakarta.validation.constraints.NotNull;

public class BairroSituacaoDTO {

    @NotNull(message = "Informe se o bairro fica ativo")
    private Boolean ativo;

    public Boolean getAtivo() { return ativo; }
    public void setAtivo(Boolean ativo) { this.ativo = ativo; }
}

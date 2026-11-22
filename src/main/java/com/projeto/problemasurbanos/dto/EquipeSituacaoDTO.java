package com.projeto.problemasurbanos.dto;

import jakarta.validation.constraints.NotNull;

public class EquipeSituacaoDTO {

    @NotNull(message = "Informe se a equipe fica ativa")
    private Boolean ativa;

    public Boolean getAtiva() { return ativa; }
    public void setAtiva(Boolean ativa) { this.ativa = ativa; }
}

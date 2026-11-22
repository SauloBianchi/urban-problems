package com.projeto.problemasurbanos.dto;

import jakarta.validation.constraints.Size;

// Campos nulos nao mudam
public class FuncionarioAtualizacaoDTO {

    private Long equipeId;

    @Size(max = 80, message = "O cargo deve ter no maximo 80 caracteres")
    private String cargo;

    private Boolean ativo;

    public Long getEquipeId() { return equipeId; }
    public void setEquipeId(Long equipeId) { this.equipeId = equipeId; }
    public String getCargo() { return cargo; }
    public void setCargo(String cargo) { this.cargo = (cargo == null || cargo.isBlank()) ? null : cargo.trim(); }
    public Boolean getAtivo() { return ativo; }
    public void setAtivo(Boolean ativo) { this.ativo = ativo; }
}

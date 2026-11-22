package com.projeto.problemasurbanos.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// Vincula uma conta JA CADASTRADA (pela pessoa) a uma equipe
public class FuncionarioRequestDTO {

    @NotBlank(message = "Informe o e-mail da conta")
    @Email(message = "E-mail invalido")
    private String emailPessoa;

    @NotNull(message = "Informe a equipe")
    private Long equipeId;

    @Size(max = 80, message = "O cargo deve ter no maximo 80 caracteres")
    private String cargo;

    public String getEmailPessoa() { return emailPessoa; }
    public void setEmailPessoa(String emailPessoa) { this.emailPessoa = emailPessoa == null ? null : emailPessoa.trim().toLowerCase(); }
    public Long getEquipeId() { return equipeId; }
    public void setEquipeId(Long equipeId) { this.equipeId = equipeId; }
    public String getCargo() { return cargo; }
    public void setCargo(String cargo) { this.cargo = (cargo == null || cargo.isBlank()) ? null : cargo.trim(); }
}

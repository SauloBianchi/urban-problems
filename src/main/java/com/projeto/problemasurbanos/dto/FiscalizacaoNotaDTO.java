package com.projeto.problemasurbanos.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// Nota de providencia acrescentada ao historico da vistoria
public class FiscalizacaoNotaDTO {

    @NotBlank(message = "Escreva a providencia")
    @Size(min = 3, max = 1000, message = "A providencia deve ter entre 3 e 1000 caracteres")
    private String texto;

    public String getTexto() { return texto; }
    public void setTexto(String texto) { this.texto = texto == null ? null : texto.trim(); }
}

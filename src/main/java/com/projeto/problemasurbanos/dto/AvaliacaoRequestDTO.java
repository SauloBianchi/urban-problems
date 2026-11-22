package com.projeto.problemasurbanos.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class AvaliacaoRequestDTO {

    @NotNull(message = "Informe a nota de 1 a 5")
    @Min(value = 1, message = "A nota minima e 1")
    @Max(value = 5, message = "A nota maxima e 5")
    private Integer nota;

    @Size(max = 600, message = "O comentario deve ter no maximo 600 caracteres")
    private String comentario;

    public Integer getNota() { return nota; }
    public void setNota(Integer nota) { this.nota = nota; }
    public String getComentario() { return comentario; }
    public void setComentario(String comentario) { this.comentario = (comentario == null || comentario.isBlank()) ? null : comentario.trim(); }
}

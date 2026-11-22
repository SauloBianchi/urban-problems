package com.projeto.problemasurbanos.dto;

import com.projeto.problemasurbanos.entity.StatusObra;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class ObraAtualizacaoRequestDTO {

    @NotBlank(message = "Escreva a atualizacao")
    @Size(min = 3, max = 1000, message = "O texto deve ter entre 3 e 1000 caracteres")
    private String texto;

    // Opcional: muda o status da obra (so transicoes permitidas)
    private StatusObra novoStatus;

    public String getTexto() { return texto; }
    public void setTexto(String texto) { this.texto = texto == null ? null : texto.trim(); }
    public StatusObra getNovoStatus() { return novoStatus; }
    public void setNovoStatus(StatusObra novoStatus) { this.novoStatus = novoStatus; }
}

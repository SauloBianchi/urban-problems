package com.projeto.problemasurbanos.dto;

import com.projeto.problemasurbanos.entity.Prioridade;
import jakarta.validation.constraints.NotBlank;

// Pede a criacao de uma ocorrencia a partir da vistoria (categoria obrigatoria; prioridade padrao: media)
public class FiscalizacaoOcorrenciaDTO {

    @NotBlank(message = "Informe a categoria da ocorrencia")
    private String categoria;

    private Prioridade prioridade;

    public String getCategoria() { return categoria; }
    public void setCategoria(String categoria) { this.categoria = categoria == null ? null : categoria.trim(); }
    public Prioridade getPrioridade() { return prioridade; }
    public void setPrioridade(Prioridade prioridade) { this.prioridade = prioridade; }
}

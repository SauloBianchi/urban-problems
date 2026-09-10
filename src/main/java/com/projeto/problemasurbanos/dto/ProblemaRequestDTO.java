package com.projeto.problemasurbanos.dto;

import com.projeto.problemasurbanos.entity.Prioridade;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class ProblemaRequestDTO {

    @NotBlank(message = "A categoria e obrigatoria")
    private String categoria;

    @NotBlank(message = "A localizacao e obrigatoria")
    private String localizacao;

    @NotBlank(message = "A descricao e obrigatoria")
    private String descricao;

    @NotNull(message = "A prioridade e obrigatoria")
    private Prioridade prioridade;

    public String getCategoria() { return categoria; }
    public void setCategoria(String categoria) { this.categoria = categoria; }

    public String getLocalizacao() { return localizacao; }
    public void setLocalizacao(String localizacao) { this.localizacao = localizacao; }

    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = descricao; }

    public Prioridade getPrioridade() { return prioridade; }
    public void setPrioridade(Prioridade prioridade) { this.prioridade = prioridade; }
}

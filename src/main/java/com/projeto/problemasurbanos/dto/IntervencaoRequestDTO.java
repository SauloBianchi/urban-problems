package com.projeto.problemasurbanos.dto;

import com.projeto.problemasurbanos.entity.TipoIntervencao;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public class IntervencaoRequestDTO {

    @NotNull(message = "Informe a data da intervencao")
    @PastOrPresent(message = "A data da intervencao nao pode estar no futuro")
    private LocalDate data;

    @NotNull(message = "Informe o tipo da intervencao")
    private TipoIntervencao tipo;

    @NotBlank(message = "Descreva a intervencao")
    @Size(min = 3, max = 1000, message = "A descricao deve ter entre 3 e 1000 caracteres")
    private String descricao;

    private Long obraId;
    private Long solicitacaoId;
    private Long equipeId;

    public LocalDate getData() { return data; }
    public void setData(LocalDate data) { this.data = data; }
    public TipoIntervencao getTipo() { return tipo; }
    public void setTipo(TipoIntervencao tipo) { this.tipo = tipo; }
    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = descricao == null ? null : descricao.trim(); }
    public Long getObraId() { return obraId; }
    public void setObraId(Long obraId) { this.obraId = obraId; }
    public Long getSolicitacaoId() { return solicitacaoId; }
    public void setSolicitacaoId(Long solicitacaoId) { this.solicitacaoId = solicitacaoId; }
    public Long getEquipeId() { return equipeId; }
    public void setEquipeId(Long equipeId) { this.equipeId = equipeId; }
}

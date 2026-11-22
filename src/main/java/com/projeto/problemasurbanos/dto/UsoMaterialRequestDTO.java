package com.projeto.problemasurbanos.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public class UsoMaterialRequestDTO {

    @NotBlank(message = "Informe o material")
    @Size(min = 2, max = 120, message = "O material deve ter entre 2 e 120 caracteres")
    private String material;

    @NotNull(message = "Informe a quantidade")
    @DecimalMin(value = "0.0", inclusive = false, message = "A quantidade deve ser maior que zero")
    @Digits(integer = 11, fraction = 3, message = "A quantidade aceita ate 3 casas decimais")
    private BigDecimal quantidade;

    @NotBlank(message = "Informe a unidade")
    @Size(max = 20, message = "A unidade deve ter no maximo 20 caracteres")
    private String unidade;

    @NotNull(message = "Informe o custo unitario")
    @DecimalMin(value = "0.0", message = "O custo unitario nao pode ser negativo")
    @Digits(integer = 11, fraction = 2, message = "O custo unitario aceita ate 2 casas decimais")
    private BigDecimal custoUnitario;

    @NotNull(message = "Informe a data de utilizacao")
    @PastOrPresent(message = "A data de utilizacao nao pode estar no futuro")
    private LocalDate dataUtilizacao;

    // Ao menos um dos dois (a regra e conferida no service)
    private Long obraId;
    private Long intervencaoId;

    private Long equipeId;

    @Size(max = 500, message = "As observacoes devem ter no maximo 500 caracteres")
    private String observacoes;

    private static String limpa(String s) { return (s == null || s.isBlank()) ? null : s.trim(); }

    public String getMaterial() { return material; }
    public void setMaterial(String material) { this.material = material == null ? null : material.trim(); }
    public BigDecimal getQuantidade() { return quantidade; }
    public void setQuantidade(BigDecimal quantidade) { this.quantidade = quantidade; }
    public String getUnidade() { return unidade; }
    public void setUnidade(String unidade) { this.unidade = unidade == null ? null : unidade.trim(); }
    public BigDecimal getCustoUnitario() { return custoUnitario; }
    public void setCustoUnitario(BigDecimal custoUnitario) { this.custoUnitario = custoUnitario; }
    public LocalDate getDataUtilizacao() { return dataUtilizacao; }
    public void setDataUtilizacao(LocalDate dataUtilizacao) { this.dataUtilizacao = dataUtilizacao; }
    public Long getObraId() { return obraId; }
    public void setObraId(Long obraId) { this.obraId = obraId; }
    public Long getIntervencaoId() { return intervencaoId; }
    public void setIntervencaoId(Long intervencaoId) { this.intervencaoId = intervencaoId; }
    public Long getEquipeId() { return equipeId; }
    public void setEquipeId(Long equipeId) { this.equipeId = equipeId; }
    public String getObservacoes() { return observacoes; }
    public void setObservacoes(String observacoes) { this.observacoes = limpa(observacoes); }
}

package com.projeto.problemasurbanos.dto;

import com.projeto.problemasurbanos.entity.ResultadoFiscalizacao;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

// Muda o resultado da vistoria. Providencias e prazo, se vierem, atualizam a ficha antes da validacao
// (para marcar IRREGULAR e preciso haver providencias e prazo de regularizacao).
public class FiscalizacaoResultadoDTO {

    @NotNull(message = "Informe o novo resultado")
    private ResultadoFiscalizacao resultado;

    @Size(max = 500, message = "A observacao deve ter no maximo 500 caracteres")
    private String observacao;

    @Size(max = 1000, message = "As providencias devem ter no maximo 1000 caracteres")
    private String providencias;

    private LocalDate prazoRegularizacao;

    private static String limpa(String s) { return (s == null || s.isBlank()) ? null : s.trim(); }

    public ResultadoFiscalizacao getResultado() { return resultado; }
    public void setResultado(ResultadoFiscalizacao resultado) { this.resultado = resultado; }
    public String getObservacao() { return observacao; }
    public void setObservacao(String observacao) { this.observacao = limpa(observacao); }
    public String getProvidencias() { return providencias; }
    public void setProvidencias(String providencias) { this.providencias = limpa(providencias); }
    public LocalDate getPrazoRegularizacao() { return prazoRegularizacao; }
    public void setPrazoRegularizacao(LocalDate prazoRegularizacao) { this.prazoRegularizacao = prazoRegularizacao; }
}

package com.projeto.problemasurbanos.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public class AtribuicaoRequestDTO {

    @NotNull(message = "Informe a equipe")
    private Long equipeId;

    // Opcional: funcionario responsavel (precisa ser da equipe escolhida)
    private Long funcionarioId;

    // Opcional: previsao de atendimento mostrada ao cidadao
    private LocalDate previsaoAtendimento;

    // Opcional: observacao registrada na linha do tempo
    @Size(max = 300, message = "A observacao deve ter no maximo 300 caracteres")
    private String observacao;

    public Long getEquipeId() { return equipeId; }
    public void setEquipeId(Long equipeId) { this.equipeId = equipeId; }
    public Long getFuncionarioId() { return funcionarioId; }
    public void setFuncionarioId(Long funcionarioId) { this.funcionarioId = funcionarioId; }
    public LocalDate getPrevisaoAtendimento() { return previsaoAtendimento; }
    public void setPrevisaoAtendimento(LocalDate previsaoAtendimento) { this.previsaoAtendimento = previsaoAtendimento; }
    public String getObservacao() { return observacao; }
    public void setObservacao(String observacao) { this.observacao = (observacao == null || observacao.isBlank()) ? null : observacao.trim(); }
}

package com.projeto.problemasurbanos.dto;

import com.projeto.problemasurbanos.entity.StatusSolicitacao;
import jakarta.validation.constraints.NotNull;

public class SolicitacaoStatusUpdateDTO {

    @NotNull(message = "O novo status e obrigatorio")
    private StatusSolicitacao status;

    private String responsavel;

    private String resolucao;

    // Obrigatoria apenas quando o status atual for ENCERRADA e o novo status for ABERTA (RN1)
    private String justificativaReabertura;

    public StatusSolicitacao getStatus() { return status; }
    public void setStatus(StatusSolicitacao status) { this.status = status; }

    public String getResponsavel() { return responsavel; }
    public void setResponsavel(String responsavel) { this.responsavel = responsavel; }

    public String getResolucao() { return resolucao; }
    public void setResolucao(String resolucao) { this.resolucao = resolucao; }

    public String getJustificativaReabertura() { return justificativaReabertura; }
    public void setJustificativaReabertura(String justificativaReabertura) { this.justificativaReabertura = justificativaReabertura; }
}

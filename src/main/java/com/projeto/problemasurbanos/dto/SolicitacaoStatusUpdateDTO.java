package com.projeto.problemasurbanos.dto;

import com.projeto.problemasurbanos.entity.StatusSolicitacao;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class SolicitacaoStatusUpdateDTO {

    @NotNull(message = "O novo status e obrigatorio")
    private StatusSolicitacao status;

    @Size(max = 255, message = "O responsavel deve ter no maximo 255 caracteres")
    private String responsavel;

    @Size(max = 1000, message = "A resolucao deve ter no maximo 1000 caracteres")
    private String resolucao;

    // Obrigatoria apenas quando o status atual for ENCERRADA e o novo status for ABERTA (RN1)
    @Size(max = 500, message = "A justificativa deve ter no maximo 500 caracteres")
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

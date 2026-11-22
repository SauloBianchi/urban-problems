package com.projeto.problemasurbanos.dto;

// Liga a vistoria a uma ocorrencia que ja existe; solicitacaoId nulo desfaz o vinculo
public class FiscalizacaoVinculoDTO {

    private Long solicitacaoId;

    public Long getSolicitacaoId() { return solicitacaoId; }
    public void setSolicitacaoId(Long solicitacaoId) { this.solicitacaoId = solicitacaoId; }
}

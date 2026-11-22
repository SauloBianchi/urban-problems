package com.projeto.problemasurbanos.dto;

// Liga uma ocorrencia a uma infraestrutura. infraestruturaId nulo = desfaz o vinculo.
public class VinculoInfraestruturaDTO {

    private Long infraestruturaId;

    public Long getInfraestruturaId() { return infraestruturaId; }
    public void setInfraestruturaId(Long infraestruturaId) { this.infraestruturaId = infraestruturaId; }
}

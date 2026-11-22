package com.projeto.problemasurbanos.dto;

// bairroId nulo remove o bairro da conta
public class PessoaBairroDTO {

    private Long bairroId;

    public Long getBairroId() { return bairroId; }
    public void setBairroId(Long bairroId) { this.bairroId = bairroId; }
}

package com.projeto.problemasurbanos.dto;

import jakarta.validation.constraints.NotNull;

public class SolicitacaoRequestDTO {

    @NotNull(message = "O id do problema e obrigatorio")
    private Long problemaId;

    @NotNull(message = "O id da pessoa e obrigatorio")
    private Long pessoaId;

    public Long getProblemaId() { return problemaId; }
    public void setProblemaId(Long problemaId) { this.problemaId = problemaId; }

    public Long getPessoaId() { return pessoaId; }
    public void setPessoaId(Long pessoaId) { this.pessoaId = pessoaId; }
}

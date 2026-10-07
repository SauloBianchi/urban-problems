package com.projeto.problemasurbanos.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public class SolicitacaoRequestDTO {

    @NotNull(message = "O id do problema e obrigatorio")
    @Positive(message = "O id do problema deve ser positivo")
    private Long problemaId;

    @NotNull(message = "O id da pessoa e obrigatorio")
    @Positive(message = "O id da pessoa deve ser positivo")
    private Long pessoaId;

    public Long getProblemaId() { return problemaId; }
    public void setProblemaId(Long problemaId) { this.problemaId = problemaId; }

    public Long getPessoaId() { return pessoaId; }
    public void setPessoaId(Long pessoaId) { this.pessoaId = pessoaId; }
}

package com.projeto.problemasurbanos.dto;

import com.projeto.problemasurbanos.entity.Solicitacao;
import com.projeto.problemasurbanos.entity.StatusSolicitacao;
import java.time.LocalDate;

public class SolicitacaoResponseDTO {

    private Long id;
    private Long problemaId;
    private String problemaCategoria;
    private Long pessoaId;
    private String pessoaNome;
    private LocalDate dataAbertura;
    private LocalDate prazo;
    private StatusSolicitacao status;
    private String responsavel;
    private String resolucao;

    public SolicitacaoResponseDTO(Solicitacao solicitacao) {
        this.id = solicitacao.getId();
        this.problemaId = solicitacao.getProblema().getId();
        this.problemaCategoria = solicitacao.getProblema().getCategoria();
        this.pessoaId = solicitacao.getPessoa().getId();
        this.pessoaNome = solicitacao.getPessoa().getNome();
        this.dataAbertura = solicitacao.getDataAbertura();
        this.prazo = solicitacao.getPrazo();
        this.status = solicitacao.getStatus();
        this.responsavel = solicitacao.getResponsavel();
        this.resolucao = solicitacao.getResolucao();
    }

    public Long getId() { return id; }
    public Long getProblemaId() { return problemaId; }
    public String getProblemaCategoria() { return problemaCategoria; }
    public Long getPessoaId() { return pessoaId; }
    public String getPessoaNome() { return pessoaNome; }
    public LocalDate getDataAbertura() { return dataAbertura; }
    public LocalDate getPrazo() { return prazo; }
    public StatusSolicitacao getStatus() { return status; }
    public String getResponsavel() { return responsavel; }
    public String getResolucao() { return resolucao; }
}

package com.projeto.problemasurbanos.dto;

import com.projeto.problemasurbanos.entity.Prioridade;
import com.projeto.problemasurbanos.entity.Solicitacao;
import com.projeto.problemasurbanos.entity.StatusSolicitacao;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class SolicitacaoResponseDTO {

    private Long id;
    private Long problemaId;
    private String problemaCategoria;
    private String problemaLocalizacao;
    private String problemaComplemento;
    private String problemaDescricao;
    private Prioridade problemaPrioridade;
    private Double latitude;
    private Double longitude;
    private Long pessoaId;
    private String pessoaNome;
    private LocalDateTime dataAbertura;
    private LocalDate prazo;
    private StatusSolicitacao status;
    private String responsavel;
    private String resolucao;
    private String justificativaReabertura;

    public SolicitacaoResponseDTO(Solicitacao solicitacao) {
        this.id = solicitacao.getId();
        this.problemaId = solicitacao.getProblema().getId();
        this.problemaCategoria = solicitacao.getProblema().getCategoria();
        this.problemaLocalizacao = solicitacao.getProblema().getLocalizacao();
        this.problemaComplemento = solicitacao.getProblema().getComplemento();
        this.problemaDescricao = solicitacao.getProblema().getDescricao();
        this.problemaPrioridade = solicitacao.getProblema().getPrioridade();
        this.latitude = solicitacao.getProblema().getLatitude();
        this.longitude = solicitacao.getProblema().getLongitude();
        this.pessoaId = solicitacao.getPessoa().getId();
        this.pessoaNome = solicitacao.getPessoa().getNome();
        this.dataAbertura = solicitacao.getDataAbertura();
        this.prazo = solicitacao.getPrazo();
        this.status = solicitacao.getStatus();
        this.responsavel = solicitacao.getResponsavel();
        this.resolucao = solicitacao.getResolucao();
        this.justificativaReabertura = solicitacao.getJustificativaReabertura();
    }

    public Long getId() { return id; }
    public Long getProblemaId() { return problemaId; }
    public String getProblemaCategoria() { return problemaCategoria; }
    public String getProblemaLocalizacao() { return problemaLocalizacao; }
    public String getProblemaComplemento() { return problemaComplemento; }
    public String getProblemaDescricao() { return problemaDescricao; }
    public Prioridade getProblemaPrioridade() { return problemaPrioridade; }
    public Double getLatitude() { return latitude; }
    public Double getLongitude() { return longitude; }
    public Long getPessoaId() { return pessoaId; }
    public String getPessoaNome() { return pessoaNome; }
    public LocalDateTime getDataAbertura() { return dataAbertura; }
    public LocalDate getPrazo() { return prazo; }
    public StatusSolicitacao getStatus() { return status; }
    public String getResponsavel() { return responsavel; }
    public String getResolucao() { return resolucao; }
    public String getJustificativaReabertura() { return justificativaReabertura; }
}

package com.projeto.problemasurbanos.dto;

import com.projeto.problemasurbanos.entity.Prioridade;
import com.projeto.problemasurbanos.entity.Solicitacao;
import com.projeto.problemasurbanos.entity.StatusSolicitacao;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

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
    private Long equipeId;
    private String equipeNome;
    private LocalDate previsaoAtendimento;
    private LocalDateTime iniciadoEm;
    private LocalDateTime concluidoEm;
    private String bairro;
    private Long bairroId;
    private List<String> transicoesPermitidas;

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
        this.equipeId = solicitacao.getEquipe() != null ? solicitacao.getEquipe().getId() : null;
        this.equipeNome = solicitacao.getEquipe() != null ? solicitacao.getEquipe().getNome() : null;
        this.previsaoAtendimento = solicitacao.getPrevisaoAtendimento();
        this.iniciadoEm = solicitacao.getIniciadoEm();
        this.concluidoEm = solicitacao.getConcluidoEm();
        this.bairro = solicitacao.getProblema().getBairro();
        this.bairroId = solicitacao.getProblema().getBairroOficial() != null ? solicitacao.getProblema().getBairroOficial().getId() : null;
        this.transicoesPermitidas = solicitacao.getStatus().getDestinosPermitidos().stream().map(Enum::name).collect(Collectors.toList());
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
    public Long getEquipeId() { return equipeId; }
    public String getEquipeNome() { return equipeNome; }
    public LocalDate getPrevisaoAtendimento() { return previsaoAtendimento; }
    public LocalDateTime getIniciadoEm() { return iniciadoEm; }
    public LocalDateTime getConcluidoEm() { return concluidoEm; }
    public String getBairro() { return bairro; }
    public Long getBairroId() { return bairroId; }

    public List<String> getTransicoesPermitidas() { return transicoesPermitidas; }
}

package com.projeto.problemasurbanos.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "solicitacoes")
public class Solicitacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "problema_id", nullable = false)
    private Problema problema;

    @ManyToOne(optional = false)
    @JoinColumn(name = "pessoa_id", nullable = false)
    private Pessoa pessoa;

    @Column(name = "data_abertura", nullable = false)
    private LocalDateTime dataAbertura;

    // Calculado automaticamente no service, conforme a prioridade do problema (RN3)
    @Column(name = "prazo", nullable = false)
    private LocalDate prazo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusSolicitacao status;

    private String responsavel;

    // Controle de concorrencia otimista: duas edicoes ao mesmo tempo nao se sobrescrevem em silencio.
    // O default 0 preenche as linhas que ja existem quando o Hibernate cria a coluna (ddl-auto=update).
    @Version
    @Column(name = "versao", nullable = false, columnDefinition = "bigint default 0 not null")
    private Long versao;

    // Equipe responsavel e acompanhamento do atendimento (opcionais; solicitacoes antigas ficam sem valor)
    @ManyToOne
    @JoinColumn(name = "equipe_id")
    private Equipe equipe;

    // Infraestrutura (poste, bueiro, trecho de via...) a que a ocorrencia se refere; vinculada so pela administracao
    @ManyToOne
    @JoinColumn(name = "infraestrutura_id")
    private Infraestrutura infraestrutura;

    private java.time.LocalDate previsaoAtendimento;
    private java.time.LocalDateTime iniciadoEm;
    private java.time.LocalDateTime concluidoEm;

    public Equipe getEquipe() { return equipe; }
    public void setEquipe(Equipe equipe) { this.equipe = equipe; }
    public Infraestrutura getInfraestrutura() { return infraestrutura; }
    public void setInfraestrutura(Infraestrutura infraestrutura) { this.infraestrutura = infraestrutura; }
    public java.time.LocalDate getPrevisaoAtendimento() { return previsaoAtendimento; }
    public void setPrevisaoAtendimento(java.time.LocalDate previsaoAtendimento) { this.previsaoAtendimento = previsaoAtendimento; }
    public java.time.LocalDateTime getIniciadoEm() { return iniciadoEm; }
    public void setIniciadoEm(java.time.LocalDateTime iniciadoEm) { this.iniciadoEm = iniciadoEm; }
    public java.time.LocalDateTime getConcluidoEm() { return concluidoEm; }
    public void setConcluidoEm(java.time.LocalDateTime concluidoEm) { this.concluidoEm = concluidoEm; }

    @Column(length = 1000)
    private String resolucao;

    // Preenchida somente quando uma solicitacao encerrada precisa ser reaberta (RN1)
    @Column(length = 500)
    private String justificativaReabertura;

    @PrePersist
    public void prePersist() {
        this.dataAbertura = LocalDateTime.now();
        if (this.status == null) {
            this.status = StatusSolicitacao.ABERTA;
        }
    }

    public Solicitacao() {}

    // Getters e Setters

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Problema getProblema() { return problema; }
    public void setProblema(Problema problema) { this.problema = problema; }

    public Pessoa getPessoa() { return pessoa; }
    public void setPessoa(Pessoa pessoa) { this.pessoa = pessoa; }

    public LocalDateTime getDataAbertura() { return dataAbertura; }
    public void setDataAbertura(LocalDateTime dataAbertura) { this.dataAbertura = dataAbertura; }

    public LocalDate getPrazo() { return prazo; }
    public void setPrazo(LocalDate prazo) { this.prazo = prazo; }

    public StatusSolicitacao getStatus() { return status; }
    public void setStatus(StatusSolicitacao status) { this.status = status; }

    public String getResponsavel() { return responsavel; }
    public void setResponsavel(String responsavel) { this.responsavel = responsavel; }

    public String getResolucao() { return resolucao; }
    public void setResolucao(String resolucao) { this.resolucao = resolucao; }

    public String getJustificativaReabertura() { return justificativaReabertura; }
    public void setJustificativaReabertura(String justificativaReabertura) { this.justificativaReabertura = justificativaReabertura; }
}

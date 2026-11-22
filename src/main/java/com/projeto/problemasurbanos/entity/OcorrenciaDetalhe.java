package com.projeto.problemasurbanos.entity;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

// Informacoes COMPLEMENTARES de uma ocorrencia (1:1 com a solicitacao). Todos os campos sao opcionais; quais se aplicam
// depende do grupo da categoria (ver CampoOcorrencia). A secretaria responsavel e a justificativa de recusa so a equipe preenche.
@Entity
@Table(name = "ocorrencia_detalhes")
public class OcorrenciaDetalhe {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false)
    @JoinColumn(name = "solicitacao_id", nullable = false, unique = true)
    private Solicitacao solicitacao;

    @Column(length = 300)
    private String enderecoCompleto;

    private LocalDate dataInicioProblema;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private FrequenciaProblema frequencia;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private NivelRisco nivelRisco;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private ImpactoCirculacao impactoCirculacao;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private ImpactoMoradores impactoMoradores;

    private Integer pessoasAfetadas;

    private Integer imoveisAtingidos;

    private Boolean necessidadeInterdicao;

    @ManyToOne
    @JoinColumn(name = "secretaria_responsavel_id")
    private Secretaria secretariaResponsavel;

    @Column(length = 1000)
    private String justificativaRecusa;

    private LocalDateTime atualizadoEm;

    @Column(length = 100)
    private String atualizadoPor;

    public Long getId() { return id; }
    public Solicitacao getSolicitacao() { return solicitacao; }
    public void setSolicitacao(Solicitacao solicitacao) { this.solicitacao = solicitacao; }
    public String getEnderecoCompleto() { return enderecoCompleto; }
    public void setEnderecoCompleto(String v) { this.enderecoCompleto = v; }
    public LocalDate getDataInicioProblema() { return dataInicioProblema; }
    public void setDataInicioProblema(LocalDate v) { this.dataInicioProblema = v; }
    public FrequenciaProblema getFrequencia() { return frequencia; }
    public void setFrequencia(FrequenciaProblema v) { this.frequencia = v; }
    public NivelRisco getNivelRisco() { return nivelRisco; }
    public void setNivelRisco(NivelRisco v) { this.nivelRisco = v; }
    public ImpactoCirculacao getImpactoCirculacao() { return impactoCirculacao; }
    public void setImpactoCirculacao(ImpactoCirculacao v) { this.impactoCirculacao = v; }
    public ImpactoMoradores getImpactoMoradores() { return impactoMoradores; }
    public void setImpactoMoradores(ImpactoMoradores v) { this.impactoMoradores = v; }
    public Integer getPessoasAfetadas() { return pessoasAfetadas; }
    public void setPessoasAfetadas(Integer v) { this.pessoasAfetadas = v; }
    public Integer getImoveisAtingidos() { return imoveisAtingidos; }
    public void setImoveisAtingidos(Integer v) { this.imoveisAtingidos = v; }
    public Boolean getNecessidadeInterdicao() { return necessidadeInterdicao; }
    public void setNecessidadeInterdicao(Boolean v) { this.necessidadeInterdicao = v; }
    public Secretaria getSecretariaResponsavel() { return secretariaResponsavel; }
    public void setSecretariaResponsavel(Secretaria v) { this.secretariaResponsavel = v; }
    public String getJustificativaRecusa() { return justificativaRecusa; }
    public void setJustificativaRecusa(String v) { this.justificativaRecusa = v; }
    public LocalDateTime getAtualizadoEm() { return atualizadoEm; }
    public void setAtualizadoEm(LocalDateTime v) { this.atualizadoEm = v; }
    public String getAtualizadoPor() { return atualizadoPor; }
    public void setAtualizadoPor(String v) { this.atualizadoPor = v; }
}

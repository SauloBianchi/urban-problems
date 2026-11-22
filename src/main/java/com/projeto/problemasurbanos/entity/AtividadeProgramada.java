package com.projeto.problemasurbanos.entity;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

// Atividade da programacao de servicos (poda, limpeza, manutencao, inspecao...). Moradores veem as "publicas" que nao
// foram canceladas, sem responsavel, equipe nem observacoes internas.
@Entity
@Table(name = "atividades_programadas")
public class AtividadeProgramada {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String titulo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TipoAtividade tipo;

    @Column(length = 1000)
    private String descricao;

    // Nome de quem responde pela atividade (texto livre; interno)
    @Column(length = 100)
    private String responsavel;

    @ManyToOne
    @JoinColumn(name = "equipe_id")
    private Equipe equipe;

    @ManyToOne
    @JoinColumn(name = "secretaria_id")
    private Secretaria secretaria;

    @ManyToOne
    @JoinColumn(name = "bairro_id")
    private Bairro bairro;

    @Column(name = "local_texto", length = 200)
    private String local;

    @Column(nullable = false)
    private LocalDate dataPrevista;

    // Sem prazo: vale a data prevista como limite para o indicador de atraso
    private LocalDate prazo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Prioridade prioridade = Prioridade.MEDIA;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SituacaoAtividade situacao = SituacaoAtividade.PROGRAMADA;

    @Column(length = 500)
    private String observacoes;

    private boolean publica = true;

    private LocalDateTime concluidaEm;

    @Column(length = 100)
    private String autor;

    @Column(nullable = false)
    private LocalDateTime criadaEm = LocalDateTime.now();

    /** Indicador calculado: o limite (prazo, ou a data prevista se nao houver prazo) ja passou e a atividade nao terminou. */
    public boolean isAtrasada(LocalDate hoje) {
        return !situacao.isFinal() && (prazo != null ? prazo : dataPrevista).isBefore(hoje);
    }

    public Long getId() { return id; }
    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }
    public TipoAtividade getTipo() { return tipo; }
    public void setTipo(TipoAtividade tipo) { this.tipo = tipo; }
    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = descricao; }
    public String getResponsavel() { return responsavel; }
    public void setResponsavel(String responsavel) { this.responsavel = responsavel; }
    public Equipe getEquipe() { return equipe; }
    public void setEquipe(Equipe equipe) { this.equipe = equipe; }
    public Secretaria getSecretaria() { return secretaria; }
    public void setSecretaria(Secretaria secretaria) { this.secretaria = secretaria; }
    public Bairro getBairro() { return bairro; }
    public void setBairro(Bairro bairro) { this.bairro = bairro; }
    public String getLocal() { return local; }
    public void setLocal(String local) { this.local = local; }
    public LocalDate getDataPrevista() { return dataPrevista; }
    public void setDataPrevista(LocalDate dataPrevista) { this.dataPrevista = dataPrevista; }
    public LocalDate getPrazo() { return prazo; }
    public void setPrazo(LocalDate prazo) { this.prazo = prazo; }
    public Prioridade getPrioridade() { return prioridade; }
    public void setPrioridade(Prioridade prioridade) { this.prioridade = prioridade; }
    public SituacaoAtividade getSituacao() { return situacao; }
    public void setSituacao(SituacaoAtividade situacao) { this.situacao = situacao; }
    public String getObservacoes() { return observacoes; }
    public void setObservacoes(String observacoes) { this.observacoes = observacoes; }
    public boolean isPublica() { return publica; }
    public void setPublica(boolean publica) { this.publica = publica; }
    public LocalDateTime getConcluidaEm() { return concluidaEm; }
    public void setConcluidaEm(LocalDateTime concluidaEm) { this.concluidaEm = concluidaEm; }
    public String getAutor() { return autor; }
    public void setAutor(String autor) { this.autor = autor; }
    public LocalDateTime getCriadaEm() { return criadaEm; }
}

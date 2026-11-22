package com.projeto.problemasurbanos.entity;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

// Linha do historico de manutencao de uma infraestrutura. Pode nascer de uma obra e/ou de uma ocorrencia.
@Entity
@Table(name = "intervencoes")
public class Intervencao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "infraestrutura_id", nullable = false)
    private Infraestrutura infraestrutura;

    @ManyToOne
    @JoinColumn(name = "obra_id")
    private Obra obra;

    @ManyToOne
    @JoinColumn(name = "solicitacao_id")
    private Solicitacao solicitacao;

    @Column(nullable = false)
    private LocalDate data;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoIntervencao tipo;

    @Column(nullable = false, length = 1000)
    private String descricao;

    @ManyToOne
    @JoinColumn(name = "equipe_id")
    private Equipe equipe;

    @Column(length = 100)
    private String autor;

    @Column(nullable = false)
    private LocalDateTime criadaEm = LocalDateTime.now();

    public Long getId() { return id; }
    public Infraestrutura getInfraestrutura() { return infraestrutura; }
    public void setInfraestrutura(Infraestrutura infraestrutura) { this.infraestrutura = infraestrutura; }
    public Obra getObra() { return obra; }
    public void setObra(Obra obra) { this.obra = obra; }
    public Solicitacao getSolicitacao() { return solicitacao; }
    public void setSolicitacao(Solicitacao solicitacao) { this.solicitacao = solicitacao; }
    public LocalDate getData() { return data; }
    public void setData(LocalDate data) { this.data = data; }
    public TipoIntervencao getTipo() { return tipo; }
    public void setTipo(TipoIntervencao tipo) { this.tipo = tipo; }
    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = descricao; }
    public Equipe getEquipe() { return equipe; }
    public void setEquipe(Equipe equipe) { this.equipe = equipe; }
    public String getAutor() { return autor; }
    public void setAutor(String autor) { this.autor = autor; }
    public LocalDateTime getCriadaEm() { return criadaEm; }
}

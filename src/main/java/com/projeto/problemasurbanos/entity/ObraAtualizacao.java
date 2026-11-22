package com.projeto.problemasurbanos.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

// Linha do historico de uma obra: anotacao da equipe e/ou mudanca de status
@Entity
@Table(name = "obra_atualizacoes")
public class ObraAtualizacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "obra_id", nullable = false)
    private Obra obra;

    @Column(nullable = false)
    private LocalDateTime data = LocalDateTime.now();

    @Column(nullable = false, length = 1000)
    private String texto;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private StatusObra statusAnterior;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private StatusObra statusNovo;

    @Column(length = 100)
    private String autor;

    public Long getId() { return id; }
    public Obra getObra() { return obra; }
    public void setObra(Obra obra) { this.obra = obra; }
    public LocalDateTime getData() { return data; }
    public String getTexto() { return texto; }
    public void setTexto(String texto) { this.texto = texto; }
    public StatusObra getStatusAnterior() { return statusAnterior; }
    public void setStatusAnterior(StatusObra statusAnterior) { this.statusAnterior = statusAnterior; }
    public StatusObra getStatusNovo() { return statusNovo; }
    public void setStatusNovo(StatusObra statusNovo) { this.statusNovo = statusNovo; }
    public String getAutor() { return autor; }
    public void setAutor(String autor) { this.autor = autor; }
}

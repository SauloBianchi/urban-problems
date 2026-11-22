package com.projeto.problemasurbanos.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

// Linha do historico de uma fiscalizacao: registro, providencia, mudanca de resultado, ocorrencia gerada ou ligada
@Entity
@Table(name = "fiscalizacao_historico")
public class FiscalizacaoHistorico {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "fiscalizacao_id", nullable = false)
    private Fiscalizacao fiscalizacao;

    @Column(nullable = false)
    private LocalDateTime data = LocalDateTime.now();

    @Column(nullable = false, length = 1000)
    private String texto;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private ResultadoFiscalizacao resultadoAnterior;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private ResultadoFiscalizacao resultadoNovo;

    @Column(length = 100)
    private String autor;

    public FiscalizacaoHistorico() { }

    public FiscalizacaoHistorico(Fiscalizacao fiscalizacao, String texto, ResultadoFiscalizacao anterior, ResultadoFiscalizacao novo, String autor) {
        this.fiscalizacao = fiscalizacao;
        this.texto = texto;
        this.resultadoAnterior = anterior;
        this.resultadoNovo = novo;
        this.autor = autor;
    }

    public Long getId() { return id; }
    public Fiscalizacao getFiscalizacao() { return fiscalizacao; }
    public LocalDateTime getData() { return data; }
    public String getTexto() { return texto; }
    public ResultadoFiscalizacao getResultadoAnterior() { return resultadoAnterior; }
    public ResultadoFiscalizacao getResultadoNovo() { return resultadoNovo; }
    public String getAutor() { return autor; }
}

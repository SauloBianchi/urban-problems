package com.projeto.problemasurbanos.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

// Registro generico de mudanca de uma informacao importante: quem mudou, o que mudou, de qual valor para qual.
// "entidade" diz de que tipo de registro se trata (hoje: SOLICITACAO); outros modulos podem usar a mesma tabela.
@Entity
@Table(name = "historico_alteracoes", indexes = @Index(name = "idx_hist_alt_entidade", columnList = "entidade, entidadeId"))
public class HistoricoAlteracao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 30)
    private String entidade;

    @Column(nullable = false)
    private Long entidadeId;

    @Column(nullable = false, length = 80)
    private String campo;

    @Column(length = 500)
    private String valorAnterior;

    @Column(length = 500)
    private String valorNovo;

    @Column(length = 100)
    private String autor;

    @Column(nullable = false)
    private LocalDateTime data = LocalDateTime.now();

    public HistoricoAlteracao() { }

    public HistoricoAlteracao(String entidade, Long entidadeId, String campo, String anterior, String novo, String autor) {
        this.entidade = entidade;
        this.entidadeId = entidadeId;
        this.campo = campo;
        this.valorAnterior = anterior;
        this.valorNovo = novo;
        this.autor = autor;
    }

    public Long getId() { return id; }
    public String getEntidade() { return entidade; }
    public Long getEntidadeId() { return entidadeId; }
    public String getCampo() { return campo; }
    public String getValorAnterior() { return valorAnterior; }
    public String getValorNovo() { return valorNovo; }
    public String getAutor() { return autor; }
    public LocalDateTime getData() { return data; }
}

package com.projeto.problemasurbanos.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

// "Eu tambem vejo esse problema": uma pessoa apoia a ocorrencia de outra (no maximo uma vez)
@Entity
@Table(name = "apoios", uniqueConstraints = @UniqueConstraint(columnNames = {"solicitacao_id", "pessoa_id"}))
public class Apoio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "solicitacao_id", nullable = false)
    private Solicitacao solicitacao;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "pessoa_id", nullable = false)
    private Pessoa pessoa;

    @Column(nullable = false)
    private LocalDateTime data = LocalDateTime.now();

    public Long getId() { return id; }
    public Solicitacao getSolicitacao() { return solicitacao; }
    public void setSolicitacao(Solicitacao solicitacao) { this.solicitacao = solicitacao; }
    public Pessoa getPessoa() { return pessoa; }
    public void setPessoa(Pessoa pessoa) { this.pessoa = pessoa; }
    public LocalDateTime getData() { return data; }
}

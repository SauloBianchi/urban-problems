package com.projeto.problemasurbanos.entity;

import jakarta.persistence.*;

import java.time.LocalDate;

// Vinculo de uma conta (Pessoa) com uma equipe. A conta continua sendo de municipe; o vinculo acrescenta o papel FUNCIONARIO.
@Entity
@Table(name = "funcionarios")
public class Funcionario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Uma pessoa so pode ter um vinculo
    @OneToOne(optional = false)
    @JoinColumn(name = "pessoa_id", nullable = false, unique = true)
    private Pessoa pessoa;

    @ManyToOne(optional = false)
    @JoinColumn(name = "equipe_id", nullable = false)
    private Equipe equipe;

    @Column(length = 80)
    private String cargo;

    private boolean ativo = true;

    @Column(nullable = false)
    private LocalDate desde = LocalDate.now();

    public Long getId() { return id; }
    public Pessoa getPessoa() { return pessoa; }
    public void setPessoa(Pessoa pessoa) { this.pessoa = pessoa; }
    public Equipe getEquipe() { return equipe; }
    public void setEquipe(Equipe equipe) { this.equipe = equipe; }
    public String getCargo() { return cargo; }
    public void setCargo(String cargo) { this.cargo = cargo; }
    public boolean isAtivo() { return ativo; }
    public void setAtivo(boolean ativo) { this.ativo = ativo; }
    public LocalDate getDesde() { return desde; }
}

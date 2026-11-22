package com.projeto.problemasurbanos.dto;

import com.projeto.problemasurbanos.entity.Funcionario;

import java.time.LocalDate;

public class FuncionarioResponseDTO {

    private final Long id;
    private final Long pessoaId;
    private final String nome;
    private final String email;
    private final Long equipeId;
    private final String equipeNome;
    private final String cargo;
    private final boolean ativo;
    private final LocalDate desde;

    public FuncionarioResponseDTO(Funcionario f) {
        this.id = f.getId();
        this.pessoaId = f.getPessoa().getId();
        this.nome = f.getPessoa().getNome();
        this.email = f.getPessoa().getEmail();
        this.equipeId = f.getEquipe().getId();
        this.equipeNome = f.getEquipe().getNome();
        this.cargo = f.getCargo();
        this.ativo = f.isAtivo();
        this.desde = f.getDesde();
    }

    public Long getId() { return id; }
    public Long getPessoaId() { return pessoaId; }
    public String getNome() { return nome; }
    public String getEmail() { return email; }
    public Long getEquipeId() { return equipeId; }
    public String getEquipeNome() { return equipeNome; }
    public String getCargo() { return cargo; }
    public boolean isAtivo() { return ativo; }
    public LocalDate getDesde() { return desde; }
}

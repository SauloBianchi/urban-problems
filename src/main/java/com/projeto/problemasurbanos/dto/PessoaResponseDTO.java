package com.projeto.problemasurbanos.dto;

import com.projeto.problemasurbanos.entity.Pessoa;
import java.time.LocalDate;

public class PessoaResponseDTO {

    private Long id;
    private String nome;
    private String email;
    private String cpf;
    private String telefone;
    private LocalDate dataCadastro;
    private LocalDate bloqueadaAte;
    private boolean doisFatoresAtivo;
    private boolean admin;

    public PessoaResponseDTO(Pessoa pessoa) {
        this.id = pessoa.getId();
        this.nome = pessoa.getNome();
        this.email = pessoa.getEmail();
        this.cpf = pessoa.getCpf();
        this.telefone = pessoa.getTelefone();
        this.dataCadastro = pessoa.getDataCadastro();
        this.bloqueadaAte = pessoa.getBloqueadaAte();
        this.doisFatoresAtivo = pessoa.isDoisFatoresAtivo();
    }

    public Long getId() { return id; }
    public String getNome() { return nome; }
    public String getEmail() { return email; }
    public String getCpf() { return cpf; }
    public String getTelefone() { return telefone; }
    public LocalDate getDataCadastro() { return dataCadastro; }
    public LocalDate getBloqueadaAte() { return bloqueadaAte; }
    public boolean isDoisFatoresAtivo() { return doisFatoresAtivo; }
    public boolean isAdmin() { return admin; }
    public void setAdmin(boolean admin) { this.admin = admin; }
}

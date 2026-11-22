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
    private Long bairroId;
    private String bairroNome;

    public PessoaResponseDTO(Pessoa pessoa) {
        this.id = pessoa.getId();
        this.nome = pessoa.getNome();
        this.email = pessoa.getEmail();
        this.cpf = pessoa.getCpf();
        this.telefone = pessoa.getTelefone();
        this.dataCadastro = pessoa.getDataCadastro();
        this.bloqueadaAte = pessoa.getBloqueadaAte();
        this.bairroId = pessoa.getBairro() != null ? pessoa.getBairro().getId() : null;
        this.bairroNome = pessoa.getBairro() != null ? pessoa.getBairro().getNome() : null;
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
    public Long getBairroId() { return bairroId; }
    public String getBairroNome() { return bairroNome; }
    public boolean isAdmin() { return admin; }
    public void setAdmin(boolean admin) { this.admin = admin; }
}

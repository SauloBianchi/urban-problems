package com.projeto.problemasurbanos.dto;

import com.projeto.problemasurbanos.entity.Pessoa;
import java.time.LocalDate;

public class PessoaResponseDTO {

    private Long id;
    private String nome;
    private String email;
    private String cpf;
    private LocalDate dataCadastro;
    private LocalDate bloqueadaAte;

    public PessoaResponseDTO(Pessoa pessoa) {
        this.id = pessoa.getId();
        this.nome = pessoa.getNome();
        this.email = pessoa.getEmail();
        this.cpf = pessoa.getCpf();
        this.dataCadastro = pessoa.getDataCadastro();
        this.bloqueadaAte = pessoa.getBloqueadaAte();
    }

    public Long getId() { return id; }
    public String getNome() { return nome; }
    public String getEmail() { return email; }
    public String getCpf() { return cpf; }
    public LocalDate getDataCadastro() { return dataCadastro; }
    public LocalDate getBloqueadaAte() { return bloqueadaAte; }
}

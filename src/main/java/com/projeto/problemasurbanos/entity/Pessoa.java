package com.projeto.problemasurbanos.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "pessoas")
public class Pessoa {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nome;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false, unique = true, length = 11)
    private String cpf; // somente digitos (a formatacao e removida no service)

    @Column(nullable = false, length = 11)
    private String telefone; // somente digitos, DDD + numero

    @Column(name = "data_cadastro", nullable = false, updatable = false)
    private LocalDate dataCadastro;

    // null = pessoa ativa; preenchido = bloqueada ate essa data
    @Column(name = "bloqueada_ate")
    private LocalDate bloqueadaAte;

    // Bairro informado pela propria pessoa (opcional): alimenta a pagina "Meu bairro"
    @ManyToOne
    @JoinColumn(name = "bairro_id")
    private Bairro bairro;

    // Hash BCrypt da senha (a senha em texto puro nunca e guardada)
    @Column(length = 100)
    private String senhaHash;

    // Verificacao em duas etapas (ligada por padrao): a cada login com senha, um codigo e enviado para o e-mail da pessoa
    private boolean doisFatoresAtivo = true; // ligado por padrao

    @OneToMany(mappedBy = "pessoa")
    private List<Solicitacao> solicitacoes = new ArrayList<>();

    @PrePersist
    public void prePersist() {
        this.dataCadastro = LocalDate.now();
    }

    public Pessoa() {}

    // Getters e Setters

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getCpf() { return cpf; }
    public void setCpf(String cpf) { this.cpf = cpf; }

    public String getTelefone() { return telefone; }
    public void setTelefone(String telefone) { this.telefone = telefone; }

    public LocalDate getDataCadastro() { return dataCadastro; }
    public void setDataCadastro(LocalDate dataCadastro) { this.dataCadastro = dataCadastro; }

    public String getSenhaHash() { return senhaHash; }
    public void setSenhaHash(String senhaHash) { this.senhaHash = senhaHash; }

    public boolean isDoisFatoresAtivo() { return doisFatoresAtivo; }
    public void setDoisFatoresAtivo(boolean doisFatoresAtivo) { this.doisFatoresAtivo = doisFatoresAtivo; }

    public Bairro getBairro() { return bairro; }
    public void setBairro(Bairro bairro) { this.bairro = bairro; }
    public LocalDate getBloqueadaAte() { return bloqueadaAte; }
    public void setBloqueadaAte(LocalDate bloqueadaAte) { this.bloqueadaAte = bloqueadaAte; }

    public List<Solicitacao> getSolicitacoes() { return solicitacoes; }
    public void setSolicitacoes(List<Solicitacao> solicitacoes) { this.solicitacoes = solicitacoes; }
}

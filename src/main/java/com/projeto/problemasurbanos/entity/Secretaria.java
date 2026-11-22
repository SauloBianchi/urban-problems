package com.projeto.problemasurbanos.entity;

import jakarta.persistence.*;

import java.util.HashSet;
import java.util.Set;

// Secretaria ou departamento responsavel por servicos, obras, fiscalizacoes e atividades municipais
@Entity
@Table(name = "secretarias")
public class Secretaria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String nome;

    @Column(length = 20)
    private String sigla;

    @Column(length = 600)
    private String descricao;

    // Nome do titular (secretario/diretor); texto, nao e uma conta
    @Column(length = 100)
    private String responsavel;

    @Column(length = 120)
    private String email;

    @Column(length = 30)
    private String telefone;

    // Codigos das categorias de ocorrencia que esta secretaria atende
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "secretaria_categorias", joinColumns = @JoinColumn(name = "secretaria_id"))
    @Column(name = "categoria_codigo", length = 40)
    private Set<String> categorias = new HashSet<>();

    private boolean ativa = true;

    public Long getId() { return id; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public String getSigla() { return sigla; }
    public void setSigla(String sigla) { this.sigla = sigla; }
    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = descricao; }
    public String getResponsavel() { return responsavel; }
    public void setResponsavel(String responsavel) { this.responsavel = responsavel; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getTelefone() { return telefone; }
    public void setTelefone(String telefone) { this.telefone = telefone; }
    public Set<String> getCategorias() { return categorias; }
    public void setCategorias(Set<String> categorias) { this.categorias = categorias; }
    public boolean isAtiva() { return ativa; }
    public void setAtiva(boolean ativa) { this.ativa = ativa; }
}

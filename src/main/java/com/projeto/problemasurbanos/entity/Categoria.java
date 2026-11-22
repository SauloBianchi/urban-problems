package com.projeto.problemasurbanos.entity;

import jakarta.persistence.*;

// Categoria de problema urbano, editavel pela equipe (antes era um enum fixo no codigo)
@Entity
@Table(name = "categorias")
public class Categoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Identificador estavel gerado a partir do nome (ex: "QUEDA_DE_ARVORE"); e o que fica gravado no Problema
    @Column(nullable = false, unique = true, length = 40)
    private String codigo;

    @Column(nullable = false, length = 60)
    private String nome;

    // Nome de um icone do Material Symbols (ex: "construction")
    @Column(nullable = false, length = 40)
    private String icone;

    // Desativada: some da tela de registro, mas as ocorrencias antigas continuam validas
    private boolean ativa = true;

    // Grupo de exibicao (ex.: "Vias publicas"): organiza as categorias nas telas. Opcional; sem grupo aparece em "Outros".
    @Column(length = 60)
    private String grupo;

    public Long getId() { return id; }
    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public String getIcone() { return icone; }
    public void setIcone(String icone) { this.icone = icone; }
    public String getGrupo() { return grupo; }
    public void setGrupo(String grupo) { this.grupo = grupo; }
    public boolean isAtiva() { return ativa; }
    public void setAtiva(boolean ativa) { this.ativa = ativa; }
}

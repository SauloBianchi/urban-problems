package com.projeto.problemasurbanos.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

// Equipe responsavel por servicos urbanos (ex.: Iluminacao publica, Pavimentacao). Equipes nao sao apagadas: sao desativadas.
@Entity
@Table(name = "equipes")
public class Equipe {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 80)
    private String nome;

    @Column(length = 300)
    private String descricao;

    // Codigos das categorias (Categoria.codigo) em que a equipe atua
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "equipe_especialidades", joinColumns = @JoinColumn(name = "equipe_id"))
    @Column(name = "categoria_codigo", length = 40)
    private Set<String> especialidades = new HashSet<>();

    private boolean ativa = true;

    @Column(nullable = false)
    private LocalDateTime criadaEm = LocalDateTime.now();

    public Long getId() { return id; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = descricao; }
    public Set<String> getEspecialidades() { return especialidades; }
    public void setEspecialidades(Set<String> especialidades) { this.especialidades = especialidades; }
    public boolean isAtiva() { return ativa; }
    public void setAtiva(boolean ativa) { this.ativa = ativa; }
    public LocalDateTime getCriadaEm() { return criadaEm; }
}

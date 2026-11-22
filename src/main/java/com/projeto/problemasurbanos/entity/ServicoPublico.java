package com.projeto.problemasurbanos.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

// Servico do catalogo da prefeitura. O botao "solicitar" da tela reaproveita o registro de ocorrencia
// (registro.html?categoria=CODIGO ou, sem categoria, ?grupo=NOME): nao existe fluxo paralelo de pedido.
@Entity
@Table(name = "servicos_publicos")
public class ServicoPublico {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String nome;

    @Column(length = 1000)
    private String descricao;

    @Column(length = 1000)
    private String requisitos;

    @Column(length = 1000)
    private String informacoesNecessarias;

    @Column(length = 1000)
    private String orientacoes;

    // Codigo de uma categoria de ocorrencia existente (opcional) e/ou grupo de categorias a destacar no registro
    @Column(length = 50)
    private String categoriaCodigo;

    @Column(length = 80)
    private String grupoCategoria;

    @ManyToOne
    @JoinColumn(name = "secretaria_id")
    private Secretaria secretaria;

    private boolean ativo = true;

    @Column(nullable = false)
    private LocalDateTime criadoEm = LocalDateTime.now();

    public Long getId() { return id; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = descricao; }
    public String getRequisitos() { return requisitos; }
    public void setRequisitos(String requisitos) { this.requisitos = requisitos; }
    public String getInformacoesNecessarias() { return informacoesNecessarias; }
    public void setInformacoesNecessarias(String informacoesNecessarias) { this.informacoesNecessarias = informacoesNecessarias; }
    public String getOrientacoes() { return orientacoes; }
    public void setOrientacoes(String orientacoes) { this.orientacoes = orientacoes; }
    public String getCategoriaCodigo() { return categoriaCodigo; }
    public void setCategoriaCodigo(String categoriaCodigo) { this.categoriaCodigo = categoriaCodigo; }
    public String getGrupoCategoria() { return grupoCategoria; }
    public void setGrupoCategoria(String grupoCategoria) { this.grupoCategoria = grupoCategoria; }
    public Secretaria getSecretaria() { return secretaria; }
    public void setSecretaria(Secretaria secretaria) { this.secretaria = secretaria; }
    public boolean isAtivo() { return ativo; }
    public void setAtivo(boolean ativo) { this.ativo = ativo; }
    public LocalDateTime getCriadoEm() { return criadoEm; }
}

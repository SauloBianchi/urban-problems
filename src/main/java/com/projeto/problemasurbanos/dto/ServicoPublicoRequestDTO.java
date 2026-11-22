package com.projeto.problemasurbanos.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class ServicoPublicoRequestDTO {

    @NotBlank(message = "Informe o nome do servico")
    @Size(min = 3, max = 120, message = "O nome deve ter entre 3 e 120 caracteres")
    private String nome;

    @Size(max = 1000, message = "A descricao deve ter no maximo 1000 caracteres")
    private String descricao;
    @Size(max = 1000, message = "Os requisitos devem ter no maximo 1000 caracteres")
    private String requisitos;
    @Size(max = 1000, message = "As informacoes necessarias devem ter no maximo 1000 caracteres")
    private String informacoesNecessarias;
    @Size(max = 1000, message = "As orientacoes devem ter no maximo 1000 caracteres")
    private String orientacoes;

    @Size(max = 50, message = "O codigo da categoria deve ter no maximo 50 caracteres")
    private String categoriaCodigo;
    @Size(max = 80, message = "O grupo deve ter no maximo 80 caracteres")
    private String grupoCategoria;
    private Long secretariaId;

    private static String limpa(String s) { return (s == null || s.isBlank()) ? null : s.trim(); }

    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome == null ? null : nome.trim(); }
    public String getDescricao() { return descricao; }
    public void setDescricao(String v) { this.descricao = limpa(v); }
    public String getRequisitos() { return requisitos; }
    public void setRequisitos(String v) { this.requisitos = limpa(v); }
    public String getInformacoesNecessarias() { return informacoesNecessarias; }
    public void setInformacoesNecessarias(String v) { this.informacoesNecessarias = limpa(v); }
    public String getOrientacoes() { return orientacoes; }
    public void setOrientacoes(String v) { this.orientacoes = limpa(v); }
    public String getCategoriaCodigo() { return categoriaCodigo; }
    public void setCategoriaCodigo(String v) { this.categoriaCodigo = limpa(v); }
    public String getGrupoCategoria() { return grupoCategoria; }
    public void setGrupoCategoria(String v) { this.grupoCategoria = limpa(v); }
    public Long getSecretariaId() { return secretariaId; }
    public void setSecretariaId(Long secretariaId) { this.secretariaId = secretariaId; }
}

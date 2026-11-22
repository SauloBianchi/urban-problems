package com.projeto.problemasurbanos.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.LinkedHashSet;
import java.util.Set;

public class SecretariaRequestDTO {

    @NotBlank(message = "O nome da secretaria e obrigatorio")
    @Size(min = 3, max = 100, message = "O nome deve ter entre 3 e 100 caracteres")
    private String nome;

    @Size(max = 20, message = "A sigla deve ter no maximo 20 caracteres")
    private String sigla;

    @Size(max = 600, message = "A descricao deve ter no maximo 600 caracteres")
    private String descricao;

    @Size(max = 100, message = "O responsavel deve ter no maximo 100 caracteres")
    private String responsavel;

    @Email(message = "E-mail institucional invalido")
    @Size(max = 120, message = "O e-mail deve ter no maximo 120 caracteres")
    private String email;

    @Pattern(regexp = "^[0-9 ()+.-]{8,30}$", message = "Telefone invalido")
    private String telefone;

    // Codigos das categorias de ocorrencia que a secretaria atende
    @Size(max = 80, message = "Informe no maximo 80 categorias")
    private Set<String> categorias = new LinkedHashSet<>();

    private static String limpa(String s) { return (s == null || s.isBlank()) ? null : s.trim(); }

    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome == null ? null : nome.trim(); }
    public String getSigla() { return sigla; }
    public void setSigla(String sigla) { this.sigla = limpa(sigla); }
    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = limpa(descricao); }
    public String getResponsavel() { return responsavel; }
    public void setResponsavel(String responsavel) { this.responsavel = limpa(responsavel); }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email == null || email.isBlank() ? null : email.trim().toLowerCase(); }
    public String getTelefone() { return telefone; }
    public void setTelefone(String telefone) { this.telefone = limpa(telefone); }
    public Set<String> getCategorias() { return categorias; }
    public void setCategorias(Set<String> categorias) { this.categorias = categorias == null ? new LinkedHashSet<>() : categorias; }
}

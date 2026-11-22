package com.projeto.problemasurbanos.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.LinkedHashSet;
import java.util.Set;

public class EquipeRequestDTO {

    @NotBlank(message = "O nome da equipe e obrigatorio")
    @Size(min = 3, max = 80, message = "O nome deve ter entre 3 e 80 caracteres")
    private String nome;

    @Size(max = 300, message = "A descricao deve ter no maximo 300 caracteres")
    private String descricao;

    // Codigos de categoria (ex.: ILUMINACAO_PUBLICA) em que a equipe atua
    @Size(max = 20, message = "Informe no maximo 20 especialidades")
    private Set<String> especialidades = new LinkedHashSet<>();

    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome == null ? null : nome.trim(); }
    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = (descricao == null || descricao.isBlank()) ? null : descricao.trim(); }
    public Set<String> getEspecialidades() { return especialidades; }
    public void setEspecialidades(Set<String> especialidades) { this.especialidades = especialidades == null ? new LinkedHashSet<>() : especialidades; }
}

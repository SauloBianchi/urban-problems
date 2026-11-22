package com.projeto.problemasurbanos.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class CategoriaRequestDTO {

    @NotBlank(message = "O nome e obrigatorio")
    @Size(min = 2, max = 60, message = "O nome deve ter entre 2 e 60 caracteres")
    private String nome;

    // Nome de icone do Material Symbols (so letras minusculas, numeros e _)
    @NotBlank(message = "O icone e obrigatorio")
    @Pattern(regexp = "^[a-z0-9_]{2,40}$", message = "Icone invalido")
    private String icone;

    private Boolean ativa;

    // Opcional. Ausente = nao muda; texto vazio = remove o grupo
    @Size(max = 60, message = "O grupo deve ter no maximo 60 caracteres")
    private String grupo;

    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public String getIcone() { return icone; }
    public void setIcone(String icone) { this.icone = icone; }
    public String getGrupo() { return grupo; }
    public void setGrupo(String grupo) { this.grupo = grupo; }
    public Boolean getAtiva() { return ativa; }
    public void setAtiva(Boolean ativa) { this.ativa = ativa; }
}

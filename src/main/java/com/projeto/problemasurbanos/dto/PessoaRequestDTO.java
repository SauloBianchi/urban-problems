package com.projeto.problemasurbanos.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class PessoaRequestDTO {

    @NotBlank(message = "O nome e obrigatorio")
    @Size(min = 3, max = 120, message = "O nome deve ter entre 3 e 120 caracteres")
    private String nome;

    @NotBlank(message = "O e-mail e obrigatorio")
    @Email(message = "E-mail invalido")
    @Size(max = 150, message = "O e-mail deve ter no maximo 150 caracteres")
    private String email;

    // Aceita 000.000.000-00 (como no layout) ou apenas os 11 digitos
    @NotBlank(message = "O CPF e obrigatorio")
    @Pattern(regexp = "^\\d{3}\\.?\\d{3}\\.?\\d{3}-?\\d{2}$",
             message = "CPF invalido. Use o formato 000.000.000-00 ou apenas 11 digitos")
    @com.projeto.problemasurbanos.validation.Cpf
    private String cpf;

    // Aceita (00) 00000-0000, (00) 0000-0000 ou apenas digitos
    @NotBlank(message = "O telefone e obrigatorio")
    @Pattern(regexp = "^\\(?\\d{2}\\)?\\s?\\d{4,5}-?\\d{4}$",
             message = "Telefone invalido. Use o formato (00) 00000-0000")
    private String telefone;

    // Obrigatoria no cadastro (checado no service); opcional no PUT (vazia = mantem a senha atual).
    // Limite de 72: o BCrypt so considera os primeiros 72 bytes.
    @Size(min = 8, max = 72, message = "A senha deve ter entre 8 e 72 caracteres")
    private String senha;

    // Obrigatoria so para TROCAR a senha (PUT /pessoas/{id}): precisa bater com a senha atual
    @Size(max = 72, message = "Senha atual invalida")
    private String senhaAtual;

    public String getSenhaAtual() { return senhaAtual; }
    public void setSenhaAtual(String senhaAtual) { this.senhaAtual = (senhaAtual == null || senhaAtual.isBlank()) ? null : senhaAtual; }

    public String getSenha() { return senha; }
    public void setSenha(String senha) { this.senha = (senha == null || senha.isBlank()) ? null : senha; }

    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }

    public String getEmail() { return email; }
    // e-mail sempre em minusculas e sem espacos
    public void setEmail(String email) { this.email = email == null ? null : email.trim().toLowerCase(); }

    public String getCpf() { return cpf; }
    public void setCpf(String cpf) { this.cpf = cpf; }

    public String getTelefone() { return telefone; }
    public void setTelefone(String telefone) { this.telefone = telefone; }
}

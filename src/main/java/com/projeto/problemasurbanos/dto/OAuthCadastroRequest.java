package com.projeto.problemasurbanos.dto;

import com.projeto.problemasurbanos.validation.Cpf;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record OAuthCadastroRequest(
        @NotBlank(message = "O nome e obrigatorio")
        @Size(min = 3, max = 120, message = "O nome deve ter entre 3 e 120 caracteres") String nome,
        @NotBlank(message = "O CPF e obrigatorio")
        @Cpf
        @Pattern(regexp = "^\\d{3}\\.?\\d{3}\\.?\\d{3}-?\\d{2}$", message = "CPF invalido. Use o formato 000.000.000-00 ou apenas 11 digitos") String cpf,
        @NotBlank(message = "O telefone e obrigatorio")
        @Pattern(regexp = "^\\(?\\d{2}\\)?\\s?\\d{4,5}-?\\d{4}$", message = "Telefone invalido. Use o formato (00) 00000-0000") String telefone) {}

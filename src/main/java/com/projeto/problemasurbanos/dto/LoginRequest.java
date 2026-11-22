package com.projeto.problemasurbanos.dto;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(@NotBlank(message = "O e-mail e obrigatorio") String email,
                           @NotBlank(message = "A senha e obrigatoria") String senha) {}

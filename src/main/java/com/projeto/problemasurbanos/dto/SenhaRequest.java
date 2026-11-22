package com.projeto.problemasurbanos.dto;

import jakarta.validation.constraints.NotBlank;

public record SenhaRequest(@NotBlank(message = "A senha e obrigatoria") String senha) {}

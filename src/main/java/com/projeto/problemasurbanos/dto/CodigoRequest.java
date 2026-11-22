package com.projeto.problemasurbanos.dto;

import jakarta.validation.constraints.NotBlank;

public record CodigoRequest(@NotBlank(message = "O codigo e obrigatorio") String codigo) {}

package com.projeto.problemasurbanos.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** CPF com os dois digitos verificadores corretos (aceita com ou sem pontuacao). Vazio e tratado por @NotBlank. */
@Documented
@Constraint(validatedBy = CpfValidador.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
public @interface Cpf {
    String message() default "CPF invalido: os digitos verificadores nao conferem";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}

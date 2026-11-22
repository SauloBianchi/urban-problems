package com.projeto.problemasurbanos.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class CpfValidador implements ConstraintValidator<Cpf, String> {

    @Override
    public boolean isValid(String valor, ConstraintValidatorContext contexto) {
        return valor == null || valor.isBlank() || valido(valor);
    }

    /** Valida os digitos verificadores. Recusa tamanho diferente de 11 e sequencias repetidas (111.111.111-11). */
    public static boolean valido(String cpf) {
        if (cpf == null) {
            return false;
        }
        String d = cpf.replaceAll("\\D", "");
        if (d.length() != 11 || d.chars().distinct().count() == 1) {
            return false;
        }
        return digito(d, 9) == d.charAt(9) - '0' && digito(d, 10) == d.charAt(10) - '0';
    }

    // Digito verificador calculado sobre os 'quantos' primeiros digitos (pesos de quantos+1 ate 2)
    private static int digito(String d, int quantos) {
        int soma = 0;
        for (int i = 0; i < quantos; i++) {
            soma += (d.charAt(i) - '0') * (quantos + 1 - i);
        }
        return (soma * 10) % 11 % 10;
    }
}

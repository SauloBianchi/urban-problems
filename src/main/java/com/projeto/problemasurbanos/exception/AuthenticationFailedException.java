package com.projeto.problemasurbanos.exception;

// Falha de autenticacao (senha/codigo invalido, sessao expirada...) -> HTTP 401
public class AuthenticationFailedException extends RuntimeException {
    public AuthenticationFailedException(String message) {
        super(message);
    }
}

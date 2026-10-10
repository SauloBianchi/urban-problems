package com.projeto.problemasurbanos.security;

import java.io.Serializable;

// Identidade verificada pelo Google/GitHub de quem ainda nao tem cadastro (guardada na sessao do servidor)
public record OAuthPendente(String email, String nome) implements Serializable {}

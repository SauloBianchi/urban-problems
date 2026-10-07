package com.projeto.problemasurbanos.security;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;

@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http,
                                           ObjectProvider<ClientRegistrationRepository> clientes,
                                           OAuth2LoginSuccessHandler oauthSuccessHandler) throws Exception {
        http
            // API consumida pelo proprio front (mesma origem). Em producao, habilitar CSRF.
            .csrf(csrf -> csrf.disable())
            .headers(h -> h.frameOptions(f -> f.sameOrigin())) // console do H2 usa frames
            .authorizeHttpRequests(a -> a
                .requestMatchers("/", "/*.html", "/*.js", "/*.css", "/favicon.ico", "/error").permitAll()
                .requestMatchers("/auth/login", "/auth/2fa/verify", "/auth/2fa/reenviar", "/auth/config", "/auth/logout").permitAll()
                .requestMatchers(HttpMethod.POST, "/pessoas").permitAll() // cadastro
                .requestMatchers("/oauth2/**", "/login/oauth2/**").permitAll()
                .anyRequest().authenticated())
            // API: sem sessao responde 401 em JSON/status, nunca redireciona para tela de login
            .exceptionHandling(e -> e.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)));

        // Login social so e ligado se houver credenciais configuradas (veja oauth.properties.example)
        if (clientes.getIfAvailable() != null) {
            http.oauth2Login(o -> o
                .loginPage("/login.html")
                .successHandler(oauthSuccessHandler)
                .failureUrl("/login.html?erro=oauth"));
        }
        return http.build();
    }
}

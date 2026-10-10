package com.projeto.problemasurbanos.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@Configuration
public class SecurityConfig {

    private static final Logger log = LoggerFactory.getLogger(SecurityConfig.class);

    // Mostra no console se o login social foi carregado e qual URI cadastrar no Google/GitHub
    @Bean
    public ApplicationRunner logLoginSocial(ObjectProvider<ClientRegistrationRepository> clientes,
                                            @Value("${server.port:8080}") int porta) {
        return args -> {
            ClientRegistrationRepository repo = clientes.getIfAvailable();
            if (repo instanceof Iterable<?> registros) {
                for (Object r : registros) {
                    if (r instanceof ClientRegistration cr) {
                        log.info("Login social ATIVO: {}. URI de redirecionamento a cadastrar no provedor: http://localhost:{}/login/oauth2/code/{} (abra o sistema por http://localhost:{}/)",
                                cr.getRegistrationId(), porta, cr.getRegistrationId(), porta);
                    }
                }
            } else {
                log.info("Login social DESATIVADO: oauth.properties nao encontrado (ele precisa ficar na pasta de onde a aplicacao e iniciada, ao lado do pom.xml).");
            }
        };
    }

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
                .requestMatchers("/auth/login", "/auth/2fa/verify", "/auth/2fa/reenviar", "/auth/oauth/**", "/auth/config", "/auth/logout").permitAll()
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
                .failureHandler((request, response, exception) -> {
                    // codigo do erro (ex: invalid_client, authorization_request_not_found) vai para a tela e para o log
                    String motivo = exception instanceof OAuth2AuthenticationException oae
                            ? oae.getError().getErrorCode() : exception.getClass().getSimpleName();
                    log.warn("Falha no login OAuth2: {} - {}", motivo, exception.getMessage());
                    response.sendRedirect("/login.html?erro=oauth&motivo=" + URLEncoder.encode(motivo, StandardCharsets.UTF_8));
                }));
        }
        return http.build();
    }
}

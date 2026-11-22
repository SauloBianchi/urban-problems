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
                log.info("Login social DESATIVADO: nenhuma credencial carregada. Coloque o arquivo oauth.properties em: {}{}oauth.properties (preencha client-id e client-secret sem '#' na frente e reinicie).",
                        System.getProperty("user.dir"), java.io.File.separator);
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
                                           OAuth2LoginSuccessHandler oauthSuccessHandler,
                                           @Value("${app.origens-confiaveis:}") String origensConfiaveis) throws Exception {
        http
            // API consumida pelo proprio front (mesma origem). O token CSRF fica desligado e a protecao vem de
            // OrigemConfiavelFilter (so aceita escrita vinda do proprio site) + cookie de sessao SameSite.
            .csrf(csrf -> csrf.disable())
            .addFilterBefore(new OrigemConfiavelFilter(origensConfiaveis), org.springframework.security.web.csrf.CsrfFilter.class)
            .headers(h -> h.frameOptions(f -> f.sameOrigin())) // console do H2 usa frames
            .authorizeHttpRequests(a -> a
                .requestMatchers("/", "/*.html", "/*.js", "/*.css", "/favicon.ico", "/error").permitAll()
                .requestMatchers("/auth/login", "/auth/2fa/verify", "/auth/2fa/reenviar", "/auth/oauth/**", "/auth/disponibilidade", "/auth/config", "/auth/logout").permitAll()
                .requestMatchers(HttpMethod.POST, "/pessoas").permitAll() // cadastro
                .requestMatchers("/oauth2/**", "/login/oauth2/**").permitAll()
                .requestMatchers("/publico/**").permitAll()
                .requestMatchers("/h2-console/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.GET, "/categorias").permitAll()
                .requestMatchers(HttpMethod.POST, "/categorias").hasRole("ADMIN")
                .requestMatchers(HttpMethod.PUT, "/categorias/*").hasRole("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/categorias/*").hasRole("ADMIN")
                // consultas internas de "relacionados", historico de alteracoes e marca antes/depois: so a equipe
                // (antes das regras gerais de /bairros, /obras e /secretarias, que sao abertas a leitura)
                .requestMatchers(HttpMethod.GET, "/bairros/*/relacionados", "/obras/*/relacionados", "/secretarias/*/relacionados",
                        "/solicitacoes/*/relacionados", "/solicitacoes/*/alteracoes").hasRole("ADMIN")
                .requestMatchers(HttpMethod.PATCH, "/anexos/*/momento").hasRole("ADMIN")
                // equipe da prefeitura (administradores)
                .requestMatchers(HttpMethod.GET, "/solicitacoes", "/solicitacoes/status/*", "/solicitacoes/problema/*", "/problemas/*/solicitacoes").hasRole("ADMIN")
                .requestMatchers(HttpMethod.PATCH, "/solicitacoes/*/status").hasRole("ADMIN")
                .requestMatchers(HttpMethod.GET, "/pessoas").hasRole("ADMIN")
                .requestMatchers(HttpMethod.PATCH, "/pessoas/*/bloqueio").hasRole("ADMIN")
                .requestMatchers(HttpMethod.GET, "/bairros", "/bairros/**", "/secretarias", "/secretarias/**").authenticated()
                .requestMatchers("/bairros", "/bairros/**", "/secretarias", "/secretarias/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.GET, "/equipamentos", "/equipamentos/**", "/obras", "/obras/**", "/arquivos/*").authenticated()
                .requestMatchers("/equipamentos", "/equipamentos/**", "/obras", "/obras/**").hasRole("ADMIN")
                // avisos e catalogo de servicos: leitura para qualquer conta logada (o service filtra o que o morador pode ver); gestao so ADMIN
                .requestMatchers(HttpMethod.GET, "/avisos", "/avisos/**", "/servicos-publicos", "/servicos-publicos/**").authenticated()
                .requestMatchers("/avisos", "/avisos/**", "/servicos-publicos", "/servicos-publicos/**").hasRole("ADMIN")
                // fiscalizacoes e documentos: modulos so da equipe (nenhum GET aberto a moradores)
                .requestMatchers("/fiscalizacoes", "/fiscalizacoes/**", "/documentos", "/documentos/**").hasRole("ADMIN")
                // programacao de servicos: leitura para conta logada (o service esconde o interno do morador); gestao so ADMIN
                .requestMatchers(HttpMethod.GET, "/programacao", "/programacao/**").authenticated()
                .requestMatchers("/programacao", "/programacao/**").hasRole("ADMIN")
                // infraestrutura, intervencoes e materiais: modulos so da equipe (nenhum GET aberto a moradores)
                .requestMatchers("/infraestruturas", "/infraestruturas/**", "/intervencoes/**", "/materiais", "/materiais/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.PATCH, "/solicitacoes/*/infraestrutura").hasRole("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/arquivos/*").hasRole("ADMIN")
                .requestMatchers(HttpMethod.GET, "/equipes/minha/solicitacoes").hasRole("FUNCIONARIO")
                .requestMatchers("/equipes", "/equipes/**").hasRole("ADMIN")
                .requestMatchers("/funcionarios", "/funcionarios/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.PATCH, "/solicitacoes/*/equipe").hasRole("ADMIN")
                .requestMatchers("/avaliacoes/**").hasRole("ADMIN")
                .requestMatchers("/dashboard/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.POST, "/problemas").hasRole("ADMIN")
                .requestMatchers(HttpMethod.PUT, "/problemas/*").hasRole("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/problemas/*").hasRole("ADMIN")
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

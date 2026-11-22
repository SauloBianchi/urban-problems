
package com.projeto.problemasurbanos.security;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.projeto.problemasurbanos.entity.Pessoa;
import com.projeto.problemasurbanos.repository.PessoaRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.io.IOException;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Component
public class OAuth2LoginSuccessHandler implements AuthenticationSuccessHandler {

    public static final String ATTR_PENDENTE = "OAUTH_PENDENTE";

    private final PessoaRepository pessoaRepository;
    private final Papeis papeis;
    // Opcional: o bean so existe quando ha credenciais OAuth configuradas (ClientRegistrationRepository)
    private final ObjectProvider<OAuth2AuthorizedClientService> authorizedClientService;
    private final RestClient restClient;
    private final SecurityContextRepository contextRepository =
            new HttpSessionSecurityContextRepository();

    public OAuth2LoginSuccessHandler(
            PessoaRepository pessoaRepository,
            Papeis papeis,
            ObjectProvider<OAuth2AuthorizedClientService> authorizedClientService,
            RestClient.Builder restClientBuilder) {
        this.pessoaRepository = pessoaRepository;
        this.papeis = papeis;
        this.authorizedClientService = authorizedClientService;
        this.restClient = restClientBuilder
                .baseUrl("https://api.github.com")
                .build();
    }

    @Override
    public void onAuthenticationSuccess(
            HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication) throws IOException {

        OAuth2User usuario = (OAuth2User) authentication.getPrincipal();

        String email = usuario.getAttribute("email");
        String nome = usuario.getAttribute("name");

        if (nome == null || nome.isBlank()) {
            nome = usuario.getAttribute("login");
        }

        // O Google informa email_verified; o GitHub exige consulta separada.
        if (authentication instanceof OAuth2AuthenticationToken oauthToken
                && "github".equalsIgnoreCase(
                        oauthToken.getAuthorizedClientRegistrationId())) {

            email = buscarEmailVerificado(oauthToken);
        } else {
            Boolean verificado = usuario.getAttribute("email_verified");

            if (Boolean.FALSE.equals(verificado)) {
                email = null;
            }
        }

        if (email == null || email.isBlank()) {
            encerrar(request);
            response.sendRedirect("/login.html?erro=email");
            return;
        }

        email = email.trim().toLowerCase(java.util.Locale.ROOT);

        Optional<Pessoa> pessoa = pessoaRepository.findByEmail(email);

        if (pessoa.isEmpty()) {
            SecurityContextHolder.clearContext();

            HttpSession sessao = request.getSession(true);
            sessao.removeAttribute(
                    HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY);

            sessao.setAttribute(
                    ATTR_PENDENTE,
                    new OAuthPendente(email, nome == null ? "" : nome));

            response.sendRedirect("/cadastro.html?oauth=1");
            return;
        }

        SecurityContext contexto = SecurityContextHolder.createEmptyContext();

        contexto.setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(
                        pessoa.get().getEmail(),
                        null,
                        papeis.autoridadesDe(pessoa.get().getEmail())));

        SecurityContextHolder.setContext(contexto);
        contextRepository.saveContext(contexto, request, response);

        response.sendRedirect("/minhas-solicitacoes.html");
    }

    private String buscarEmailVerificado(OAuth2AuthenticationToken oauthToken) {
        OAuth2AuthorizedClientService servico = authorizedClientService.getIfAvailable();
        if (servico == null) {
            return null; // sem login social configurado nao ha token de GitHub para consultar
        }
        OAuth2AuthorizedClient cliente =
                servico.loadAuthorizedClient(
                        oauthToken.getAuthorizedClientRegistrationId(),
                        oauthToken.getName());

        if (cliente == null || cliente.getAccessToken() == null) {
            return null;
        }

        try {
            List<EmailGitHub> emails = restClient.get()
                    .uri("/user/emails")
                    .header(
                            HttpHeaders.AUTHORIZATION,
                            "Bearer " + cliente.getAccessToken().getTokenValue())
                    .header(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                    .retrieve()
                    .body(new ParameterizedTypeReference<List<EmailGitHub>>() {});

            if (emails == null) {
                return null;
            }

            return emails.stream()
                    .filter(e -> e.verified() && e.email() != null
                            && !e.email().isBlank())
                    .sorted(Comparator.comparing(
                            EmailGitHub::primary,
                            Comparator.reverseOrder()))
                    .map(EmailGitHub::email)
                    .findFirst()
                    .orElse(null);

        } catch (RestClientException e) {
            // Falha na API não deve permitir cadastro sem verificar o e-mail.
            return null;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record EmailGitHub(
            String email,
            boolean primary,
            boolean verified) {
    }

    private void encerrar(HttpServletRequest request) {
        SecurityContextHolder.clearContext();

        HttpSession sessao = request.getSession(false);
        if (sessao != null) {
            sessao.invalidate();
        }
    }
}

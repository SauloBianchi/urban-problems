package com.projeto.problemasurbanos.security;

import com.projeto.problemasurbanos.entity.Pessoa;
import com.projeto.problemasurbanos.repository.PessoaRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;

/**
 * Depois do login no Google/GitHub: se o e-mail ja tem cadastro, entra na conta;
 * se nao tem, manda para o cadastro (CPF e telefone sao obrigatorios), sem exigir senha.
 * O app autenticador (2FA) nao e pedido aqui: quem faz a verificacao em duas etapas e o provedor.
 */
@Component
public class OAuth2LoginSuccessHandler implements AuthenticationSuccessHandler {

    public static final String ATTR_PENDENTE = "OAUTH_PENDENTE";

    private final PessoaRepository pessoaRepository;
    private final Papeis papeis;
    private final SecurityContextRepository contextRepository = new HttpSessionSecurityContextRepository();

    public OAuth2LoginSuccessHandler(PessoaRepository pessoaRepository, Papeis papeis) {
        this.pessoaRepository = pessoaRepository;
        this.papeis = papeis;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException {
        OAuth2User usuario = (OAuth2User) authentication.getPrincipal();
        String email = usuario.getAttribute("email");
        Boolean verificado = usuario.getAttribute("email_verified"); // Google informa; GitHub nao
        String nome = usuario.getAttribute("name");
        if (nome == null) {
            nome = usuario.getAttribute("login"); // GitHub sem nome publico
        }

        // sem e-mail (ex: GitHub com e-mail privado) ou e-mail nao verificado: nao da para identificar a conta
        if (email == null || Boolean.FALSE.equals(verificado)) {
            encerrar(request);
            response.sendRedirect("/login.html?erro=email");
            return;
        }

        Optional<Pessoa> pessoa = pessoaRepository.findByEmail(email.toLowerCase());
        if (pessoa.isEmpty()) {
            // Sem cadastro ainda: nao fica logado. Guarda o e-mail verificado na sessao e leva para completar o cadastro
            SecurityContextHolder.clearContext();
            HttpSession sessao = request.getSession(true);
            sessao.removeAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY);
            sessao.setAttribute(ATTR_PENDENTE, new OAuthPendente(email.toLowerCase(), nome == null ? "" : nome));
            response.sendRedirect("/cadastro.html?oauth=1");
            return;
        }

        // Troca a autenticacao do provedor pela do app (principal = e-mail), igual ao login por senha
        SecurityContext contexto = SecurityContextHolder.createEmptyContext();
        contexto.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                pessoa.get().getEmail(), null, papeis.autoridadesDe(pessoa.get().getEmail())));
        SecurityContextHolder.setContext(contexto);
        contextRepository.saveContext(contexto, request, response);
        response.sendRedirect("/minhas-solicitacoes.html");
    }

    private void encerrar(HttpServletRequest request) {
        SecurityContextHolder.clearContext();
        HttpSession sessao = request.getSession(false);
        if (sessao != null) {
            sessao.invalidate();
        }
    }

    private String url(String valor) {
        return URLEncoder.encode(valor, StandardCharsets.UTF_8);
    }
}

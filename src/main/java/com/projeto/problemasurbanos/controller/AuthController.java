package com.projeto.problemasurbanos.controller;

import com.projeto.problemasurbanos.dto.CodigoRequest;
import com.projeto.problemasurbanos.dto.LoginRequest;
import com.projeto.problemasurbanos.dto.OAuthCadastroRequest;
import com.projeto.problemasurbanos.dto.PessoaResponseDTO;
import com.projeto.problemasurbanos.dto.SenhaRequest;
import com.projeto.problemasurbanos.entity.Pessoa;
import com.projeto.problemasurbanos.exception.AuthenticationFailedException;
import com.projeto.problemasurbanos.security.OAuth2LoginSuccessHandler;
import com.projeto.problemasurbanos.security.OAuthPendente;
import com.projeto.problemasurbanos.security.Papeis;
import com.projeto.problemasurbanos.service.AuthService;
import com.projeto.problemasurbanos.service.AuthService.Desafio;
import com.projeto.problemasurbanos.service.PessoaService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Camada HTTP da autenticacao: le o pedido, guarda/le o desafio do 2FA na sessao e abre a sessao de login.
 * As regras (senha, tentativas, codigos, 2FA) ficam no AuthService.
 */
@RestController
@RequestMapping("/auth")
public class AuthController {

    private static final String DESAFIO_LOGIN = "DESAFIO_2FA_LOGIN";
    private static final String DESAFIO_ATIVACAO = "DESAFIO_2FA_ATIVACAO";

    private final AuthService auth;
    private final PessoaService pessoaService;
    private final Papeis papeis;
    private final SecurityContextRepository contextRepository = new HttpSessionSecurityContextRepository();

    public AuthController(AuthService auth, PessoaService pessoaService, Papeis papeis) {
        this.auth = auth;
        this.pessoaService = pessoaService;
        this.papeis = papeis;
    }

    // ---------------- Disponibilidade (cadastro e login) ----------------

    @GetMapping("/disponibilidade")
    public Map<String, Object> disponibilidade(@RequestParam String campo, @RequestParam String valor, HttpServletRequest request) {
        return Map.of("disponivel", auth.disponivel(campo, valor, request.getRemoteAddr()));
    }

    // ---------------- Login (etapa 1: senha) ----------------

    @PostMapping("/login")
    public Map<String, Object> login(@Valid @RequestBody LoginRequest req,
                                     HttpServletRequest request, HttpServletResponse response) {
        String ip = request.getRemoteAddr();
        Pessoa pessoa = auth.validarSenha(req.email(), req.senha(), ip);

        if (pessoa.isDoisFatoresAtivo()) {
            Desafio desafio = auth.novoDesafio(pessoa);
            boolean enviado = auth.emitirCodigo(desafio, pessoa, "Código de acesso");
            request.getSession(true).setAttribute(DESAFIO_LOGIN, desafio);
            return auth.respostaEnvio(true, pessoa, enviado);
        }

        auth.zerarFalhas(pessoa, ip);
        autenticar(pessoa, request, response);
        return Map.of("requer2fa", false, "pessoa", auth.dto(pessoa));
    }

    // ---------------- Login (etapa 2: codigo recebido por e-mail) ----------------

    @PostMapping("/2fa/verify")
    public Map<String, Object> verificar(@Valid @RequestBody CodigoRequest req,
                                         HttpServletRequest request, HttpServletResponse response) {
        HttpSession sessao = request.getSession(false);
        Desafio desafio = desafioLoginValido(sessao);
        Pessoa pessoa = auth.confirmarCodigoLogin(desafio, req.codigo(), request.getRemoteAddr());

        sessao.removeAttribute(DESAFIO_LOGIN);
        autenticar(pessoa, request, response);
        return Map.of("requer2fa", false, "pessoa", auth.dto(pessoa));
    }

    @PostMapping("/2fa/reenviar")
    public Map<String, Object> reenviar(HttpServletRequest request) {
        Desafio desafio = desafioLoginValido(request.getSession(false));
        Pessoa pessoa = auth.pessoaDoDesafio(desafio);
        boolean enviado = auth.emitirCodigo(desafio, pessoa, "Código de acesso");
        return auth.respostaEnvio(true, pessoa, enviado);
    }

    // ---------------- Sessao ----------------

    @GetMapping("/me")
    public PessoaResponseDTO me(Authentication authentication) {
        return auth.dto(auth.pessoaLogada(authentication.getName()));
    }

    @PostMapping("/logout")
    public Map<String, Object> logout(HttpServletRequest request) {
        HttpSession sessao = request.getSession(false);
        if (sessao != null) {
            sessao.invalidate();
        }
        SecurityContextHolder.clearContext();
        return Map.of("ok", true);
    }

    @GetMapping("/config")
    public Map<String, Boolean> config() {
        return auth.provedoresSociais();
    }

    // ---------------- Cadastro com Google/GitHub ----------------

    // O front consulta se ha um login social aguardando o cadastro (e pega nome/e-mail verificados)
    @GetMapping("/oauth/pendente")
    public Map<String, Object> oauthPendente(HttpServletRequest request) {
        OAuthPendente pendente = pendenteDaSessao(request);
        if (pendente == null) {
            return Map.of("pendente", false);
        }
        return Map.of("pendente", true, "email", pendente.email(), "nome", pendente.nome());
    }

    // Conclui o cadastro de quem veio do provedor (CPF e telefone) e ja deixa a pessoa logada
    @PostMapping("/oauth/cadastro")
    public Map<String, Object> oauthCadastro(@Valid @RequestBody OAuthCadastroRequest req,
                                             HttpServletRequest request, HttpServletResponse response) {
        OAuthPendente pendente = pendenteDaSessao(request);
        if (pendente == null) {
            throw new AuthenticationFailedException("Sessao do login social expirada. Clique novamente em Google ou GitHub.");
        }
        Pessoa pessoa = pessoaService.cadastrarViaOAuth(pendente.email(), req.nome(), req.cpf(), req.telefone());
        autenticar(pessoa, request, response); // troca de sessao: o atributo pendente some
        return Map.of("pessoa", auth.dto(pessoa));
    }

    // ---------------- Ativar/desativar o 2FA (usuario logado) ----------------

    // 1) envia um codigo para o e-mail da conta
    @PostMapping("/2fa/ativar/enviar")
    public Map<String, Object> enviarCodigoAtivacao(Authentication authentication, HttpServletRequest request) {
        Pessoa pessoa = auth.exigirSemDoisFatores(authentication.getName());
        HttpSession sessao = request.getSession(true);
        Desafio desafio = auth.reaproveitarOuCriar((Desafio) sessao.getAttribute(DESAFIO_ATIVACAO), pessoa);
        boolean enviado = auth.emitirCodigo(desafio, pessoa, "Confirme a verificação em duas etapas");
        sessao.setAttribute(DESAFIO_ATIVACAO, desafio);
        return auth.respostaEnvio(false, pessoa, enviado);
    }

    // 2) confirma o codigo recebido; so entao o 2FA passa a valer
    @PostMapping("/2fa/ativar")
    public PessoaResponseDTO ativar(@Valid @RequestBody CodigoRequest req, Authentication authentication,
                                    HttpServletRequest request) {
        HttpSession sessao = request.getSession(false);
        Desafio desafio = sessao == null ? null : (Desafio) sessao.getAttribute(DESAFIO_ATIVACAO);
        PessoaResponseDTO resposta = auth.ativarDoisFatores(authentication.getName(), desafio, req.codigo());
        sessao.removeAttribute(DESAFIO_ATIVACAO); // so chega aqui se havia desafio (e portanto sessao)
        return resposta;
    }

    // Desativar exige a senha da conta
    @PostMapping("/2fa/desativar")
    public PessoaResponseDTO desativar(@Valid @RequestBody SenhaRequest req, Authentication authentication) {
        return auth.desativarDoisFatores(authentication.getName(), req.senha());
    }

    // ---------------- auxiliares de sessao ----------------

    private Desafio desafioLoginValido(HttpSession sessao) {
        Desafio desafio = sessao == null ? null : (Desafio) sessao.getAttribute(DESAFIO_LOGIN);
        if (desafio == null || auth.desafioExpirado(desafio)) {
            if (sessao != null) sessao.removeAttribute(DESAFIO_LOGIN);
            throw new AuthenticationFailedException("Sessao de login expirada. Entre novamente com e-mail e senha.");
        }
        return desafio;
    }

    private OAuthPendente pendenteDaSessao(HttpServletRequest request) {
        HttpSession sessao = request.getSession(false);
        return sessao == null ? null : (OAuthPendente) sessao.getAttribute(OAuth2LoginSuccessHandler.ATTR_PENDENTE);
    }

    private void autenticar(Pessoa pessoa, HttpServletRequest request, HttpServletResponse response) {
        request.getSession(true);
        request.changeSessionId(); // evita fixacao de sessao
        SecurityContext contexto = SecurityContextHolder.createEmptyContext();
        contexto.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                pessoa.getEmail(), null, papeis.autoridadesDe(pessoa.getEmail())));
        SecurityContextHolder.setContext(contexto);
        contextRepository.saveContext(contexto, request, response);
    }
}

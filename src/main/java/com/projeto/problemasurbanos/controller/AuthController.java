package com.projeto.problemasurbanos.controller;

import com.projeto.problemasurbanos.dto.PessoaResponseDTO;
import com.projeto.problemasurbanos.entity.Pessoa;
import com.projeto.problemasurbanos.exception.AuthenticationFailedException;
import com.projeto.problemasurbanos.exception.BusinessException;
import com.projeto.problemasurbanos.repository.PessoaRepository;
import com.projeto.problemasurbanos.security.CodigoEmailService;
import com.projeto.problemasurbanos.security.OAuth2LoginSuccessHandler;
import com.projeto.problemasurbanos.security.OAuthPendente;
import com.projeto.problemasurbanos.security.Papeis;
import com.projeto.problemasurbanos.service.PessoaService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.*;

import java.io.Serializable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private static final String DESAFIO_LOGIN = "DESAFIO_2FA_LOGIN";
    private static final String DESAFIO_ATIVACAO = "DESAFIO_2FA_ATIVACAO";

    private static final long CODIGO_VALIDADE_MS = 10 * 60 * 1000;   // cada codigo vale 10 min
    private static final long DESAFIO_VALIDADE_MS = 30 * 60 * 1000;  // a etapa 2 do login vale 30 min
    private static final long REENVIO_ESPERA_MS = 30 * 1000;         // espera entre envios
    private static final int MAX_ENVIOS = 5;                         // envios por desafio
    private static final int MAX_TENTATIVAS_POR_CODIGO = 5;

    private static final int MAX_FALHAS_LOGIN = 5;
    private static final long BLOQUEIO_MS = 5 * 60 * 1000;

    private final PessoaRepository pessoaRepository;
    private final PasswordEncoder passwordEncoder;
    private final CodigoEmailService codigos;
    private final PessoaService pessoaService;
    private final Papeis papeis;
    private final ObjectProvider<ClientRegistrationRepository> clientes;
    private final SecurityContextRepository contextRepository = new HttpSessionSecurityContextRepository();

    // e-mail -> {falhas, bloqueado ate}; conta senha errada e codigo errado. Em memoria (zera ao reiniciar).
    private final Map<String, long[]> falhas = new ConcurrentHashMap<>();

    public AuthController(PessoaRepository pessoaRepository, PasswordEncoder passwordEncoder,
                          CodigoEmailService codigos, PessoaService pessoaService, Papeis papeis,
                          ObjectProvider<ClientRegistrationRepository> clientes) {
        this.pessoaRepository = pessoaRepository;
        this.passwordEncoder = passwordEncoder;
        this.codigos = codigos;
        this.pessoaService = pessoaService;
        this.papeis = papeis;
        this.clientes = clientes;
    }

    public record LoginRequest(@NotBlank(message = "O e-mail e obrigatorio") String email,
                               @NotBlank(message = "A senha e obrigatoria") String senha) {}

    public record CodigoRequest(@NotBlank(message = "O codigo e obrigatorio") String codigo) {}

    public record OAuthCadastroRequest(
            @NotBlank(message = "O nome e obrigatorio")
            @Size(min = 3, max = 120, message = "O nome deve ter entre 3 e 120 caracteres") String nome,
            @NotBlank(message = "O CPF e obrigatorio")
            @Pattern(regexp = "^\\d{3}\\.?\\d{3}\\.?\\d{3}-?\\d{2}$", message = "CPF invalido. Use o formato 000.000.000-00 ou apenas 11 digitos") String cpf,
            @NotBlank(message = "O telefone e obrigatorio")
            @Pattern(regexp = "^\\(?\\d{2}\\)?\\s?\\d{4,5}-?\\d{4}$", message = "Telefone invalido. Use o formato (00) 00000-0000") String telefone) {}

    public record SenhaRequest(@NotBlank(message = "A senha e obrigatoria") String senha) {}

    // Codigo pendente de confirmacao, guardado na sessao do servidor (so o hash do codigo)
    public static class Desafio implements Serializable {
        final Long pessoaId;
        final long criadoEm = System.currentTimeMillis();
        String hash;
        long expiraEm;
        long ultimoEnvio;
        int envios;
        int tentativas;

        Desafio(Long pessoaId) { this.pessoaId = pessoaId; }
    }

    // ---------------- Disponibilidade (cadastro e login) ----------------

    private final Map<String, long[]> consultas = new ConcurrentHashMap<>(); // ip -> {consultas, inicio da janela}

    // Usado pelos selos "disponivel/indisponivel" dos formularios. Limitado por IP (reduz varredura de e-mails/CPFs).
    @GetMapping("/disponibilidade")
    public Map<String, Object> disponibilidade(@RequestParam String campo, @RequestParam String valor, HttpServletRequest request) {
        long agora = System.currentTimeMillis();
        long[] janela = consultas.compute(request.getRemoteAddr(),
                (ip, v) -> (v == null || agora - v[1] > 60_000) ? new long[]{1, agora} : new long[]{v[0] + 1, v[1]});
        if (janela[0] > 120) {
            throw new BusinessException("Muitas consultas. Aguarde um minuto.");
        }
        boolean existe = switch (campo) {
            case "email" -> pessoaRepository.existsByEmail(valor.trim().toLowerCase());
            case "cpf" -> pessoaRepository.existsByCpf(valor.replaceAll("\\D", ""));
            default -> throw new BusinessException("Campo invalido.");
        };
        return Map.of("disponivel", !existe);
    }

    // ---------------- Login (etapa 1: senha) ----------------

    @PostMapping("/login")
    public Map<String, Object> login(@Valid @RequestBody LoginRequest req,
                                     HttpServletRequest request, HttpServletResponse response) {
        String chave = req.email().trim().toLowerCase();
        verificarBloqueio(chave);

        Pessoa pessoa = pessoaRepository.findByEmail(chave).orElse(null); // e-mails sao guardados em minusculas
        // mesma mensagem para e-mail inexistente, conta sem senha (so login social) ou senha errada
        if (pessoa == null || pessoa.getSenhaHash() == null
                || !passwordEncoder.matches(req.senha(), pessoa.getSenhaHash())) {
            registrarFalha(chave);
            throw new AuthenticationFailedException("E-mail ou senha invalidos.");
        }

        if (pessoa.isDoisFatoresAtivo()) {
            // As falhas so zeram depois da etapa 2; senao daria para tentar codigos sem limite refazendo o login
            Desafio desafio = new Desafio(pessoa.getId());
            boolean enviado = emitirCodigo(desafio, pessoa, "Código de acesso");
            request.getSession(true).setAttribute(DESAFIO_LOGIN, desafio);
            return respostaEnvio(true, pessoa, enviado);
        }

        falhas.remove(chave);
        autenticar(pessoa, request, response);
        return Map.of("requer2fa", false, "pessoa", dto(pessoa));
    }

    // ---------------- Login (etapa 2: codigo recebido por e-mail) ----------------

    @PostMapping("/2fa/verify")
    public Map<String, Object> verificar(@Valid @RequestBody CodigoRequest req,
                                         HttpServletRequest request, HttpServletResponse response) {
        HttpSession sessao = request.getSession(false);
        Desafio desafio = desafioLoginValido(sessao);
        Pessoa pessoa = pessoaRepository.findById(desafio.pessoaId)
                .orElseThrow(() -> new AuthenticationFailedException("Sessao de login invalida."));
        String chave = pessoa.getEmail().toLowerCase();
        verificarBloqueio(chave);

        String problema = problemaCodigo(desafio, req.codigo().trim());
        if (problema != null) {
            registrarFalha(chave);
            throw new AuthenticationFailedException(problema);
        }

        sessao.removeAttribute(DESAFIO_LOGIN);
        falhas.remove(chave);
        autenticar(pessoa, request, response);
        return Map.of("requer2fa", false, "pessoa", dto(pessoa));
    }

    @PostMapping("/2fa/reenviar")
    public Map<String, Object> reenviar(HttpServletRequest request) {
        HttpSession sessao = request.getSession(false);
        Desafio desafio = desafioLoginValido(sessao);
        Pessoa pessoa = pessoaRepository.findById(desafio.pessoaId)
                .orElseThrow(() -> new AuthenticationFailedException("Sessao de login invalida."));
        boolean enviado = emitirCodigo(desafio, pessoa, "Código de acesso");
        return respostaEnvio(true, pessoa, enviado);
    }

    // ---------------- Sessao ----------------

    @GetMapping("/me")
    public PessoaResponseDTO me(Authentication authentication) {
        return dto(pessoaLogada(authentication));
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

    // Quais botoes de login social o front pode mostrar (so os que tem credenciais configuradas)
    @GetMapping("/config")
    public Map<String, Boolean> config() {
        Map<String, Boolean> provedores = new HashMap<>();
        provedores.put("google", false);
        provedores.put("github", false);
        ClientRegistrationRepository repo = clientes.getIfAvailable();
        if (repo instanceof Iterable<?> registros) {
            for (Object r : registros) {
                if (r instanceof ClientRegistration cr) {
                    provedores.put(cr.getRegistrationId(), true);
                }
            }
        }
        return provedores;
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
        return Map.of("pessoa", dto(pessoa));
    }

    private OAuthPendente pendenteDaSessao(HttpServletRequest request) {
        HttpSession sessao = request.getSession(false);
        return sessao == null ? null : (OAuthPendente) sessao.getAttribute(OAuth2LoginSuccessHandler.ATTR_PENDENTE);
    }

    // ---------------- Ativar/desativar o 2FA (usuario logado) ----------------

    // 1) envia um codigo para o e-mail da conta
    @PostMapping("/2fa/ativar/enviar")
    public Map<String, Object> enviarCodigoAtivacao(Authentication authentication, HttpServletRequest request) {
        Pessoa pessoa = pessoaLogada(authentication);
        if (pessoa.isDoisFatoresAtivo()) {
            throw new BusinessException("A verificacao em duas etapas ja esta ativa.");
        }
        HttpSession sessao = request.getSession(true);
        Desafio desafio = (Desafio) sessao.getAttribute(DESAFIO_ATIVACAO);
        if (desafio == null || !desafio.pessoaId.equals(pessoa.getId())
                || System.currentTimeMillis() - desafio.criadoEm > DESAFIO_VALIDADE_MS) {
            desafio = new Desafio(pessoa.getId());
        }
        boolean enviado = emitirCodigo(desafio, pessoa, "Confirme a verificação em duas etapas");
        sessao.setAttribute(DESAFIO_ATIVACAO, desafio);
        return respostaEnvio(false, pessoa, enviado);
    }

    // 2) confirma o codigo recebido; so entao o 2FA passa a valer
    @PostMapping("/2fa/ativar")
    public PessoaResponseDTO ativar(@Valid @RequestBody CodigoRequest req, Authentication authentication,
                                    HttpServletRequest request) {
        Pessoa pessoa = pessoaLogada(authentication);
        HttpSession sessao = request.getSession(false);
        Desafio desafio = sessao == null ? null : (Desafio) sessao.getAttribute(DESAFIO_ATIVACAO);
        if (desafio == null || !desafio.pessoaId.equals(pessoa.getId())) {
            throw new BusinessException("Peca o envio do codigo antes de confirmar.");
        }
        String problema = problemaCodigo(desafio, req.codigo().trim());
        if (problema != null) {
            throw new BusinessException(problema);
        }
        sessao.removeAttribute(DESAFIO_ATIVACAO);
        pessoa.setDoisFatoresAtivo(true);
        return dto(pessoaRepository.save(pessoa));
    }

    // Desativar exige a senha da conta
    @PostMapping("/2fa/desativar")
    public PessoaResponseDTO desativar(@Valid @RequestBody SenhaRequest req, Authentication authentication) {
        Pessoa pessoa = pessoaLogada(authentication);
        if (!pessoa.isDoisFatoresAtivo()) {
            throw new BusinessException("A verificacao em duas etapas nao esta ativa.");
        }
        if (pessoa.getSenhaHash() != null && !passwordEncoder.matches(req.senha(), pessoa.getSenhaHash())) {
            throw new BusinessException("Senha incorreta.");
        }
        pessoa.setDoisFatoresAtivo(false);
        return dto(pessoaRepository.save(pessoa));
    }

    // ---------------- auxiliares ----------------

    private Desafio desafioLoginValido(HttpSession sessao) {
        Desafio desafio = sessao == null ? null : (Desafio) sessao.getAttribute(DESAFIO_LOGIN);
        if (desafio == null || System.currentTimeMillis() - desafio.criadoEm > DESAFIO_VALIDADE_MS) {
            if (sessao != null) sessao.removeAttribute(DESAFIO_LOGIN);
            throw new AuthenticationFailedException("Sessao de login expirada. Entre novamente com e-mail e senha.");
        }
        return desafio;
    }

    // Gera um codigo novo, envia por e-mail e guarda so o hash. Respeita espera entre envios e limite de envios.
    private boolean emitirCodigo(Desafio desafio, Pessoa pessoa, String assunto) {
        long agora = System.currentTimeMillis();
        if (desafio.envios > 0 && agora - desafio.ultimoEnvio < REENVIO_ESPERA_MS) {
            throw new BusinessException("Aguarde alguns segundos para pedir um novo codigo.");
        }
        if (desafio.envios >= MAX_ENVIOS) {
            throw new BusinessException("Limite de envios atingido. Volte ao login e tente novamente mais tarde.");
        }
        String codigo = codigos.gerarCodigo();
        boolean enviado = codigos.enviar(pessoa.getEmail(), pessoa.getNome(), codigo, assunto);
        desafio.hash = codigos.hash(codigo);
        desafio.expiraEm = agora + CODIGO_VALIDADE_MS;
        desafio.ultimoEnvio = agora;
        desafio.envios++;
        desafio.tentativas = 0;
        return enviado;
    }

    // null = codigo correto (e consumido); senao, a mensagem do problema
    private String problemaCodigo(Desafio desafio, String codigo) {
        if (desafio.hash == null) return "Solicite o envio de um codigo.";
        if (System.currentTimeMillis() > desafio.expiraEm) return "Codigo expirado. Peca um novo codigo.";
        if (desafio.tentativas >= MAX_TENTATIVAS_POR_CODIGO) return "Muitas tentativas incorretas. Peca um novo codigo.";
        if (!codigos.confere(codigo, desafio.hash)) {
            desafio.tentativas++;
            return "Codigo invalido.";
        }
        desafio.hash = null; // uso unico
        return null;
    }

    private Map<String, Object> respostaEnvio(boolean requer2fa, Pessoa pessoa, boolean enviado) {
        return Map.of("requer2fa", requer2fa, "emailMascarado", mascarar(pessoa.getEmail()), "emailEnviado", enviado);
    }

    private String mascarar(String email) {
        int arroba = email.indexOf('@');
        return arroba <= 1 ? email : email.charAt(0) + "***" + email.substring(arroba);
    }

    private PessoaResponseDTO dto(Pessoa pessoa) {
        PessoaResponseDTO d = new PessoaResponseDTO(pessoa);
        d.setAdmin(papeis.ehAdmin(pessoa.getEmail()));
        return d;
    }

    private Pessoa pessoaLogada(Authentication authentication) {
        return pessoaRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new AuthenticationFailedException("Sessao invalida. Entre novamente."));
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

    private void verificarBloqueio(String chave) {
        long[] f = falhas.get(chave);
        if (f != null && f[0] >= MAX_FALHAS_LOGIN) {
            if (System.currentTimeMillis() < f[1]) {
                throw new AuthenticationFailedException("Muitas tentativas. Tente novamente em alguns minutos.");
            }
            falhas.remove(chave);
        }
    }

    private void registrarFalha(String chave) {
        falhas.compute(chave, (k, f) -> new long[]{(f == null ? 0 : f[0]) + 1, System.currentTimeMillis() + BLOQUEIO_MS});
    }
}

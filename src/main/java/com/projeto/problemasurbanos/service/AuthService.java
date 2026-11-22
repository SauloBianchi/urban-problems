package com.projeto.problemasurbanos.service;

import com.projeto.problemasurbanos.dto.PessoaResponseDTO;
import com.projeto.problemasurbanos.entity.Pessoa;
import com.projeto.problemasurbanos.exception.AuthenticationFailedException;
import com.projeto.problemasurbanos.exception.BusinessException;
import com.projeto.problemasurbanos.repository.PessoaRepository;
import com.projeto.problemasurbanos.security.CodigoEmailService;
import com.projeto.problemasurbanos.security.Papeis;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.stereotype.Service;

import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Regras de autenticacao: conferir senha, limitar tentativas, gerar/validar o codigo da verificacao em
 * duas etapas (2FA) e ligar/desligar o 2FA. O AuthController so cuida de HTTP e de sessao.
 */
@Service
public class AuthService {

    private static final long CODIGO_VALIDADE_MS = 10 * 60 * 1000;   // cada codigo vale 10 min
    private static final long DESAFIO_VALIDADE_MS = 30 * 60 * 1000;  // a etapa 2 do login vale 30 min
    private static final long REENVIO_ESPERA_MS = 30 * 1000;         // espera entre envios
    private static final int MAX_ENVIOS = 5;                         // envios por desafio
    private static final int MAX_TENTATIVAS_POR_CODIGO = 5;

    private static final int MAX_FALHAS_LOGIN = 5;
    private static final int MAX_FALHAS_POR_IP = 100;        // varios e-mails a partir do mesmo IP (credential stuffing)
    private static final long BLOQUEIO_MS = 5 * 60 * 1000;

    private static final int MAX_CONSULTAS_POR_MINUTO = 120;

    private final PessoaRepository pessoaRepository;
    private final PasswordEncoder passwordEncoder;
    private final CodigoEmailService codigos;
    private final Papeis papeis;
    private final ObjectProvider<ClientRegistrationRepository> clientes;

    // "e-mail|ip" -> {falhas, bloqueado ate}; conta senha errada e codigo errado. Em memoria (zera ao reiniciar).
    // A chave inclui o IP para que um estranho nao consiga travar o login de outra pessoa de longe.
    private final Map<String, long[]> falhas = new ConcurrentHashMap<>();
    // ip -> {consultas, inicio da janela}
    private final Map<String, long[]> consultas = new ConcurrentHashMap<>();

    public AuthService(PessoaRepository pessoaRepository, PasswordEncoder passwordEncoder,
                       CodigoEmailService codigos, Papeis papeis,
                       ObjectProvider<ClientRegistrationRepository> clientes) {
        this.pessoaRepository = pessoaRepository;
        this.passwordEncoder = passwordEncoder;
        this.codigos = codigos;
        this.papeis = papeis;
        this.clientes = clientes;
    }

    // Codigo pendente de confirmacao, guardado na sessao do servidor (so o hash do codigo)
    public static class Desafio implements Serializable {
        private static final long serialVersionUID = 1L;
        private final Long pessoaId;
        private final long criadoEm = System.currentTimeMillis();
        private String hash;
        private long expiraEm;
        private long ultimoEnvio;
        private int envios;
        private int tentativas;

        private Desafio(Long pessoaId) { this.pessoaId = pessoaId; }

        public Long getPessoaId() { return pessoaId; }
    }

    // ---------------- Disponibilidade (cadastro e login) ----------------

    // Usado pelos selos "disponivel/indisponivel" dos formularios. Limitado por IP (reduz varredura de e-mails/CPFs).
    public boolean disponivel(String campo, String valor, String ip) {
        long agora = System.currentTimeMillis();
        long[] janela = consultas.compute(ip,
                (chave, v) -> (v == null || agora - v[1] > 60_000) ? new long[]{1, agora} : new long[]{v[0] + 1, v[1]});
        if (janela[0] > MAX_CONSULTAS_POR_MINUTO) {
            throw new BusinessException("Muitas consultas. Aguarde um minuto.");
        }
        boolean existe = switch (campo) {
            case "email" -> pessoaRepository.existsByEmail(valor.trim().toLowerCase());
            case "cpf" -> pessoaRepository.existsByCpf(valor.replaceAll("\\D", ""));
            default -> throw new BusinessException("Campo invalido.");
        };
        return !existe;
    }

    // ---------------- Login (etapa 1: senha) ----------------

    public Pessoa validarSenha(String email, String senha, String ip) {
        String chave = chave(email, ip);
        verificarBloqueio(chave);

        Pessoa pessoa = pessoaRepository.findByEmail(email.trim().toLowerCase()).orElse(null); // e-mails sao guardados em minusculas
        // mesma mensagem para e-mail inexistente, conta sem senha (so login social) ou senha errada
        if (pessoa == null || pessoa.getSenhaHash() == null
                || !passwordEncoder.matches(senha, pessoa.getSenhaHash())) {
            registrarFalha(chave);
            throw new AuthenticationFailedException("E-mail ou senha invalidos.");
        }
        return pessoa;
    }

    // Login concluido sem 2FA: as falhas zeram. Com 2FA elas so zeram depois da etapa 2;
    // senao daria para tentar codigos sem limite refazendo o login.
    public void zerarFalhas(Pessoa pessoa, String ip) {
        falhas.remove(chave(pessoa.getEmail(), ip));
    }

    // ---------------- Login (etapa 2: codigo recebido por e-mail) ----------------

    public Desafio novoDesafio(Pessoa pessoa) {
        return new Desafio(pessoa.getId());
    }

    public boolean desafioExpirado(Desafio desafio) {
        return System.currentTimeMillis() - desafio.criadoEm > DESAFIO_VALIDADE_MS;
    }

    public Pessoa pessoaDoDesafio(Desafio desafio) {
        return pessoaRepository.findById(desafio.pessoaId)
                .orElseThrow(() -> new AuthenticationFailedException("Sessao de login invalida."));
    }

    // Confere o codigo da etapa 2 e devolve a pessoa que pode ser autenticada
    public Pessoa confirmarCodigoLogin(Desafio desafio, String codigo, String ip) {
        Pessoa pessoa = pessoaDoDesafio(desafio);
        String chave = chave(pessoa.getEmail(), ip);
        verificarBloqueio(chave);

        String problema = problemaCodigo(desafio, codigo.trim());
        if (problema != null) {
            registrarFalha(chave);
            throw new AuthenticationFailedException(problema);
        }
        falhas.remove(chave);
        return pessoa;
    }

    // Gera um codigo novo, envia por e-mail e guarda so o hash. Respeita espera entre envios e limite de envios.
    public boolean emitirCodigo(Desafio desafio, Pessoa pessoa, String assunto) {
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

    public Map<String, Object> respostaEnvio(boolean requer2fa, Pessoa pessoa, boolean enviado) {
        return Map.of("requer2fa", requer2fa, "emailMascarado", mascarar(pessoa.getEmail()), "emailEnviado", enviado);
    }

    // ---------------- Ativar/desativar o 2FA (usuario logado) ----------------

    // Devolve a pessoa logada, exigindo que o 2FA ainda esteja desligado
    public Pessoa exigirSemDoisFatores(String emailLogado) {
        Pessoa pessoa = pessoaLogada(emailLogado);
        if (pessoa.isDoisFatoresAtivo()) {
            throw new BusinessException("A verificacao em duas etapas ja esta ativa.");
        }
        return pessoa;
    }

    // Reaproveita o desafio de ativacao da sessao, a menos que seja de outra pessoa ou esteja vencido
    public Desafio reaproveitarOuCriar(Desafio atual, Pessoa pessoa) {
        if (atual == null || !atual.pessoaId.equals(pessoa.getId()) || desafioExpirado(atual)) {
            return novoDesafio(pessoa);
        }
        return atual;
    }

    // Confirma o codigo recebido; so entao o 2FA passa a valer
    public PessoaResponseDTO ativarDoisFatores(String emailLogado, Desafio desafio, String codigo) {
        Pessoa pessoa = pessoaLogada(emailLogado);
        if (desafio == null || !desafio.pessoaId.equals(pessoa.getId())) {
            throw new BusinessException("Peca o envio do codigo antes de confirmar.");
        }
        String problema = problemaCodigo(desafio, codigo.trim());
        if (problema != null) {
            throw new BusinessException(problema);
        }
        pessoa.setDoisFatoresAtivo(true);
        return dto(pessoaRepository.save(pessoa));
    }

    // Desativar exige a senha da conta
    public PessoaResponseDTO desativarDoisFatores(String emailLogado, String senha) {
        Pessoa pessoa = pessoaLogada(emailLogado);
        if (!pessoa.isDoisFatoresAtivo()) {
            throw new BusinessException("A verificacao em duas etapas nao esta ativa.");
        }
        if (pessoa.getSenhaHash() != null && !passwordEncoder.matches(senha, pessoa.getSenhaHash())) {
            throw new BusinessException("Senha incorreta.");
        }
        pessoa.setDoisFatoresAtivo(false);
        return dto(pessoaRepository.save(pessoa));
    }

    // ---------------- Sessao e login social ----------------

    public Pessoa pessoaLogada(String emailLogado) {
        return pessoaRepository.findByEmail(emailLogado)
                .orElseThrow(() -> new AuthenticationFailedException("Sessao invalida. Entre novamente."));
    }

    public PessoaResponseDTO dto(Pessoa pessoa) {
        PessoaResponseDTO d = new PessoaResponseDTO(pessoa);
        d.setAdmin(papeis.ehAdmin(pessoa.getEmail()));
        return d;
    }

    // Quais botoes de login social o front pode mostrar (so os que tem credenciais configuradas)
    public Map<String, Boolean> provedoresSociais() {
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

    // ---------------- limpeza dos contadores em memoria ----------------

    // Sem isso os mapas cresceriam para sempre. Roda a cada 10 minutos.
    @Scheduled(initialDelay = 600_000, fixedDelay = 600_000)
    public void limparContadores() {
        long agora = System.currentTimeMillis();
        falhas.entrySet().removeIf(e -> agora > e.getValue()[1]);
        consultas.entrySet().removeIf(e -> agora - e.getValue()[1] > 60_000);
    }

    // ---------------- auxiliares ----------------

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

    private String mascarar(String email) {
        int arroba = email.indexOf('@');
        return arroba <= 1 ? email : email.charAt(0) + "***" + email.substring(arroba);
    }

    private String chave(String email, String ip) {
        return email.trim().toLowerCase() + "|" + ip;
    }

    private void verificarBloqueio(String chave) {
        verificarLimite(chave, MAX_FALHAS_LOGIN);
        verificarLimite(ipDe(chave), MAX_FALHAS_POR_IP);
    }

    private String ipDe(String chave) {
        return "ip|" + chave.substring(chave.lastIndexOf('|') + 1);
    }

    private void verificarLimite(String chave, int maximo) {
        long[] f = falhas.get(chave);
        if (f != null && f[0] >= maximo) {
            if (System.currentTimeMillis() < f[1]) {
                throw new AuthenticationFailedException("Muitas tentativas. Tente novamente em alguns minutos.");
            }
            falhas.remove(chave);
        }
    }

    private void registrarFalha(String chave) {
        contarFalha(chave);
        contarFalha(ipDe(chave));
    }

    private void contarFalha(String chave) {
        falhas.compute(chave, (k, f) -> new long[]{(f == null ? 0 : f[0]) + 1, System.currentTimeMillis() + BLOQUEIO_MS});
    }
}

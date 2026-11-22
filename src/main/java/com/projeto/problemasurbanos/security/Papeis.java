package com.projeto.problemasurbanos.security;

import com.projeto.problemasurbanos.entity.Pessoa;
import com.projeto.problemasurbanos.repository.PessoaRepository;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Define quem e administrador (equipe da prefeitura): os e-mails de "app.admins" (separados por virgula).
 * Os demais sao municipes (ROLE_USER).
 *
 * Se "app.admins" estiver vazio, NINGUEM vira administrador por padrao. O comportamento antigo (o primeiro
 * cadastro do sistema vira administrador) so vale se "app.admin.primeiro-cadastro=true" for ligado de
 * proposito, e serve apenas para demonstracao local: com ele, quem se cadastrar primeiro numa instalacao
 * acessivel pela rede toma a administracao.
 */
@Component
public class Papeis {

    private static final Logger log = LoggerFactory.getLogger(Papeis.class);

    private final PessoaRepository pessoaRepository;
    private final List<String> admins;
    private final boolean primeiroCadastroViraAdmin;

    // Opcional (nulo se a classe for criada a mao, como em testes unitarios): vinculo com uma equipe concede ROLE_FUNCIONARIO
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private com.projeto.problemasurbanos.repository.FuncionarioRepository funcionarioRepository;

    public Papeis(PessoaRepository pessoaRepository,
                  @Value("${app.admins:}") String admins,
                  @Value("${app.admin.primeiro-cadastro:false}") boolean primeiroCadastroViraAdmin) {
        this.pessoaRepository = pessoaRepository;
        this.admins = Arrays.stream(admins.split(",")).map(String::trim)
                .filter(s -> !s.isEmpty()).map(String::toLowerCase).toList();
        this.primeiroCadastroViraAdmin = primeiroCadastroViraAdmin;
    }

    @PostConstruct
    void avisarConfiguracao() {
        if (!admins.isEmpty()) {
            log.info("Administradores definidos em app.admins: {} e-mail(s). Cadastre essas contas antes de abrir o sistema ao publico: "
                    + "o cadastro por senha nao confirma a posse do e-mail.", admins.size());
        } else if (primeiroCadastroViraAdmin) {
            log.warn("ATENCAO: app.admins vazio e app.admin.primeiro-cadastro=true. O PRIMEIRO cadastro do sistema vira administrador. "
                    + "Use so em demonstracao local; em producao defina app.admins (variavel APP_ADMINS).");
        } else {
            log.warn("Nenhum administrador configurado. Defina app.admins (variavel APP_ADMINS) com o e-mail da equipe; "
                    + "sem isso ninguem acessa as telas da equipe.");
        }
    }

    public boolean ehAdmin(String email) {
        if (!admins.isEmpty()) {
            return admins.contains(email.toLowerCase());
        }
        if (!primeiroCadastroViraAdmin) {
            return false;
        }
        return pessoaRepository.findFirstByOrderByIdAsc()
                .map(p -> p.getEmail().equalsIgnoreCase(email)).orElse(false);
    }

    public List<Pessoa> administradores() {
        if (!admins.isEmpty()) {
            return pessoaRepository.findAll().stream().filter(p -> admins.contains(p.getEmail().toLowerCase())).toList();
        }
        if (!primeiroCadastroViraAdmin) {
            return List.of();
        }
        return pessoaRepository.findFirstByOrderByIdAsc().map(List::of).orElse(List.of());
    }

    public List<GrantedAuthority> autoridadesDe(String email) {
        List<GrantedAuthority> lista = new ArrayList<>();
        lista.add(new SimpleGrantedAuthority("ROLE_USER"));
        if (ehAdmin(email)) {
            lista.add(new SimpleGrantedAuthority("ROLE_ADMIN"));
        }
        // Funcionario: acesso so ao que e da propria equipe, sem poderes administrativos (vale a partir do proximo login)
        if (funcionarioRepository != null && funcionarioRepository.existsByPessoaEmailIgnoreCaseAndAtivoTrue(email)) {
            lista.add(new SimpleGrantedAuthority("ROLE_FUNCIONARIO"));
        }
        return lista;
    }

    public static boolean ehAdmin(Authentication authentication) {
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }
}

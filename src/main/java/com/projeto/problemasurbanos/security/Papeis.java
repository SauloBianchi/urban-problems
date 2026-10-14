package com.projeto.problemasurbanos.security;

import com.projeto.problemasurbanos.entity.Pessoa;
import com.projeto.problemasurbanos.repository.PessoaRepository;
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
 * Se "app.admins" estiver vazio, o PRIMEIRO cadastro do sistema vira administrador (pratico para demonstracao).
 * Os demais sao municipes (ROLE_USER).
 */
@Component
public class Papeis {

    private final PessoaRepository pessoaRepository;
    private final List<String> admins;

    public Papeis(PessoaRepository pessoaRepository, @Value("${app.admins:}") String admins) {
        this.pessoaRepository = pessoaRepository;
        this.admins = Arrays.stream(admins.split(",")).map(String::trim)
                .filter(s -> !s.isEmpty()).map(String::toLowerCase).toList();
    }

    public boolean ehAdmin(String email) {
        if (!admins.isEmpty()) {
            return admins.contains(email.toLowerCase());
        }
        return pessoaRepository.findFirstByOrderByIdAsc()
                .map(p -> p.getEmail().equalsIgnoreCase(email)).orElse(false);
    }

    public List<Pessoa> administradores() {
        if (!admins.isEmpty()) {
            return pessoaRepository.findAll().stream().filter(p -> admins.contains(p.getEmail().toLowerCase())).toList();
        }
        return pessoaRepository.findFirstByOrderByIdAsc().map(List::of).orElse(List.of());
    }

    public List<GrantedAuthority> autoridadesDe(String email) {
        List<GrantedAuthority> lista = new ArrayList<>();
        lista.add(new SimpleGrantedAuthority("ROLE_USER"));
        if (ehAdmin(email)) {
            lista.add(new SimpleGrantedAuthority("ROLE_ADMIN"));
        }
        return lista;
    }

    public static boolean ehAdmin(Authentication authentication) {
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }
}

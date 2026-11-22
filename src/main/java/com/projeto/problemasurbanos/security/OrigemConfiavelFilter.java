package com.projeto.problemasurbanos.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.net.URI;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

/**
 * Defesa contra CSRF para a API (que usa sessao por cookie e tem o token CSRF do Spring desligado):
 * pedidos que ALTERAM dados (POST, PUT, PATCH, DELETE) so passam se vierem do proprio site.
 *
 * - Se o navegador enviou o cabecalho Origin, ele precisa apontar para o mesmo host (ou estar em app.origens-confiaveis).
 * - Sem Origin, usa Sec-Fetch-Site: "cross-site" e "same-site" sao recusados.
 * - Sem nenhum dos dois (cliente que nao e navegador, como Postman ou testes), o pedido passa: sem navegador nao ha
 *   cookie enviado automaticamente por outro site, que e o que o ataque precisa.
 */
public class OrigemConfiavelFilter extends OncePerRequestFilter {

    private static final Set<String> METODOS_SEGUROS = Set.of("GET", "HEAD", "OPTIONS", "TRACE");

    private final List<String> origensExtras;

    public OrigemConfiavelFilter(String origensConfiaveis) {
        this.origensExtras = origensConfiaveis == null ? List.of()
                : Arrays.stream(origensConfiaveis.split(",")).map(String::trim)
                        .filter(s -> !s.isEmpty()).map(String::toLowerCase).toList();
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (METODOS_SEGUROS.contains(request.getMethod()) || origemPermitida(request)) {
            chain.doFilter(request, response);
            return;
        }
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"status\":403,\"erro\":\"Acesso negado\",\"mensagem\":\"Origem da requisicao nao confiavel.\"}");
    }

    private boolean origemPermitida(HttpServletRequest request) {
        String origem = request.getHeader("Origin");
        if (origem == null || origem.isBlank()) {
            String site = request.getHeader("Sec-Fetch-Site");
            return site == null || site.equals("same-origin") || site.equals("none");
        }
        if (origensExtras.contains(origem.toLowerCase())) {
            return true;
        }
        try {
            URI uri = URI.create(origem);
            if (uri.getHost() == null) {
                return false; // inclui o Origin "null"
            }
            String host = request.getHeader("Host");
            String origemHost = uri.getPort() == -1 ? uri.getHost() : uri.getHost() + ":" + uri.getPort();
            return host != null && host.equalsIgnoreCase(origemHost);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}

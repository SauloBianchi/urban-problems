package com.projeto.problemasurbanos.controller;

import com.projeto.problemasurbanos.exception.AuthenticationFailedException;
import com.projeto.problemasurbanos.repository.PessoaRepository;
import com.projeto.problemasurbanos.service.NotificacaoService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/notificacoes")
public class NotificacaoController {

    public record NotificacaoDTO(Long id, String texto, Long solicitacaoId, boolean lida, LocalDateTime data) {}

    private final NotificacaoService notificacaoService;
    private final PessoaRepository pessoaRepository;

    public NotificacaoController(NotificacaoService notificacaoService, PessoaRepository pessoaRepository) {
        this.notificacaoService = notificacaoService;
        this.pessoaRepository = pessoaRepository;
    }

    @GetMapping
    public Map<String, Object> listar(Authentication authentication) {
        Long pessoaId = pessoaId(authentication);
        List<NotificacaoDTO> itens = notificacaoService.recentes(pessoaId).stream()
                .map(n -> new NotificacaoDTO(n.getId(), n.getTexto(), n.getSolicitacaoId(), n.isLida(), n.getData())).toList();
        return Map.of("itens", itens, "naoLidas", notificacaoService.naoLidas(pessoaId));
    }

    @PostMapping("/lidas")
    public Map<String, Object> marcarTodas(Authentication authentication) {
        notificacaoService.marcarTodasLidas(pessoaId(authentication));
        return Map.of("ok", true);
    }

    @PostMapping("/{id}/lida")
    public Map<String, Object> marcarLida(@PathVariable Long id, Authentication authentication) {
        notificacaoService.marcarLida(id, pessoaId(authentication));
        return Map.of("ok", true);
    }

    private Long pessoaId(Authentication authentication) {
        return pessoaRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new AuthenticationFailedException("Sessao invalida. Entre novamente.")).getId();
    }
}

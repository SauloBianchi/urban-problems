package com.projeto.problemasurbanos.controller;

import com.projeto.problemasurbanos.dto.PreferenciaNotificacaoDTO;
import com.projeto.problemasurbanos.service.PreferenciaNotificacaoService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/** O que cada pessoa quer receber como notificacao (sempre as proprias preferencias). */
@RestController
@RequestMapping("/notificacoes/preferencias")
public class PreferenciaNotificacaoController {

    private final PreferenciaNotificacaoService preferenciaService;

    public PreferenciaNotificacaoController(PreferenciaNotificacaoService preferenciaService) {
        this.preferenciaService = preferenciaService;
    }

    @GetMapping
    public PreferenciaNotificacaoDTO obter(Authentication authentication) {
        return preferenciaService.obter(authentication.getName());
    }

    @PutMapping
    public PreferenciaNotificacaoDTO atualizar(@Valid @RequestBody PreferenciaNotificacaoDTO dto, Authentication authentication) {
        return preferenciaService.atualizar(authentication.getName(), dto);
    }
}

package com.projeto.problemasurbanos.controller;

import com.projeto.problemasurbanos.service.SolicitacaoService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

// Dados agregados e anonimos, abertos a qualquer visitante (portal publico)
@RestController
@RequestMapping("/publico")
public class PublicoController {

    private final SolicitacaoService solicitacaoService;

    public PublicoController(SolicitacaoService solicitacaoService) {
        this.solicitacaoService = solicitacaoService;
    }

    @GetMapping("/estatisticas")
    public Map<String, Object> estatisticas() {
        return solicitacaoService.estatisticas();
    }
}

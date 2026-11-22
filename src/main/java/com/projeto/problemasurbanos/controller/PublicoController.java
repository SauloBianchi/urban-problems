package com.projeto.problemasurbanos.controller;

import com.projeto.problemasurbanos.dto.DestaquesPublicosDTO;
import com.projeto.problemasurbanos.service.DestaquesPublicosService;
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
    private final DestaquesPublicosService destaquesService;

    public PublicoController(SolicitacaoService solicitacaoService, DestaquesPublicosService destaquesService) {
        this.solicitacaoService = solicitacaoService;
        this.destaquesService = destaquesService;
    }

    // Indicadores e destaques anonimos para a pagina inicial (so agregados: sem endereco, descricao nem dados de pessoas)
    @GetMapping("/destaques")
    public DestaquesPublicosDTO destaques() {
        return destaquesService.destaques();
    }

    @GetMapping("/estatisticas")
    public Map<String, Object> estatisticas() {
        return solicitacaoService.estatisticas();
    }
}

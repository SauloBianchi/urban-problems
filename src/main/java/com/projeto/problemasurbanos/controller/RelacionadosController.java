package com.projeto.problemasurbanos.controller;

import com.projeto.problemasurbanos.dto.RelacionadosDTO;
import com.projeto.problemasurbanos.service.NavegacaoService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/** Registros ligados a um bairro, obra, secretaria ou ocorrencia. Todas as rotas so da equipe (ver SecurityConfig). */
@RestController
public class RelacionadosController {

    private final NavegacaoService navegacaoService;

    public RelacionadosController(NavegacaoService navegacaoService) {
        this.navegacaoService = navegacaoService;
    }

    @GetMapping("/bairros/{id}/relacionados")
    public RelacionadosDTO bairro(@PathVariable Long id) {
        return navegacaoService.doBairro(id);
    }

    @GetMapping("/obras/{id}/relacionados")
    public RelacionadosDTO obra(@PathVariable Long id) {
        return navegacaoService.daObra(id);
    }

    @GetMapping("/secretarias/{id}/relacionados")
    public RelacionadosDTO secretaria(@PathVariable Long id) {
        return navegacaoService.daSecretaria(id);
    }

    @GetMapping("/solicitacoes/{id}/relacionados")
    public RelacionadosDTO ocorrencia(@PathVariable Long id) {
        return navegacaoService.daOcorrencia(id);
    }
}

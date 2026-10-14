package com.projeto.problemasurbanos.controller;

import com.projeto.problemasurbanos.dto.OcorrenciaComunidadeDTO;
import com.projeto.problemasurbanos.service.ComunidadeService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
public class ComunidadeController {

    private final ComunidadeService comunidadeService;

    public ComunidadeController(ComunidadeService comunidadeService) {
        this.comunidadeService = comunidadeService;
    }

    @GetMapping("/comunidade")
    public List<OcorrenciaComunidadeDTO> listar(Authentication authentication) {
        return comunidadeService.listar(authentication.getName());
    }

    @PostMapping("/solicitacoes/{id}/apoio")
    public Map<String, Object> apoiar(@PathVariable Long id, Authentication authentication) {
        return comunidadeService.alternarApoio(id, authentication.getName());
    }
}

package com.projeto.problemasurbanos.controller;

import com.projeto.problemasurbanos.dto.MeuBairroDTO;
import com.projeto.problemasurbanos.service.MeuBairroService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Panorama de um bairro, so leitura, para qualquer conta logada. Sem bairroId usa o bairro do perfil. */
@RestController
public class MeuBairroController {

    private final MeuBairroService meuBairroService;

    public MeuBairroController(MeuBairroService meuBairroService) {
        this.meuBairroService = meuBairroService;
    }

    @GetMapping("/meu-bairro")
    public MeuBairroDTO consultar(@RequestParam(required = false) Long bairroId, Authentication authentication) {
        return meuBairroService.consultar(authentication.getName(), bairroId);
    }
}

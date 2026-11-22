package com.projeto.problemasurbanos.controller;

import com.projeto.problemasurbanos.dto.AtribuicaoRequestDTO;
import com.projeto.problemasurbanos.dto.SolicitacaoResponseDTO;
import com.projeto.problemasurbanos.service.AtribuicaoService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** Encaminhar uma solicitacao para uma equipe (so ADMIN, ver SecurityConfig). */
@RestController
public class AtribuicaoController {

    private final AtribuicaoService atribuicaoService;

    public AtribuicaoController(AtribuicaoService atribuicaoService) {
        this.atribuicaoService = atribuicaoService;
    }

    @PatchMapping("/solicitacoes/{id}/equipe")
    public SolicitacaoResponseDTO atribuir(@PathVariable Long id, @Valid @RequestBody AtribuicaoRequestDTO dto,
                                           Authentication authentication) {
        return new SolicitacaoResponseDTO(atribuicaoService.atribuir(id, dto, authentication.getName()));
    }
}

package com.projeto.problemasurbanos.controller;

import com.projeto.problemasurbanos.dto.AvaliacaoRequestDTO;
import com.projeto.problemasurbanos.dto.AvaliacaoResponseDTO;
import com.projeto.problemasurbanos.dto.ResumoAvaliacoesDTO;
import com.projeto.problemasurbanos.security.Papeis;
import com.projeto.problemasurbanos.service.AvaliacaoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/** Avaliacao do atendimento: o dono avalia; o resumo de satisfacao e da equipe administrativa (ver SecurityConfig). */
@RestController
public class AvaliacaoController {

    private final AvaliacaoService avaliacaoService;

    public AvaliacaoController(AvaliacaoService avaliacaoService) {
        this.avaliacaoService = avaliacaoService;
    }

    @PostMapping("/solicitacoes/{id}/avaliacao")
    public ResponseEntity<AvaliacaoResponseDTO> avaliar(@PathVariable Long id, @Valid @RequestBody AvaliacaoRequestDTO dto,
                                                        Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new AvaliacaoResponseDTO(avaliacaoService.avaliar(id, dto, authentication.getName())));
    }

    // 200 com a avaliacao, ou 204 quando a solicitacao ainda nao foi avaliada
    @GetMapping("/solicitacoes/{id}/avaliacao")
    public ResponseEntity<AvaliacaoResponseDTO> buscar(@PathVariable Long id, Authentication authentication) {
        return avaliacaoService.buscar(id, authentication.getName(), Papeis.ehAdmin(authentication))
                .map(a -> ResponseEntity.ok(new AvaliacaoResponseDTO(a)))
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @GetMapping("/avaliacoes/resumo")
    public ResumoAvaliacoesDTO resumo() {
        return avaliacaoService.resumo();
    }
}

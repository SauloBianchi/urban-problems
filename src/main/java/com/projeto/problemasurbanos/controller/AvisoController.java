package com.projeto.problemasurbanos.controller;

import com.projeto.problemasurbanos.dto.AvisoRequestDTO;
import com.projeto.problemasurbanos.dto.AvisoResponseDTO;
import com.projeto.problemasurbanos.dto.PaginaDTO;
import com.projeto.problemasurbanos.dto.SituacaoAtivoDTO;
import com.projeto.problemasurbanos.entity.CategoriaAviso;
import com.projeto.problemasurbanos.security.Papeis;
import com.projeto.problemasurbanos.service.AvisoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/** Avisos e interdicoes: leitura para qualquer conta logada (so os vigentes), gestao so da administracao (ver SecurityConfig). */
@RestController
@RequestMapping("/avisos")
public class AvisoController {

    private final AvisoService avisoService;

    public AvisoController(AvisoService avisoService) {
        this.avisoService = avisoService;
    }

    @GetMapping
    public PaginaDTO<AvisoResponseDTO> listar(@RequestParam(required = false) CategoriaAviso categoria,
                                              @RequestParam(required = false) Long bairroId,
                                              @RequestParam(required = false) String busca,
                                              @RequestParam(defaultValue = "false") boolean todos,
                                              @RequestParam(defaultValue = "0") int page,
                                              @RequestParam(defaultValue = "12") int size,
                                              Authentication authentication) {
        return avisoService.listar(Papeis.ehAdmin(authentication), todos, categoria, bairroId, busca, page, size);
    }

    @GetMapping("/{id}")
    public AvisoResponseDTO buscar(@PathVariable Long id, Authentication authentication) {
        return avisoService.buscar(id, Papeis.ehAdmin(authentication));
    }

    @PostMapping
    public ResponseEntity<AvisoResponseDTO> criar(@Valid @RequestBody AvisoRequestDTO dto, Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED).body(avisoService.criar(dto, authentication.getName()));
    }

    @PutMapping("/{id}")
    public AvisoResponseDTO atualizar(@PathVariable Long id, @Valid @RequestBody AvisoRequestDTO dto) {
        return avisoService.atualizar(id, dto);
    }

    // ativo = publicado (false volta o aviso para rascunho)
    @PatchMapping("/{id}/publicacao")
    public AvisoResponseDTO publicar(@PathVariable Long id, @Valid @RequestBody SituacaoAtivoDTO dto) {
        return avisoService.publicar(id, dto.getAtivo());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        avisoService.excluir(id);
        return ResponseEntity.noContent().build();
    }
}

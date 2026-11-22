package com.projeto.problemasurbanos.controller;

import com.projeto.problemasurbanos.dto.EquipeRequestDTO;
import com.projeto.problemasurbanos.dto.EquipeResponseDTO;
import com.projeto.problemasurbanos.dto.EquipeSituacaoDTO;
import com.projeto.problemasurbanos.dto.SolicitacaoResponseDTO;
import com.projeto.problemasurbanos.service.EquipeService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Administracao de equipes (so ADMIN, ver SecurityConfig). Excecao: /equipes/minha/solicitacoes, para funcionarios. */
@RestController
@RequestMapping("/equipes")
public class EquipeController {

    private final EquipeService equipeService;

    public EquipeController(EquipeService equipeService) {
        this.equipeService = equipeService;
    }

    @GetMapping
    public List<EquipeResponseDTO> listar() {
        return equipeService.listar();
    }

    @GetMapping("/{id}")
    public EquipeResponseDTO buscar(@PathVariable Long id) {
        return equipeService.buscar(id);
    }

    @PostMapping
    public ResponseEntity<EquipeResponseDTO> criar(@Valid @RequestBody EquipeRequestDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(equipeService.criar(dto));
    }

    @PutMapping("/{id}")
    public EquipeResponseDTO atualizar(@PathVariable Long id, @Valid @RequestBody EquipeRequestDTO dto) {
        return equipeService.atualizar(id, dto);
    }

    @PatchMapping("/{id}/situacao")
    public EquipeResponseDTO alterarSituacao(@PathVariable Long id, @Valid @RequestBody EquipeSituacaoDTO dto) {
        return equipeService.alterarSituacao(id, dto.getAtiva());
    }

    @GetMapping("/{id}/solicitacoes")
    public List<SolicitacaoResponseDTO> solicitacoes(@PathVariable Long id) {
        return equipeService.solicitacoesDaEquipe(id).stream().map(SolicitacaoResponseDTO::new).toList();
    }

    @GetMapping("/minha/solicitacoes")
    public List<SolicitacaoResponseDTO> minhaEquipe(Authentication authentication) {
        return equipeService.solicitacoesDaMinhaEquipe(authentication.getName()).stream().map(SolicitacaoResponseDTO::new).toList();
    }
}

package com.projeto.problemasurbanos.controller;

import com.projeto.problemasurbanos.dto.SolicitacaoRequestDTO;
import com.projeto.problemasurbanos.dto.SolicitacaoResponseDTO;
import com.projeto.problemasurbanos.dto.SolicitacaoStatusUpdateDTO;
import com.projeto.problemasurbanos.entity.Solicitacao;
import com.projeto.problemasurbanos.entity.StatusSolicitacao;
import com.projeto.problemasurbanos.service.SolicitacaoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/solicitacoes")
public class SolicitacaoController {

    private final SolicitacaoService solicitacaoService;

    public SolicitacaoController(SolicitacaoService solicitacaoService) {
        this.solicitacaoService = solicitacaoService;
    }

    @PostMapping
    public ResponseEntity<SolicitacaoResponseDTO> registrar(@Valid @RequestBody SolicitacaoRequestDTO dto,
                                                            Authentication authentication) {
        Solicitacao solicitacao = solicitacaoService.registrar(dto, authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(new SolicitacaoResponseDTO(solicitacao));
    }

    @GetMapping
    public ResponseEntity<List<SolicitacaoResponseDTO>> listarTodas() {
        List<SolicitacaoResponseDTO> solicitacoes = solicitacaoService.listarTodas().stream()
                .map(SolicitacaoResponseDTO::new).toList();
        return ResponseEntity.ok(solicitacoes);
    }

    @GetMapping("/{id}")
    public ResponseEntity<SolicitacaoResponseDTO> buscarPorId(@PathVariable Long id) {
        return ResponseEntity.ok(new SolicitacaoResponseDTO(solicitacaoService.buscarPorId(id)));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<SolicitacaoResponseDTO> atualizarStatus(
            @PathVariable Long id, @Valid @RequestBody SolicitacaoStatusUpdateDTO dto) {
        return ResponseEntity.ok(new SolicitacaoResponseDTO(solicitacaoService.atualizarStatus(id, dto)));
    }

    @GetMapping("/pessoa/{pessoaId}")
    public ResponseEntity<List<SolicitacaoResponseDTO>> listarPorPessoa(@PathVariable Long pessoaId) {
        List<SolicitacaoResponseDTO> solicitacoes = solicitacaoService.listarPorPessoa(pessoaId).stream()
                .map(SolicitacaoResponseDTO::new).toList();
        return ResponseEntity.ok(solicitacoes);
    }

    @GetMapping("/problema/{problemaId}")
    public ResponseEntity<List<SolicitacaoResponseDTO>> listarPorProblema(@PathVariable Long problemaId) {
        List<SolicitacaoResponseDTO> solicitacoes = solicitacaoService.listarPorProblema(problemaId).stream()
                .map(SolicitacaoResponseDTO::new).toList();
        return ResponseEntity.ok(solicitacoes);
    }

    @GetMapping("/status/{status}")
    public ResponseEntity<List<SolicitacaoResponseDTO>> listarPorStatus(@PathVariable StatusSolicitacao status) {
        List<SolicitacaoResponseDTO> solicitacoes = solicitacaoService.listarPorStatus(status).stream()
                .map(SolicitacaoResponseDTO::new).toList();
        return ResponseEntity.ok(solicitacoes);
    }
}

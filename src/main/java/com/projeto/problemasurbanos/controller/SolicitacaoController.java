package com.projeto.problemasurbanos.controller;

import com.projeto.problemasurbanos.dto.AtualizacaoResponseDTO;
import com.projeto.problemasurbanos.dto.ProblemaRequestDTO;
import com.projeto.problemasurbanos.dto.SolicitacaoRequestDTO;
import com.projeto.problemasurbanos.dto.SolicitacaoResponseDTO;
import com.projeto.problemasurbanos.dto.SolicitacaoStatusUpdateDTO;
import com.projeto.problemasurbanos.entity.Solicitacao;
import com.projeto.problemasurbanos.entity.StatusSolicitacao;
import com.projeto.problemasurbanos.entity.Atualizacao;
import com.projeto.problemasurbanos.security.Papeis;
import com.projeto.problemasurbanos.service.SolicitacaoService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.security.access.AccessDeniedException;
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

    // Usado pela tela de registro: cria o problema e a solicitacao de uma vez (tudo ou nada)
    @PostMapping("/completo")
    public ResponseEntity<SolicitacaoResponseDTO> registrarCompleto(@Valid @RequestBody ProblemaRequestDTO dto,
                                                                    Authentication authentication) {
        Solicitacao solicitacao = solicitacaoService.registrarCompleto(dto, authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(new SolicitacaoResponseDTO(solicitacao));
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

    // Municipe so acessa as proprias solicitacoes; administrador acessa todas
    @GetMapping("/{id}")
    public ResponseEntity<SolicitacaoResponseDTO> buscarPorId(@PathVariable Long id, Authentication authentication) {
        return ResponseEntity.ok(new SolicitacaoResponseDTO(
                solicitacaoService.buscarPorId(id, authentication.getName(), Papeis.ehAdmin(authentication))));
    }

    // Somente administrador (regra no SecurityConfig)
    @PatchMapping("/{id}/status")
    public ResponseEntity<SolicitacaoResponseDTO> atualizarStatus(
            @PathVariable Long id, @Valid @RequestBody SolicitacaoStatusUpdateDTO dto, Authentication authentication) {
        return ResponseEntity.ok(new SolicitacaoResponseDTO(
                solicitacaoService.atualizarStatus(id, dto, authentication.getName())));
    }

    public record ComentarioRequest(
            @NotBlank(message = "Escreva uma mensagem")
            @Size(max = 1000, message = "A mensagem deve ter no maximo 1000 caracteres") String texto) {}

    @GetMapping("/{id}/atualizacoes")
    public ResponseEntity<List<AtualizacaoResponseDTO>> listarAtualizacoes(@PathVariable Long id, Authentication authentication) {
        List<AtualizacaoResponseDTO> lista = solicitacaoService
                .listarAtualizacoes(id, authentication.getName(), Papeis.ehAdmin(authentication)).stream()
                .map(AtualizacaoResponseDTO::new).toList();
        return ResponseEntity.ok(lista);
    }

    @PostMapping("/{id}/atualizacoes")
    public ResponseEntity<AtualizacaoResponseDTO> comentar(@PathVariable Long id,
                                                           @Valid @RequestBody ComentarioRequest req, Authentication authentication) {
        Atualizacao a = solicitacaoService.comentar(id, req.texto(), authentication.getName(), Papeis.ehAdmin(authentication));
        return ResponseEntity.status(HttpStatus.CREATED).body(new AtualizacaoResponseDTO(a));
    }

    @GetMapping("/pessoa/{pessoaId}")
    public ResponseEntity<List<SolicitacaoResponseDTO>> listarPorPessoa(@PathVariable Long pessoaId, Authentication authentication) {
        exigirDonoOuAdmin(pessoaId, authentication);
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

    // O id da pessoa precisa ser o de quem esta logado (ou o usuario ser administrador)
    private void exigirDonoOuAdmin(Long pessoaId, Authentication authentication) {
        if (!Papeis.ehAdmin(authentication) && !donoDe(pessoaId, authentication)) {
            throw new AccessDeniedException("Voce so pode ver as suas proprias solicitacoes.");
        }
    }

    private boolean donoDe(Long pessoaId, Authentication authentication) {
        return solicitacaoService.pessoaTemEmail(pessoaId, authentication.getName());
    }
}

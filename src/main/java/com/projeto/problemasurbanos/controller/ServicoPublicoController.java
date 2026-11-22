package com.projeto.problemasurbanos.controller;

import com.projeto.problemasurbanos.dto.ServicoPublicoRequestDTO;
import com.projeto.problemasurbanos.dto.ServicoPublicoResponseDTO;
import com.projeto.problemasurbanos.dto.SituacaoAtivoDTO;
import com.projeto.problemasurbanos.security.Papeis;
import com.projeto.problemasurbanos.service.ServicoPublicoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Catalogo de servicos publicos: leitura para qualquer conta logada (so os ativos), gestao so da administracao. */
@RestController
@RequestMapping("/servicos-publicos")
public class ServicoPublicoController {

    private final ServicoPublicoService servicoService;

    public ServicoPublicoController(ServicoPublicoService servicoService) {
        this.servicoService = servicoService;
    }

    @GetMapping
    public List<ServicoPublicoResponseDTO> listar(@RequestParam(defaultValue = "false") boolean todos, Authentication authentication) {
        return servicoService.listar(todos && Papeis.ehAdmin(authentication));
    }

    @GetMapping("/{id}")
    public ServicoPublicoResponseDTO buscar(@PathVariable Long id, Authentication authentication) {
        return servicoService.buscar(id, Papeis.ehAdmin(authentication));
    }

    @PostMapping
    public ResponseEntity<ServicoPublicoResponseDTO> criar(@Valid @RequestBody ServicoPublicoRequestDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(servicoService.criar(dto));
    }

    @PutMapping("/{id}")
    public ServicoPublicoResponseDTO atualizar(@PathVariable Long id, @Valid @RequestBody ServicoPublicoRequestDTO dto) {
        return servicoService.atualizar(id, dto);
    }

    @PatchMapping("/{id}/situacao")
    public ServicoPublicoResponseDTO alterarSituacao(@PathVariable Long id, @Valid @RequestBody SituacaoAtivoDTO dto) {
        return servicoService.alterarSituacao(id, dto.getAtivo());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        servicoService.excluir(id);
        return ResponseEntity.noContent().build();
    }
}

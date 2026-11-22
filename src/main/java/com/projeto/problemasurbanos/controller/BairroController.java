package com.projeto.problemasurbanos.controller;

import com.projeto.problemasurbanos.dto.BairroRequestDTO;
import com.projeto.problemasurbanos.dto.BairroResponseDTO;
import com.projeto.problemasurbanos.dto.BairroSituacaoDTO;
import com.projeto.problemasurbanos.security.Papeis;
import com.projeto.problemasurbanos.service.BairroService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Consulta para qualquer conta logada (so bairros ativos); cadastro e edicao so da administracao (ver SecurityConfig). */
@RestController
@RequestMapping("/bairros")
public class BairroController {

    private final BairroService bairroService;

    public BairroController(BairroService bairroService) {
        this.bairroService = bairroService;
    }

    @GetMapping
    public List<BairroResponseDTO> listar(@RequestParam(defaultValue = "false") boolean todos, Authentication authentication) {
        return bairroService.listar(todos && Papeis.ehAdmin(authentication));
    }

    @GetMapping("/{id}")
    public BairroResponseDTO buscar(@PathVariable Long id, Authentication authentication) {
        return bairroService.buscar(id, Papeis.ehAdmin(authentication));
    }

    @PostMapping
    public ResponseEntity<BairroResponseDTO> criar(@Valid @RequestBody BairroRequestDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(bairroService.criar(dto));
    }

    @PutMapping("/{id}")
    public BairroResponseDTO atualizar(@PathVariable Long id, @Valid @RequestBody BairroRequestDTO dto) {
        return bairroService.atualizar(id, dto);
    }

    @PatchMapping("/{id}/situacao")
    public BairroResponseDTO alterarSituacao(@PathVariable Long id, @Valid @RequestBody BairroSituacaoDTO dto) {
        return bairroService.alterarSituacao(id, dto.getAtivo());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        bairroService.excluir(id);
        return ResponseEntity.noContent().build();
    }
}

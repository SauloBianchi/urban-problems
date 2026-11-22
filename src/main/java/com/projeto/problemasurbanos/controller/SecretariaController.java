package com.projeto.problemasurbanos.controller;

import com.projeto.problemasurbanos.dto.EquipeSituacaoDTO;
import com.projeto.problemasurbanos.dto.SecretariaRequestDTO;
import com.projeto.problemasurbanos.dto.SecretariaResponseDTO;
import com.projeto.problemasurbanos.security.Papeis;
import com.projeto.problemasurbanos.service.SecretariaService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Consulta para qualquer conta logada (so secretarias ativas); cadastro e edicao so da administracao (ver SecurityConfig). */
@RestController
@RequestMapping("/secretarias")
public class SecretariaController {

    private final SecretariaService secretariaService;

    public SecretariaController(SecretariaService secretariaService) {
        this.secretariaService = secretariaService;
    }

    @GetMapping
    public List<SecretariaResponseDTO> listar(@RequestParam(defaultValue = "false") boolean todas, Authentication authentication) {
        return secretariaService.listar(todas && Papeis.ehAdmin(authentication));
    }

    @GetMapping("/{id}")
    public SecretariaResponseDTO buscar(@PathVariable Long id, Authentication authentication) {
        return secretariaService.buscar(id, Papeis.ehAdmin(authentication));
    }

    @PostMapping
    public ResponseEntity<SecretariaResponseDTO> criar(@Valid @RequestBody SecretariaRequestDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(secretariaService.criar(dto));
    }

    @PutMapping("/{id}")
    public SecretariaResponseDTO atualizar(@PathVariable Long id, @Valid @RequestBody SecretariaRequestDTO dto) {
        return secretariaService.atualizar(id, dto);
    }

    @PatchMapping("/{id}/situacao")
    public SecretariaResponseDTO alterarSituacao(@PathVariable Long id, @Valid @RequestBody EquipeSituacaoDTO dto) {
        return secretariaService.alterarSituacao(id, dto.getAtiva());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        secretariaService.excluir(id);
        return ResponseEntity.noContent().build();
    }
}

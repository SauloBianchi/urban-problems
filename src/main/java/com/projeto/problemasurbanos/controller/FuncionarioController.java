package com.projeto.problemasurbanos.controller;

import com.projeto.problemasurbanos.dto.FuncionarioAtualizacaoDTO;
import com.projeto.problemasurbanos.dto.FuncionarioRequestDTO;
import com.projeto.problemasurbanos.dto.FuncionarioResponseDTO;
import com.projeto.problemasurbanos.service.FuncionarioService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Funcionarios das equipes (so ADMIN, ver SecurityConfig). */
@RestController
@RequestMapping("/funcionarios")
public class FuncionarioController {

    private final FuncionarioService funcionarioService;

    public FuncionarioController(FuncionarioService funcionarioService) {
        this.funcionarioService = funcionarioService;
    }

    @GetMapping
    public List<FuncionarioResponseDTO> listar(@RequestParam(required = false) Long equipeId) {
        return funcionarioService.listar(equipeId);
    }

    @PostMapping
    public ResponseEntity<FuncionarioResponseDTO> vincular(@Valid @RequestBody FuncionarioRequestDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(funcionarioService.vincular(dto));
    }

    @PatchMapping("/{id}")
    public FuncionarioResponseDTO atualizar(@PathVariable Long id, @Valid @RequestBody FuncionarioAtualizacaoDTO dto) {
        return funcionarioService.atualizar(id, dto);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> remover(@PathVariable Long id) {
        funcionarioService.remover(id);
        return ResponseEntity.noContent().build();
    }
}

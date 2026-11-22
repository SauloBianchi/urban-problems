package com.projeto.problemasurbanos.controller;

import com.projeto.problemasurbanos.dto.EquipamentoRequestDTO;
import com.projeto.problemasurbanos.dto.EquipamentoResponseDTO;
import com.projeto.problemasurbanos.dto.PaginaDTO;
import com.projeto.problemasurbanos.dto.SituacaoAtivoDTO;
import com.projeto.problemasurbanos.entity.CategoriaEquipamento;
import com.projeto.problemasurbanos.entity.Conservacao;
import com.projeto.problemasurbanos.security.Papeis;
import com.projeto.problemasurbanos.service.EquipamentoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/** Catalogo de equipamentos publicos: consulta para qualquer conta logada; cadastro e edicao so da administracao (ver SecurityConfig). */
@RestController
@RequestMapping("/equipamentos")
public class EquipamentoController {

    private final EquipamentoService equipamentoService;

    public EquipamentoController(EquipamentoService equipamentoService) {
        this.equipamentoService = equipamentoService;
    }

    @GetMapping
    public PaginaDTO<EquipamentoResponseDTO> listar(@RequestParam(required = false) CategoriaEquipamento categoria,
                                                    @RequestParam(required = false) Long bairroId,
                                                    @RequestParam(required = false) Conservacao conservacao,
                                                    @RequestParam(required = false) String busca,
                                                    @RequestParam(defaultValue = "false") boolean todos,
                                                    @RequestParam(defaultValue = "0") int page,
                                                    @RequestParam(defaultValue = "12") int size,
                                                    Authentication authentication) {
        return equipamentoService.filtrar(todos && Papeis.ehAdmin(authentication), categoria, bairroId, conservacao, busca, page, size);
    }

    @GetMapping("/{id}")
    public EquipamentoResponseDTO buscar(@PathVariable Long id, Authentication authentication) {
        return equipamentoService.buscar(id, Papeis.ehAdmin(authentication));
    }

    @PostMapping
    public ResponseEntity<EquipamentoResponseDTO> criar(@Valid @RequestBody EquipamentoRequestDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(equipamentoService.criar(dto));
    }

    @PutMapping("/{id}")
    public EquipamentoResponseDTO atualizar(@PathVariable Long id, @Valid @RequestBody EquipamentoRequestDTO dto) {
        return equipamentoService.atualizar(id, dto);
    }

    @PatchMapping("/{id}/situacao")
    public EquipamentoResponseDTO alterarSituacao(@PathVariable Long id, @Valid @RequestBody SituacaoAtivoDTO dto) {
        return equipamentoService.alterarSituacao(id, dto.getAtivo());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        equipamentoService.excluir(id);
        return ResponseEntity.noContent().build();
    }
}

package com.projeto.problemasurbanos.controller;

import com.projeto.problemasurbanos.dto.ConsultaMateriaisDTO;
import com.projeto.problemasurbanos.dto.UsoMaterialRequestDTO;
import com.projeto.problemasurbanos.dto.UsoMaterialResponseDTO;
import com.projeto.problemasurbanos.service.UsoMaterialService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

/** Materiais e recursos usados em obras e intervencoes: modulo so da administracao (ver SecurityConfig). */
@RestController
@RequestMapping("/materiais")
public class UsoMaterialController {

    private final UsoMaterialService usoMaterialService;

    public UsoMaterialController(UsoMaterialService usoMaterialService) {
        this.usoMaterialService = usoMaterialService;
    }

    @GetMapping
    public ConsultaMateriaisDTO consultar(@RequestParam(required = false) Long obraId,
                                          @RequestParam(required = false) Long bairroId,
                                          @RequestParam(required = false) Long equipeId,
                                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate de,
                                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ate,
                                          @RequestParam(required = false) String busca,
                                          @RequestParam(defaultValue = "0") int page,
                                          @RequestParam(defaultValue = "12") int size) {
        return usoMaterialService.consultar(obraId, bairroId, equipeId, de, ate, busca, page, size);
    }

    @GetMapping("/{id}")
    public UsoMaterialResponseDTO buscar(@PathVariable Long id) {
        return usoMaterialService.buscar(id);
    }

    @PostMapping
    public ResponseEntity<UsoMaterialResponseDTO> criar(@Valid @RequestBody UsoMaterialRequestDTO dto, Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED).body(usoMaterialService.criar(dto, authentication.getName()));
    }

    @PutMapping("/{id}")
    public UsoMaterialResponseDTO atualizar(@PathVariable Long id, @Valid @RequestBody UsoMaterialRequestDTO dto) {
        return usoMaterialService.atualizar(id, dto);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        usoMaterialService.excluir(id);
        return ResponseEntity.noContent().build();
    }
}

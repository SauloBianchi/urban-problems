package com.projeto.problemasurbanos.controller;

import com.projeto.problemasurbanos.dto.ProblemaRequestDTO;
import com.projeto.problemasurbanos.dto.ProblemaResponseDTO;
import com.projeto.problemasurbanos.entity.CategoriaProblema;
import com.projeto.problemasurbanos.entity.Prioridade;
import com.projeto.problemasurbanos.entity.Problema;
import com.projeto.problemasurbanos.service.ProblemaService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/problemas")
public class ProblemaController {

    private final ProblemaService problemaService;

    public ProblemaController(ProblemaService problemaService) {
        this.problemaService = problemaService;
    }

    @PostMapping
    public ResponseEntity<ProblemaResponseDTO> cadastrar(@Valid @RequestBody ProblemaRequestDTO dto) {
        Problema problema = problemaService.cadastrar(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(new ProblemaResponseDTO(problema));
    }

    @GetMapping
    public ResponseEntity<List<ProblemaResponseDTO>> listarTodos() {
        List<ProblemaResponseDTO> problemas = problemaService.listarTodos().stream()
                .map(ProblemaResponseDTO::new).toList();
        return ResponseEntity.ok(problemas);
    }

    @GetMapping("/busca")
    public ResponseEntity<List<ProblemaResponseDTO>> buscarPorLocalizacao(@RequestParam String localizacao) {
        List<ProblemaResponseDTO> problemas = problemaService.buscarPorLocalizacao(localizacao).stream()
                .map(ProblemaResponseDTO::new).toList();
        return ResponseEntity.ok(problemas);
    }

    @GetMapping("/categoria/{categoria}")
    public ResponseEntity<List<ProblemaResponseDTO>> listarPorCategoria(@PathVariable CategoriaProblema categoria) {
        List<ProblemaResponseDTO> problemas = problemaService.listarPorCategoria(categoria).stream()
                .map(ProblemaResponseDTO::new).toList();
        return ResponseEntity.ok(problemas);
    }

    @GetMapping("/prioridade/{prioridade}")
    public ResponseEntity<List<ProblemaResponseDTO>> listarPorPrioridade(@PathVariable Prioridade prioridade) {
        List<ProblemaResponseDTO> problemas = problemaService.listarPorPrioridade(prioridade).stream()
                .map(ProblemaResponseDTO::new).toList();
        return ResponseEntity.ok(problemas);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProblemaResponseDTO> buscarPorId(@PathVariable Long id) {
        return ResponseEntity.ok(new ProblemaResponseDTO(problemaService.buscarPorId(id)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ProblemaResponseDTO> atualizar(@PathVariable Long id, @Valid @RequestBody ProblemaRequestDTO dto) {
        return ResponseEntity.ok(new ProblemaResponseDTO(problemaService.atualizar(id, dto)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        problemaService.excluir(id);
        return ResponseEntity.noContent().build();
    }
}

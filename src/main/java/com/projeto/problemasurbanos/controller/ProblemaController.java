package com.projeto.problemasurbanos.controller;

import com.projeto.problemasurbanos.dto.ProblemaRequestDTO;
import com.projeto.problemasurbanos.dto.ProblemaResponseDTO;
import com.projeto.problemasurbanos.dto.SolicitacaoResponseDTO;
import com.projeto.problemasurbanos.entity.Prioridade;
import com.projeto.problemasurbanos.entity.Problema;
import com.projeto.problemasurbanos.service.ProblemaService;
import com.projeto.problemasurbanos.service.SolicitacaoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/problemas")
public class ProblemaController {

    private final ProblemaService problemaService;
    private final SolicitacaoService solicitacaoService;

    public ProblemaController(ProblemaService problemaService, SolicitacaoService solicitacaoService) {
        this.problemaService = problemaService;
        this.solicitacaoService = solicitacaoService;
    }

    // Transacoes do Problema (entidade 1): so a equipe (regra no SecurityConfig, como em /solicitacoes/problema/{id})
    @GetMapping("/{id}/solicitacoes")
    public ResponseEntity<List<SolicitacaoResponseDTO>> solicitacoesDoProblema(@PathVariable Long id) {
        problemaService.buscarPorId(id); // 404 se o problema nao existir
        return ResponseEntity.ok(solicitacaoService.listarPorProblema(id).stream().map(SolicitacaoResponseDTO::new).toList());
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
    public ResponseEntity<List<ProblemaResponseDTO>> listarPorCategoria(@PathVariable String categoria) {
        List<ProblemaResponseDTO> problemas = problemaService.listarPorCategoria(categoria.toUpperCase()).stream()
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

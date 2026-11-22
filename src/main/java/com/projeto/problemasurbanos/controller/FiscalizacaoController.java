package com.projeto.problemasurbanos.controller;

import com.projeto.problemasurbanos.dto.FiscalizacaoNotaDTO;
import com.projeto.problemasurbanos.dto.FiscalizacaoOcorrenciaDTO;
import com.projeto.problemasurbanos.dto.FiscalizacaoRequestDTO;
import com.projeto.problemasurbanos.dto.FiscalizacaoResponseDTO;
import com.projeto.problemasurbanos.dto.FiscalizacaoResultadoDTO;
import com.projeto.problemasurbanos.dto.FiscalizacaoVinculoDTO;
import com.projeto.problemasurbanos.dto.PaginaDTO;
import com.projeto.problemasurbanos.entity.ResultadoFiscalizacao;
import com.projeto.problemasurbanos.entity.TipoIrregularidade;
import com.projeto.problemasurbanos.service.FiscalizacaoService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

/** Fiscalizacoes (vistorias): modulo so da administracao (ver SecurityConfig). */
@RestController
@RequestMapping("/fiscalizacoes")
public class FiscalizacaoController {

    private final FiscalizacaoService fiscalizacaoService;

    public FiscalizacaoController(FiscalizacaoService fiscalizacaoService) {
        this.fiscalizacaoService = fiscalizacaoService;
    }

    @GetMapping
    public PaginaDTO<FiscalizacaoResponseDTO> listar(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate de,
                                                     @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ate,
                                                     @RequestParam(required = false) Long bairroId,
                                                     @RequestParam(required = false) TipoIrregularidade tipo,
                                                     @RequestParam(required = false) ResultadoFiscalizacao resultado,
                                                     @RequestParam(required = false) String fiscal,
                                                     @RequestParam(required = false) String busca,
                                                     @RequestParam(defaultValue = "0") int page,
                                                     @RequestParam(defaultValue = "12") int size) {
        return fiscalizacaoService.listar(de, ate, bairroId, tipo, resultado, fiscal, busca, page, size);
    }

    @GetMapping("/{id}")
    public FiscalizacaoResponseDTO buscar(@PathVariable Long id) {
        return fiscalizacaoService.buscar(id);
    }

    @PostMapping
    public ResponseEntity<FiscalizacaoResponseDTO> criar(@Valid @RequestBody FiscalizacaoRequestDTO dto, Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED).body(fiscalizacaoService.criar(dto, authentication.getName()));
    }

    @PutMapping("/{id}")
    public FiscalizacaoResponseDTO atualizar(@PathVariable Long id, @Valid @RequestBody FiscalizacaoRequestDTO dto, Authentication authentication) {
        return fiscalizacaoService.atualizar(id, dto, authentication.getName());
    }

    @PatchMapping("/{id}/resultado")
    public FiscalizacaoResponseDTO mudarResultado(@PathVariable Long id, @Valid @RequestBody FiscalizacaoResultadoDTO dto, Authentication authentication) {
        return fiscalizacaoService.mudarResultado(id, dto, authentication.getName());
    }

    @PostMapping("/{id}/providencias")
    public FiscalizacaoResponseDTO adicionarProvidencia(@PathVariable Long id, @Valid @RequestBody FiscalizacaoNotaDTO dto, Authentication authentication) {
        return fiscalizacaoService.adicionarProvidencia(id, dto.getTexto(), authentication.getName());
    }

    @PostMapping("/{id}/ocorrencia")
    public FiscalizacaoResponseDTO gerarOcorrencia(@PathVariable Long id, @Valid @RequestBody FiscalizacaoOcorrenciaDTO dto, Authentication authentication) {
        return fiscalizacaoService.gerarOcorrencia(id, dto, authentication.getName());
    }

    @PatchMapping("/{id}/ocorrencia")
    public FiscalizacaoResponseDTO vincularOcorrencia(@PathVariable Long id, @RequestBody FiscalizacaoVinculoDTO dto, Authentication authentication) {
        return fiscalizacaoService.vincularOcorrencia(id, dto.getSolicitacaoId(), authentication.getName());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        fiscalizacaoService.excluir(id);
        return ResponseEntity.noContent().build();
    }
}

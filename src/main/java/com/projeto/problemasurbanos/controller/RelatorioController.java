package com.projeto.problemasurbanos.controller;

import com.projeto.problemasurbanos.exception.BusinessException;
import com.projeto.problemasurbanos.service.ExportacaoRelatorioService;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.time.LocalDate;

import com.lowagie.text.DocumentException;

@RestController
@RequestMapping("/relatorios")
public class RelatorioController {

    private final ExportacaoRelatorioService exportacaoRelatorioService;

    public RelatorioController(ExportacaoRelatorioService exportacaoRelatorioService) {
        this.exportacaoRelatorioService = exportacaoRelatorioService;
    }

    @GetMapping("/exportar")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ByteArrayResource> exportar(
            @RequestParam String formato,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate de,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ate,
            @RequestParam(required = false) Long bairroId,
            @RequestParam(required = false) String categoria,
            @RequestParam(required = false) Long equipeId) throws IOException, DocumentException {

        if (!"excel".equalsIgnoreCase(formato) && !"pdf".equalsIgnoreCase(formato)) {
            throw new BusinessException("Formato inválido. Use 'excel' ou 'pdf'.");
        }

        return exportacaoRelatorioService.exportar(formato, de, ate, bairroId, categoria, equipeId);
    }
}
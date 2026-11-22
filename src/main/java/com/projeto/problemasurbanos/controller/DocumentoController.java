package com.projeto.problemasurbanos.controller;

import com.projeto.problemasurbanos.dto.DocumentoResponseDTO;
import com.projeto.problemasurbanos.dto.PaginaDTO;
import com.projeto.problemasurbanos.entity.CategoriaArquivo;
import com.projeto.problemasurbanos.service.DocumentoService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;

/** Aba administrativa de documentos e laudos (ver SecurityConfig: so ADMIN). Download e exclusao: /arquivos/{id}. */
@RestController
@RequestMapping("/documentos")
public class DocumentoController {

    private final DocumentoService documentoService;

    public DocumentoController(DocumentoService documentoService) {
        this.documentoService = documentoService;
    }

    @GetMapping
    public PaginaDTO<DocumentoResponseDTO> consultar(@RequestParam(required = false) CategoriaArquivo categoria,
                                                     @RequestParam(required = false) String tipoEntidade,
                                                     @RequestParam(required = false) Long entidadeId,
                                                     @RequestParam(required = false) String autor,
                                                     @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate de,
                                                     @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ate,
                                                     @RequestParam(required = false) String busca,
                                                     @RequestParam(defaultValue = "false") boolean incluirFotos,
                                                     @RequestParam(defaultValue = "0") int page,
                                                     @RequestParam(defaultValue = "12") int size) {
        return documentoService.consultar(categoria, tipoEntidade, entidadeId, autor, de, ate, busca, incluirFotos, page, size);
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<DocumentoResponseDTO> anexar(@RequestParam(required = false) String tipoEntidade, @RequestParam(required = false) Long entidadeId,
                                                       @RequestParam("arquivo") MultipartFile arquivo,
                                                       @RequestParam(required = false) CategoriaArquivo categoria,
                                                       @RequestParam(required = false) String titulo,
                                                       @RequestParam(required = false) Boolean publico,
                                                       Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                documentoService.anexar(tipoEntidade, entidadeId, arquivo, categoria, titulo, publico, authentication.getName()));
    }
}

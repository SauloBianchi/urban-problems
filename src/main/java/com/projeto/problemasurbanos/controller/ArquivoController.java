package com.projeto.problemasurbanos.controller;

import com.projeto.problemasurbanos.dto.ArquivoResponseDTO;
import com.projeto.problemasurbanos.entity.CategoriaArquivo;
import com.projeto.problemasurbanos.security.Papeis;
import com.projeto.problemasurbanos.service.ArquivoService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;

/** Fotos e documentos: envio e exclusao so da administracao; download para qualquer conta logada, conforme a visibilidade. */
@RestController
public class ArquivoController {

    private final ArquivoService arquivoService;

    public ArquivoController(ArquivoService arquivoService) {
        this.arquivoService = arquivoService;
    }

    @PostMapping(value = "/equipamentos/{id}/arquivos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ArquivoResponseDTO> enviarParaEquipamento(@PathVariable Long id, @RequestParam("arquivo") MultipartFile arquivo,
                                                                    @RequestParam(required = false) CategoriaArquivo categoria,
                                                                    @RequestParam(required = false) String titulo,
                                                                    @RequestParam(required = false) Boolean publico,
                                                                    Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED).body(new ArquivoResponseDTO(
                arquivoService.enviarParaEquipamento(id, arquivo, categoria, titulo, publico, authentication.getName())));
    }

    @PostMapping(value = "/obras/{id}/arquivos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ArquivoResponseDTO> enviarParaObra(@PathVariable Long id, @RequestParam("arquivo") MultipartFile arquivo,
                                                             @RequestParam(required = false) CategoriaArquivo categoria,
                                                             @RequestParam(required = false) String titulo,
                                                             @RequestParam(required = false) Boolean publico,
                                                             Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED).body(new ArquivoResponseDTO(
                arquivoService.enviarParaObra(id, arquivo, categoria, titulo, publico, authentication.getName())));
    }

    @PostMapping(value = "/infraestruturas/{id}/arquivos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ArquivoResponseDTO> enviarParaInfraestrutura(@PathVariable Long id, @RequestParam("arquivo") MultipartFile arquivo,
                                                                       @RequestParam(required = false) CategoriaArquivo categoria,
                                                                       @RequestParam(required = false) String titulo,
                                                                       @RequestParam(required = false) Boolean publico,
                                                                       Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED).body(new ArquivoResponseDTO(
                arquivoService.enviarParaInfraestrutura(id, arquivo, categoria, titulo, publico, authentication.getName())));
    }

    @PostMapping(value = "/fiscalizacoes/{id}/arquivos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ArquivoResponseDTO> enviarParaFiscalizacao(@PathVariable Long id, @RequestParam("arquivo") MultipartFile arquivo,
                                                                     @RequestParam(required = false) CategoriaArquivo categoria,
                                                                     @RequestParam(required = false) String titulo,
                                                                     @RequestParam(required = false) Boolean publico,
                                                                     Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED).body(new ArquivoResponseDTO(
                arquivoService.enviarParaFiscalizacao(id, arquivo, categoria, titulo, publico, authentication.getName())));
    }

    @GetMapping("/arquivos/{id}")
    public ResponseEntity<byte[]> ver(@PathVariable Long id, Authentication authentication) {
        ArquivoService.Conteudo c = arquivoService.carregar(id, Papeis.ehAdmin(authentication));
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(c.contentType()))
                .header("X-Content-Type-Options", "nosniff")
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline().filename(c.nomeOriginal(), StandardCharsets.UTF_8).build().toString())
                .body(c.bytes());
    }

    @DeleteMapping("/arquivos/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        arquivoService.excluir(id);
        return ResponseEntity.noContent().build();
    }
}

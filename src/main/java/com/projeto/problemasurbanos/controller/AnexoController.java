package com.projeto.problemasurbanos.controller;

import com.projeto.problemasurbanos.entity.Anexo;
import com.projeto.problemasurbanos.security.Papeis;
import com.projeto.problemasurbanos.service.AnexoService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
public class AnexoController {

    private final AnexoService anexoService;

    public AnexoController(AnexoService anexoService) {
        this.anexoService = anexoService;
    }

    @PostMapping(value = "/solicitacoes/{id}/anexos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Object>> enviar(@PathVariable Long id, @RequestParam("arquivo") MultipartFile arquivo,
                                                      Authentication authentication) {
        Anexo a = anexoService.salvar(id, arquivo, authentication.getName(), Papeis.ehAdmin(authentication));
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", a.getId(), "nome", a.getNomeOriginal()));
    }

    @GetMapping("/solicitacoes/{id}/anexos")
    public List<Map<String, Object>> listar(@PathVariable Long id, Authentication authentication) {
        return anexoService.listar(id, authentication.getName(), Papeis.ehAdmin(authentication)).stream()
                .map(a -> Map.<String, Object>of("id", a.getId(), "nome", a.getNomeOriginal(), "tamanho", a.getTamanho()))
                .toList();
    }

    @GetMapping("/anexos/{anexoId}")
    public ResponseEntity<byte[]> ver(@PathVariable Long anexoId, Authentication authentication) {
        AnexoService.ArquivoAnexo f = anexoService.carregar(anexoId, authentication.getName(), Papeis.ehAdmin(authentication));
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(f.contentType()))
                .header("X-Content-Type-Options", "nosniff")
                .body(f.bytes());
    }
}

package com.projeto.problemasurbanos.controller;

import com.projeto.problemasurbanos.entity.Anexo;
import com.projeto.problemasurbanos.entity.MomentoFoto;
import org.springframework.security.access.AccessDeniedException;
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
                                                      @RequestParam(required = false) MomentoFoto momento,
                                                      Authentication authentication) {
        boolean admin = Papeis.ehAdmin(authentication);
        if (momento != null && !admin) {
            throw new AccessDeniedException("Somente a equipe marca uma foto como antes ou depois.");
        }
        Anexo a = anexoService.salvar(id, arquivo, authentication.getName(), admin);
        if (momento != null) {
            a = anexoService.marcarMomento(a.getId(), momento);
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", a.getId(), "nome", a.getNomeOriginal()));
    }

    @GetMapping("/solicitacoes/{id}/anexos")
    public List<Map<String, Object>> listar(@PathVariable Long id, Authentication authentication) {
        return anexoService.listar(id, authentication.getName(), Papeis.ehAdmin(authentication)).stream().map(a -> {
            Map<String, Object> m = new java.util.LinkedHashMap<>();
            m.put("id", a.getId());
            m.put("nome", a.getNomeOriginal());
            m.put("tamanho", a.getTamanho());
            if (a.getMomento() != null) {
                m.put("momento", a.getMomento().name());
                m.put("momentoRotulo", a.getMomento().getRotulo());
            }
            return m;
        }).toList();
    }

    // So a equipe marca (SecurityConfig). Corpo: { "momento": "ANTES" | "DEPOIS" | null }
    @PatchMapping("/anexos/{anexoId}/momento")
    public Map<String, Object> marcar(@PathVariable Long anexoId, @RequestBody Map<String, String> corpo) {
        String valor = corpo.get("momento");
        MomentoFoto momento = null;
        if (valor != null && !valor.isBlank()) {
            try {
                momento = MomentoFoto.valueOf(valor.trim().toUpperCase());
            } catch (IllegalArgumentException e) {
                throw new com.projeto.problemasurbanos.exception.BusinessException("Momento invalido: use ANTES, DEPOIS ou vazio.");
            }
        }
        Anexo a = anexoService.marcarMomento(anexoId, momento);
        Map<String, Object> m = new java.util.LinkedHashMap<>();
        m.put("id", a.getId());
        m.put("momento", a.getMomento() != null ? a.getMomento().name() : "");
        return m;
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

package com.projeto.problemasurbanos.controller;

import com.projeto.problemasurbanos.dto.ObraAtualizacaoRequestDTO;
import com.projeto.problemasurbanos.dto.ObraRequestDTO;
import com.projeto.problemasurbanos.dto.ObraResponseDTO;
import com.projeto.problemasurbanos.dto.PaginaDTO;
import com.projeto.problemasurbanos.entity.StatusObra;
import com.projeto.problemasurbanos.security.Papeis;
import com.projeto.problemasurbanos.service.ObraService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/** Obras e melhorias: consulta para qualquer conta logada (so obras publicas); gestao so da administracao (ver SecurityConfig). */
@RestController
@RequestMapping("/obras")
public class ObraController {

    private final ObraService obraService;

    public ObraController(ObraService obraService) {
        this.obraService = obraService;
    }

    @GetMapping
    public PaginaDTO<ObraResponseDTO> listar(@RequestParam(required = false) StatusObra status,
                                             @RequestParam(required = false) Long bairroId,
                                             @RequestParam(required = false) Long secretariaId,
                                             @RequestParam(required = false) Long equipeId,
                                             @RequestParam(required = false) String busca,
                                             @RequestParam(defaultValue = "false") boolean todas,
                                             @RequestParam(defaultValue = "0") int page,
                                             @RequestParam(defaultValue = "12") int size,
                                             Authentication authentication) {
        return obraService.filtrar(todas && Papeis.ehAdmin(authentication), status, bairroId, secretariaId, equipeId, busca, page, size);
    }

    @GetMapping("/{id}")
    public ObraResponseDTO buscar(@PathVariable Long id, Authentication authentication) {
        return obraService.buscar(id, Papeis.ehAdmin(authentication));
    }

    @PostMapping
    public ResponseEntity<ObraResponseDTO> criar(@Valid @RequestBody ObraRequestDTO dto, Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED).body(obraService.criar(dto, authentication.getName()));
    }

    @PutMapping("/{id}")
    public ObraResponseDTO atualizar(@PathVariable Long id, @Valid @RequestBody ObraRequestDTO dto, Authentication authentication) {
        return obraService.atualizar(id, dto, authentication.getName());
    }

    @PostMapping("/{id}/atualizacoes")
    public ResponseEntity<ObraResponseDTO> atualizacao(@PathVariable Long id, @Valid @RequestBody ObraAtualizacaoRequestDTO dto,
                                                       Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED).body(obraService.registrarAtualizacao(id, dto, authentication.getName()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        obraService.excluir(id);
        return ResponseEntity.noContent().build();
    }
}

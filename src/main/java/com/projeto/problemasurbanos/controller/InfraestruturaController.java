package com.projeto.problemasurbanos.controller;

import com.projeto.problemasurbanos.dto.InfraestruturaRequestDTO;
import com.projeto.problemasurbanos.dto.InfraestruturaResponseDTO;
import com.projeto.problemasurbanos.dto.IntervencaoRequestDTO;
import com.projeto.problemasurbanos.dto.IntervencaoResponseDTO;
import com.projeto.problemasurbanos.dto.PaginaDTO;
import com.projeto.problemasurbanos.dto.SituacaoAtivoDTO;
import com.projeto.problemasurbanos.entity.Conservacao;
import com.projeto.problemasurbanos.entity.TipoInfraestrutura;
import com.projeto.problemasurbanos.service.InfraestruturaService;
import com.projeto.problemasurbanos.service.IntervencaoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/** Infraestrutura urbana e historico de intervencoes: modulo so da administracao (ver SecurityConfig). */
@RestController
public class InfraestruturaController {

    private final InfraestruturaService infraestruturaService;
    private final IntervencaoService intervencaoService;

    public InfraestruturaController(InfraestruturaService infraestruturaService, IntervencaoService intervencaoService) {
        this.infraestruturaService = infraestruturaService;
        this.intervencaoService = intervencaoService;
    }

    @GetMapping("/infraestruturas")
    public PaginaDTO<InfraestruturaResponseDTO> listar(@RequestParam(required = false) TipoInfraestrutura tipo,
                                                       @RequestParam(required = false) Long bairroId,
                                                       @RequestParam(required = false) Conservacao conservacao,
                                                       @RequestParam(required = false) String busca,
                                                       @RequestParam(defaultValue = "false") boolean todas,
                                                       @RequestParam(defaultValue = "0") int page,
                                                       @RequestParam(defaultValue = "12") int size) {
        return infraestruturaService.filtrar(todas, tipo, bairroId, conservacao, busca, page, size);
    }

    @GetMapping("/infraestruturas/{id}")
    public InfraestruturaResponseDTO buscar(@PathVariable Long id) {
        return infraestruturaService.buscar(id);
    }

    @PostMapping("/infraestruturas")
    public ResponseEntity<InfraestruturaResponseDTO> criar(@Valid @RequestBody InfraestruturaRequestDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(infraestruturaService.criar(dto));
    }

    @PutMapping("/infraestruturas/{id}")
    public InfraestruturaResponseDTO atualizar(@PathVariable Long id, @Valid @RequestBody InfraestruturaRequestDTO dto) {
        return infraestruturaService.atualizar(id, dto);
    }

    @PatchMapping("/infraestruturas/{id}/situacao")
    public InfraestruturaResponseDTO alterarSituacao(@PathVariable Long id, @Valid @RequestBody SituacaoAtivoDTO dto) {
        return infraestruturaService.alterarSituacao(id, dto.getAtivo());
    }

    @DeleteMapping("/infraestruturas/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        infraestruturaService.excluir(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/infraestruturas/{id}/intervencoes")
    public ResponseEntity<IntervencaoResponseDTO> registrarIntervencao(@PathVariable Long id, @Valid @RequestBody IntervencaoRequestDTO dto,
                                                                       Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED).body(intervencaoService.criar(id, dto, authentication.getName()));
    }

    @PutMapping("/intervencoes/{id}")
    public IntervencaoResponseDTO atualizarIntervencao(@PathVariable Long id, @Valid @RequestBody IntervencaoRequestDTO dto) {
        return intervencaoService.atualizar(id, dto);
    }

    @DeleteMapping("/intervencoes/{id}")
    public ResponseEntity<Void> excluirIntervencao(@PathVariable Long id) {
        intervencaoService.excluir(id);
        return ResponseEntity.noContent().build();
    }
}

package com.projeto.problemasurbanos.controller;

import com.projeto.problemasurbanos.dto.AtividadeRequestDTO;
import com.projeto.problemasurbanos.dto.AtividadeResponseDTO;
import com.projeto.problemasurbanos.dto.MudancaSituacaoAtividadeDTO;
import com.projeto.problemasurbanos.dto.PaginaDTO;
import com.projeto.problemasurbanos.entity.SituacaoAtividade;
import com.projeto.problemasurbanos.entity.TipoAtividade;
import com.projeto.problemasurbanos.security.Papeis;
import com.projeto.problemasurbanos.service.ProgramacaoService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.Map;

/** Programacao de servicos: leitura para qualquer conta logada (o service esconde o interno), gestao so ADMIN (ver SecurityConfig). */
@RestController
@RequestMapping("/programacao")
public class ProgramacaoController {

    private final ProgramacaoService programacaoService;

    public ProgramacaoController(ProgramacaoService programacaoService) {
        this.programacaoService = programacaoService;
    }

    @GetMapping
    public PaginaDTO<AtividadeResponseDTO> listar(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate de,
                                                  @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ate,
                                                  @RequestParam(required = false) Long bairroId,
                                                  @RequestParam(required = false) SituacaoAtividade situacao,
                                                  @RequestParam(required = false) TipoAtividade tipo,
                                                  @RequestParam(required = false) Long equipeId,
                                                  @RequestParam(required = false) String busca,
                                                  @RequestParam(defaultValue = "false") boolean todas,
                                                  @RequestParam(defaultValue = "0") int page,
                                                  @RequestParam(defaultValue = "12") int size,
                                                  Authentication authentication) {
        return programacaoService.listar(Papeis.ehAdmin(authentication), todas, de, ate, bairroId, situacao, tipo, equipeId, busca, page, size);
    }

    @GetMapping("/calendario")
    public ResponseEntity<?> calendario(@RequestParam(required = false) Integer ano,
                                        @RequestParam(required = false) Integer mes,
                                        @RequestParam(required = false) Long bairroId,
                                        @RequestParam(defaultValue = "false") boolean todas,
                                        Authentication authentication) {
        if (ano == null || mes == null) {
            return ResponseEntity.badRequest().body(Map.of("erro", "Erro de validacao", "mensagem", "Parametros 'ano' e 'mes' sao obrigatorios"));
        }
        if (mes < 1 || mes > 12) {
            return ResponseEntity.badRequest().body(Map.of("erro", "Erro de validacao", "mensagem", "Mes invalido: deve ser entre 1 e 12"));
        }
        return ResponseEntity.ok(programacaoService.calendario(Papeis.ehAdmin(authentication), todas, ano, mes, bairroId));
    }

    @GetMapping("/{id}")
    public AtividadeResponseDTO buscar(@PathVariable Long id, Authentication authentication) {
        return programacaoService.buscar(id, Papeis.ehAdmin(authentication));
    }

    @PostMapping
    public ResponseEntity<AtividadeResponseDTO> criar(@Valid @RequestBody AtividadeRequestDTO dto, Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED).body(programacaoService.criar(dto, authentication.getName()));
    }

    @PutMapping("/{id}")
    public AtividadeResponseDTO atualizar(@PathVariable Long id, @Valid @RequestBody AtividadeRequestDTO dto) {
        return programacaoService.atualizar(id, dto);
    }

    @PatchMapping("/{id}/situacao")
    public AtividadeResponseDTO mudarSituacao(@PathVariable Long id, @Valid @RequestBody MudancaSituacaoAtividadeDTO dto) {
        return programacaoService.mudarSituacao(id, dto.getSituacao());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        programacaoService.excluir(id);
        return ResponseEntity.noContent().build();
    }
}

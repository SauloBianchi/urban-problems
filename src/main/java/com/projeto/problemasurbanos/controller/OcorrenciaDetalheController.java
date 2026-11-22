package com.projeto.problemasurbanos.controller;

import com.projeto.problemasurbanos.dto.HistoricoAlteracaoDTO;
import com.projeto.problemasurbanos.dto.OcorrenciaDetalheDTO;
import com.projeto.problemasurbanos.dto.OcorrenciaDetalheRequestDTO;
import com.projeto.problemasurbanos.security.Papeis;
import com.projeto.problemasurbanos.service.HistoricoAlteracaoService;
import com.projeto.problemasurbanos.service.OcorrenciaDetalheService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Informacoes complementares da ocorrencia (dono ou equipe) e o historico de alteracoes (so equipe, ver SecurityConfig). */
@RestController
public class OcorrenciaDetalheController {

    private final OcorrenciaDetalheService detalheService;
    private final HistoricoAlteracaoService historicoService;
    private final com.projeto.problemasurbanos.service.SolicitacaoService solicitacaoService;

    public OcorrenciaDetalheController(OcorrenciaDetalheService detalheService, HistoricoAlteracaoService historicoService,
                                       com.projeto.problemasurbanos.service.SolicitacaoService solicitacaoService) {
        this.detalheService = detalheService;
        this.historicoService = historicoService;
        this.solicitacaoService = solicitacaoService;
    }

    @GetMapping("/solicitacoes/{id}/detalhes")
    public OcorrenciaDetalheDTO obter(@PathVariable Long id, Authentication authentication) {
        return detalheService.obter(id, authentication.getName(), Papeis.ehAdmin(authentication));
    }

    @PutMapping("/solicitacoes/{id}/detalhes")
    public OcorrenciaDetalheDTO salvar(@PathVariable Long id, @Valid @RequestBody OcorrenciaDetalheRequestDTO dto, Authentication authentication) {
        return detalheService.salvar(id, dto, authentication.getName(), Papeis.ehAdmin(authentication));
    }

    @GetMapping("/solicitacoes/{id}/alteracoes")
    public List<HistoricoAlteracaoDTO> alteracoes(@PathVariable Long id, Authentication authentication) {
        solicitacaoService.buscarPorId(id, authentication.getName(), true); // 404 se a ocorrencia nao existir
        return historicoService.listar(HistoricoAlteracaoService.SOLICITACAO, id);
    }
}

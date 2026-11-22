package com.projeto.problemasurbanos.controller;

import com.projeto.problemasurbanos.dto.OcorrenciaResumoDTO;
import com.projeto.problemasurbanos.dto.VinculoInfraestruturaDTO;
import com.projeto.problemasurbanos.service.InfraestruturaService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** Liga uma ocorrencia a uma infraestrutura (so ADMIN, ver SecurityConfig). infraestruturaId nulo desfaz o vinculo. */
@RestController
public class VinculoInfraestruturaController {

    private final InfraestruturaService infraestruturaService;

    public VinculoInfraestruturaController(InfraestruturaService infraestruturaService) {
        this.infraestruturaService = infraestruturaService;
    }

    @PatchMapping("/solicitacoes/{id}/infraestrutura")
    public OcorrenciaResumoDTO vincular(@PathVariable Long id, @Valid @RequestBody VinculoInfraestruturaDTO dto, org.springframework.security.core.Authentication authentication) {
        return infraestruturaService.vincularOcorrencia(id, dto.getInfraestruturaId(), authentication.getName());
    }
}

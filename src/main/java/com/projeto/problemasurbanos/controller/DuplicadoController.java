package com.projeto.problemasurbanos.controller;

import com.projeto.problemasurbanos.dto.DuplicadoDTO;
import com.projeto.problemasurbanos.dto.DuplicadoRequestDTO;
import com.projeto.problemasurbanos.service.DuplicadoService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Ocorrencias abertas parecidas com a que esta sendo registrada. So informa: nunca impede o cadastro. Qualquer conta logada. */
@RestController
public class DuplicadoController {

    private final DuplicadoService duplicadoService;

    public DuplicadoController(DuplicadoService duplicadoService) {
        this.duplicadoService = duplicadoService;
    }

    @PostMapping("/solicitacoes/duplicados")
    public List<DuplicadoDTO> buscar(@Valid @RequestBody DuplicadoRequestDTO dto, Authentication authentication) {
        return duplicadoService.buscar(dto, authentication.getName());
    }
}

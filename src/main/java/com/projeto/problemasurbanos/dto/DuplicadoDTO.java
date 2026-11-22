package com.projeto.problemasurbanos.dto;

import com.projeto.problemasurbanos.entity.StatusSolicitacao;

import java.time.LocalDateTime;

/**
 * Ocorrencia aberta que parece a que a pessoa esta registrando. distanciaMetros e nulo quando a comparacao foi pelo endereco
 * (sem coordenadas). similaridade (0 a 100) compara as descricoes. propria/jaApoiou ajudam a tela a oferecer "apoiar esta".
 */
public record DuplicadoDTO(Long id, String codigo, String categoria, String localizacao, StatusSolicitacao status, LocalDateTime dataAbertura,
                           long apoios, Integer distanciaMetros, int similaridade, boolean jaApoiou, boolean propria) { }

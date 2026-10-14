package com.projeto.problemasurbanos.dto;

import com.projeto.problemasurbanos.entity.Prioridade;
import com.projeto.problemasurbanos.entity.StatusSolicitacao;

import java.time.LocalDateTime;

// Visao da ocorrencia para a comunidade: nao inclui nenhum dado de quem registrou
public record OcorrenciaComunidadeDTO(Long id, String categoria, String localizacao, String descricao,
                                      Prioridade prioridade, StatusSolicitacao status, Double latitude, Double longitude,
                                      LocalDateTime dataAbertura, long apoios, boolean apoiou, boolean minha) {}

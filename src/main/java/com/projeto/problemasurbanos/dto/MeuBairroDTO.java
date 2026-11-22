package com.projeto.problemasurbanos.dto;

import com.projeto.problemasurbanos.entity.Prioridade;
import com.projeto.problemasurbanos.entity.StatusSolicitacao;

import java.time.LocalDateTime;
import java.util.List;

/** Panorama publico de um bairro: nada aqui identifica quem abriu uma ocorrencia. */
public record MeuBairroDTO(
        BairroInfo bairro,
        long ocorrenciasAbertas,
        long ocorrenciasResolvidasRecentes,
        int diasRecentes,
        List<OcorrenciaBairro> abertasRecentes,
        List<OcorrenciaBairro> resolvidasRecentes,
        List<AtividadeResponseDTO> servicosProgramados,
        List<ObraResponseDTO> obrasEmAndamento,
        List<AvisoResponseDTO> avisos,
        long totalEquipamentos,
        List<EquipamentoResponseDTO> equipamentos,
        int diasRecorrencia,
        List<Recorrencia> problemasRecorrentes) {

    public record BairroInfo(Long id, String nome, String regiao, String descricao, String referencia, String informacoes,
                             Double latitude, Double longitude) { }

    public record OcorrenciaBairro(Long id, String codigo, String categoria, String localizacao, Prioridade prioridade,
                                   StatusSolicitacao status, LocalDateTime dataAbertura, LocalDateTime concluidoEm) { }

    public record Recorrencia(String categoria, long quantidade) { }
}

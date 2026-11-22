package com.projeto.problemasurbanos.dto;

import com.projeto.problemasurbanos.entity.StatusSolicitacao;

import java.time.LocalDateTime;
import java.util.List;

/** Pagina inicial publica: indicadores e destaques ANONIMOS (sem endereco, descricao, coordenadas nem dados de pessoas). */
public record DestaquesPublicosDTO(Indicadores indicadores, List<Destaque> recentes, List<Destaque> maisApoiadas) {

    public record Indicadores(long abertas, long resolvidasRecentes, int diasRecentes, Double tempoMedioResolucaoDias,
                              long obrasEmAndamento, long avisosVigentes) { }

    /** Bairro e categoria (codigo) bastam para o visitante; "apoios" so tem sentido na lista dos mais apoiados. */
    public record Destaque(Long id, String codigo, String categoria, String bairro, StatusSolicitacao status, LocalDateTime dataAbertura, long apoios) { }
}

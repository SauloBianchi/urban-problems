package com.projeto.problemasurbanos.dto;

import java.util.Map;

// Satisfacao geral: total, media (null enquanto nao houver avaliacoes) e quantidade por nota (1 a 5, com zeros)
public class ResumoAvaliacoesDTO {

    private final long total;
    private final Double media;
    private final Map<Integer, Long> porNota;

    public ResumoAvaliacoesDTO(long total, Double media, Map<Integer, Long> porNota) {
        this.total = total;
        this.media = media;
        this.porNota = porNota;
    }

    public long getTotal() { return total; }
    public Double getMedia() { return media; }
    public Map<Integer, Long> getPorNota() { return porNota; }
}

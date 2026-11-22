package com.projeto.problemasurbanos.dto;

import java.util.List;
import java.util.Map;

// Resumo do dashboard da prefeitura (somente ADMIN)
public class DashboardResumoDTO {

    private final TotaisDTO totais;
    private final Double percentualResolvidas;
    private final Double percentualAtrasadas;
    private final Double tempoMedioResolucaoDias;
    private final List<CategoriaCountDTO> porCategoria;
    private final List<BairroCountDTO> porBairro;
    private final Map<String, Long> porPrioridade;
    private final List<EquipeCountDTO> porEquipe;
    private final List<SerieMensalDTO> serieMensal;
    private final Double avaliacaoMedia;
    private final Long totalAvaliacoes;

    public DashboardResumoDTO(TotaisDTO totais, Double percentualResolvidas, Double percentualAtrasadas,
                              Double tempoMedioResolucaoDias, List<CategoriaCountDTO> porCategoria,
                              List<BairroCountDTO> porBairro, Map<String, Long> porPrioridade,
                              List<EquipeCountDTO> porEquipe, List<SerieMensalDTO> serieMensal,
                              Double avaliacaoMedia, Long totalAvaliacoes) {
        this.totais = totais;
        this.percentualResolvidas = percentualResolvidas;
        this.percentualAtrasadas = percentualAtrasadas;
        this.tempoMedioResolucaoDias = tempoMedioResolucaoDias;
        this.porCategoria = porCategoria;
        this.porBairro = porBairro;
        this.porPrioridade = porPrioridade;
        this.porEquipe = porEquipe;
        this.serieMensal = serieMensal;
        this.avaliacaoMedia = avaliacaoMedia;
        this.totalAvaliacoes = totalAvaliacoes;
    }

    public TotaisDTO getTotais() { return totais; }
    public Double getPercentualResolvidas() { return percentualResolvidas; }
    public Double getPercentualAtrasadas() { return percentualAtrasadas; }
    public Double getTempoMedioResolucaoDias() { return tempoMedioResolucaoDias; }
    public List<CategoriaCountDTO> getPorCategoria() { return porCategoria; }
    public List<BairroCountDTO> getPorBairro() { return porBairro; }
    public Map<String, Long> getPorPrioridade() { return porPrioridade; }
    public List<EquipeCountDTO> getPorEquipe() { return porEquipe; }
    public List<SerieMensalDTO> getSerieMensal() { return serieMensal; }
    public Double getAvaliacaoMedia() { return avaliacaoMedia; }
    public Long getTotalAvaliacoes() { return totalAvaliacoes; }

    public static class TotaisDTO {
        private final long total;
        private final long abertas;
        private final long emAndamento;
        private final long encerradas;
        private final long atrasadas;

        public TotaisDTO(long total, long abertas, long emAndamento, long encerradas, long atrasadas) {
            this.total = total;
            this.abertas = abertas;
            this.emAndamento = emAndamento;
            this.encerradas = encerradas;
            this.atrasadas = atrasadas;
        }

        public long getTotal() { return total; }
        public long getAbertas() { return abertas; }
        public long getEmAndamento() { return emAndamento; }
        public long getEncerradas() { return encerradas; }
        public long getAtrasadas() { return atrasadas; }
    }

    public static class CategoriaCountDTO {
        private final String categoria;
        private final long total;

        public CategoriaCountDTO(String categoria, long total) {
            this.categoria = categoria;
            this.total = total;
        }

        public String getCategoria() { return categoria; }
        public long getTotal() { return total; }
    }

    public static class BairroCountDTO {
        private final String bairro;
        private final long total;

        public BairroCountDTO(String bairro, long total) {
            this.bairro = bairro;
            this.total = total;
        }

        public String getBairro() { return bairro; }
        public long getTotal() { return total; }
    }

    public static class EquipeCountDTO {
        private final String equipe;
        private final long total;
        private final long encerradas;

        public EquipeCountDTO(String equipe, long total, long encerradas) {
            this.equipe = equipe;
            this.total = total;
            this.encerradas = encerradas;
        }

        public String getEquipe() { return equipe; }
        public long getTotal() { return total; }
        public long getEncerradas() { return encerradas; }
    }

    public static class SerieMensalDTO {
        private final String mes;      // "2026-11"
        private final long abertas;
        private final long encerradas;

        public SerieMensalDTO(String mes, long abertas, long encerradas) {
            this.mes = mes;
            this.abertas = abertas;
            this.encerradas = encerradas;
        }

        public String getMes() { return mes; }
        public long getAbertas() { return abertas; }
        public long getEncerradas() { return encerradas; }
    }
}
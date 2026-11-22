package com.projeto.problemasurbanos.entity;

import java.time.LocalDate;

// Situacao DERIVADA de um aviso (nao e gravada): depende de estar publicado e da data de hoje em relacao a vigencia
public enum SituacaoAviso {
    RASCUNHO("Rascunho"), AGENDADO("Agendado"), VIGENTE("Vigente"), ENCERRADO("Encerrado");

    private final String rotulo;

    SituacaoAviso(String rotulo) { this.rotulo = rotulo; }

    public String getRotulo() { return rotulo; }

    public static SituacaoAviso de(boolean publicado, LocalDate inicio, LocalDate fim, LocalDate hoje) {
        if (!publicado) {
            return RASCUNHO;
        }
        if (hoje.isBefore(inicio)) {
            return AGENDADO;
        }
        if (fim != null && hoje.isAfter(fim)) {
            return ENCERRADO;
        }
        return VIGENTE;
    }
}

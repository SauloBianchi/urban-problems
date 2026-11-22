package com.projeto.problemasurbanos.entity;

// Situacao gravada de uma atividade programada. Concluida e cancelada sao finais. "Atrasada" NAO e uma situacao:
// e um indicador calculado (prazo vencido sem estar finalizada), para nao brigar com ninguem que mude a situacao.
public enum SituacaoAtividade {
    PROGRAMADA("Programada"), EM_ANDAMENTO("Em andamento"), CONCLUIDA("Concluída"), CANCELADA("Cancelada");

    private final String rotulo;

    SituacaoAtividade(String rotulo) { this.rotulo = rotulo; }

    public String getRotulo() { return rotulo; }

    public boolean isFinal() { return this == CONCLUIDA || this == CANCELADA; }

    public boolean podeIrPara(SituacaoAtividade destino) {
        return switch (this) {
            case PROGRAMADA -> destino == EM_ANDAMENTO || destino == CONCLUIDA || destino == CANCELADA;
            case EM_ANDAMENTO -> destino == PROGRAMADA || destino == CONCLUIDA || destino == CANCELADA;
            case CONCLUIDA, CANCELADA -> false;
        };
    }
}

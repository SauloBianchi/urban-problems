package com.projeto.problemasurbanos.entity;

import java.util.EnumSet;
import java.util.Set;

public enum StatusObra {
    PLANEJADA("Planejada"), EM_ANDAMENTO("Em andamento"), CONCLUIDA("Concluída"), SUSPENSA("Suspensa"), CANCELADA("Cancelada");

    private final String rotulo;

    StatusObra(String rotulo) { this.rotulo = rotulo; }

    public String getRotulo() { return rotulo; }

    /** Concluida e cancelada sao finais: nao voltam para outro status. */
    public boolean finalizada() { return this == CONCLUIDA || this == CANCELADA; }

    // Transicoes permitidas (validadas no backend, nao no front)
    public Set<StatusObra> proximos() {
        switch (this) {
            case PLANEJADA: return EnumSet.of(EM_ANDAMENTO, CANCELADA);
            case EM_ANDAMENTO: return EnumSet.of(CONCLUIDA, SUSPENSA, CANCELADA);
            case SUSPENSA: return EnumSet.of(EM_ANDAMENTO, CANCELADA);
            default: return EnumSet.noneOf(StatusObra.class);
        }
    }
}

package com.projeto.problemasurbanos.entity;

// Nivel de risco do problema, na avaliacao de quem informa ou da equipe
public enum NivelRisco {
    BAIXO("Baixo"), MEDIO("Médio"), ALTO("Alto"), CRITICO("Crítico");

    private final String rotulo;

    NivelRisco(String rotulo) { this.rotulo = rotulo; }

    public String getRotulo() { return rotulo; }
}

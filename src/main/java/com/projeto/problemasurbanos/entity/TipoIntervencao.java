package com.projeto.problemasurbanos.entity;

// Tipo de intervencao registrada no historico de uma infraestrutura
public enum TipoIntervencao {
    MANUTENCAO("Manutenção"), REPARO("Reparo"), INSPECAO("Inspeção"), SUBSTITUICAO("Substituição");

    private final String rotulo;

    TipoIntervencao(String rotulo) { this.rotulo = rotulo; }

    public String getRotulo() { return rotulo; }
}

package com.projeto.problemasurbanos.entity;

// Tipo de atividade da programacao de servicos
public enum TipoAtividade {
    PODA("Poda"), LIMPEZA("Limpeza"), MANUTENCAO_VIAS("Manutenção de vias"), MANUTENCAO_PRACAS("Manutenção de praças"),
    INSPECAO("Inspeção"), OUTRO("Outro");

    private final String rotulo;

    TipoAtividade(String rotulo) { this.rotulo = rotulo; }

    public String getRotulo() { return rotulo; }
}

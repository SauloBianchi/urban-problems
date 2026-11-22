package com.projeto.problemasurbanos.entity;

// Situacao de conservacao de um equipamento ou estrutura publica
public enum Conservacao {
    OTIMO("Ótimo"), BOM("Bom"), REGULAR("Regular"), RUIM("Ruim"), CRITICO("Crítico");

    private final String rotulo;

    Conservacao(String rotulo) { this.rotulo = rotulo; }

    public String getRotulo() { return rotulo; }
}

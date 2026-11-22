package com.projeto.problemasurbanos.entity;

// Quanto o problema afeta o dia a dia dos moradores
public enum ImpactoMoradores {
    NENHUM("Nenhum"), LEVE("Leve"), MODERADO("Moderado"), GRAVE("Grave");

    private final String rotulo;

    ImpactoMoradores(String rotulo) { this.rotulo = rotulo; }

    public String getRotulo() { return rotulo; }
}

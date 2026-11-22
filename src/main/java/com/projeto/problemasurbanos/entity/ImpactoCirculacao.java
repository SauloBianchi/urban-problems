package com.projeto.problemasurbanos.entity;

// Quanto o problema atrapalha a circulacao de pessoas e veiculos
public enum ImpactoCirculacao {
    NENHUM("Nenhum"), PARCIAL("Parcial (passa com dificuldade)"), TOTAL("Total (não dá para passar)");

    private final String rotulo;

    ImpactoCirculacao(String rotulo) { this.rotulo = rotulo; }

    public String getRotulo() { return rotulo; }
}

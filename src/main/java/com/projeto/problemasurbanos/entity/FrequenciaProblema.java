package com.projeto.problemasurbanos.entity;

// Com que frequencia o problema acontece (campo complementar da ocorrencia)
public enum FrequenciaProblema {
    UNICA("Aconteceu uma vez"), OCASIONAL("De vez em quando"), FREQUENTE("Com frequência"), CONTINUA("O tempo todo");

    private final String rotulo;

    FrequenciaProblema(String rotulo) { this.rotulo = rotulo; }

    public String getRotulo() { return rotulo; }
}

package com.projeto.problemasurbanos.entity;

// Resultado da vistoria. PENDENTE -> REGULAR (nada a fazer, final) ou IRREGULAR; IRREGULAR -> REGULARIZADA (final).
public enum ResultadoFiscalizacao {
    PENDENTE("Pendente"), REGULAR("Regular"), IRREGULAR("Irregular"), REGULARIZADA("Regularizada");

    private final String rotulo;

    ResultadoFiscalizacao(String rotulo) { this.rotulo = rotulo; }

    public String getRotulo() { return rotulo; }

    public boolean isFinal() { return this == REGULAR || this == REGULARIZADA; }

    public boolean podeIrPara(ResultadoFiscalizacao destino) {
        return switch (this) {
            case PENDENTE -> destino == REGULAR || destino == IRREGULAR;
            case IRREGULAR -> destino == REGULARIZADA;
            case REGULAR, REGULARIZADA -> false;
        };
    }
}

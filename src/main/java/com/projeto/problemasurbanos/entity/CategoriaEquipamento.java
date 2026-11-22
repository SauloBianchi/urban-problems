package com.projeto.problemasurbanos.entity;

public enum CategoriaEquipamento {
    PRACA("Praça"), PARQUE("Parque"), ESCOLA("Escola"), UNIDADE_SAUDE("Unidade de saúde"), PONTO_ONIBUS("Ponto de ônibus"),
    QUADRA_ESPORTIVA("Quadra esportiva"), ACADEMIA_AR_LIVRE("Academia ao ar livre"), PREDIO_PUBLICO("Prédio público"),
    AREA_LAZER("Área de lazer"), OUTRO("Outro equipamento municipal");

    private final String rotulo;

    CategoriaEquipamento(String rotulo) { this.rotulo = rotulo; }

    public String getRotulo() { return rotulo; }
}

package com.projeto.problemasurbanos.entity;

// Tipo de irregularidade encontrada numa vistoria
public enum TipoIrregularidade {
    OBRA_IRREGULAR("Obra irregular"), TERRENO_SEM_LIMPEZA("Terreno sem limpeza"), OCUPACAO_INDEVIDA("Ocupação indevida de área pública"),
    CALCADA_IRREGULAR("Calçada irregular ou obstruída"), DESCARTE_IRREGULAR("Descarte irregular de resíduos"),
    POLUICAO_SONORA("Poluição sonora"), OUTRA("Outra");

    private final String rotulo;

    TipoIrregularidade(String rotulo) { this.rotulo = rotulo; }

    public String getRotulo() { return rotulo; }
}

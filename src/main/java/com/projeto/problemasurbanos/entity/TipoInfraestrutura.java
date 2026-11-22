package com.projeto.problemasurbanos.entity;

// Tipo de infraestrutura urbana. O prefixo forma o codigo gerado (ex.: POSTE-0001).
public enum TipoInfraestrutura {
    POSTE_ILUMINACAO("Poste de iluminação", "POSTE"),
    BUEIRO("Bueiro", "BUEIRO"),
    TRECHO_VIA("Trecho de via", "VIA"),
    CALCADA("Calçada", "CALCADA"),
    PRACA("Praça", "PRACA"),
    PONTO_ONIBUS("Ponto de ônibus", "ONIBUS"),
    AREA_PUBLICA("Área pública", "AREA"),
    EQUIPAMENTO_MUNICIPAL("Equipamento municipal", "EQUIP");

    private final String rotulo;
    private final String prefixo;

    TipoInfraestrutura(String rotulo, String prefixo) {
        this.rotulo = rotulo;
        this.prefixo = prefixo;
    }

    public String getRotulo() { return rotulo; }
    public String getPrefixo() { return prefixo; }
}

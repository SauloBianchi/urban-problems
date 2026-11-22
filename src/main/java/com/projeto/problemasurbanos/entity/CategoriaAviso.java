package com.projeto.problemasurbanos.entity;

// Tipo de aviso publicado para os moradores
public enum CategoriaAviso {
    OBRAS("Obras"), INTERDICAO_RUA("Interdição de rua"), TRANSITO("Trânsito"), INTERRUPCAO_SERVICO("Interrupção de serviço"),
    LIMPEZA_PROGRAMADA("Limpeza programada"), MANUTENCAO("Manutenção"), EMERGENCIA("Emergência"), GERAL("Geral");

    private final String rotulo;

    CategoriaAviso(String rotulo) { this.rotulo = rotulo; }

    public String getRotulo() { return rotulo; }
}

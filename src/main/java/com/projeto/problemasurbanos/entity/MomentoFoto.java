package com.projeto.problemasurbanos.entity;

// Marca uma foto da ocorrencia como "antes" ou "depois" do atendimento (so a equipe marca)
public enum MomentoFoto {
    ANTES("Antes"), DEPOIS("Depois");

    private final String rotulo;

    MomentoFoto(String rotulo) { this.rotulo = rotulo; }

    public String getRotulo() { return rotulo; }
}

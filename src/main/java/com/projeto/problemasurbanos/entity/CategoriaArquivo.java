package com.projeto.problemasurbanos.entity;

// Tipo de um arquivo guardado (foto ou documento administrativo)
public enum CategoriaArquivo {
    FOTO("Foto", true), FOTO_ANTES("Foto – antes", true), FOTO_DEPOIS("Foto – depois", true),
    LAUDO_TECNICO("Laudo técnico", false), RELATORIO_VISTORIA("Relatório de vistoria", false), AUTORIZACAO("Autorização", false),
    DOCUMENTO_OBRA("Documento de obra", false), REGISTRO_MANUTENCAO("Registro de manutenção", false),
    COMPROVANTE("Comprovante", false), OUTRO("Outro documento", false);

    private final String rotulo;
    private final boolean soImagem;

    CategoriaArquivo(String rotulo, boolean soImagem) { this.rotulo = rotulo; this.soImagem = soImagem; }

    public String getRotulo() { return rotulo; }

    /** Fotos aceitam so imagens; documentos aceitam imagens e PDF. */
    public boolean isSoImagem() { return soImagem; }
}

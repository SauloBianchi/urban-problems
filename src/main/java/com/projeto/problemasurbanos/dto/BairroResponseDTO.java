package com.projeto.problemasurbanos.dto;

import com.projeto.problemasurbanos.entity.Bairro;

public class BairroResponseDTO {

    private final Long id;
    private final String nome;
    private final String regiao;
    private final String descricao;
    private final String referencia;
    private final String informacoes;
    private final Double latitude;
    private final Double longitude;
    private final boolean ativo;
    private final long ocorrenciasAbertas;
    private final long ocorrenciasTotal;

    public BairroResponseDTO(Bairro b, long ocorrenciasAbertas, long ocorrenciasTotal) {
        this.id = b.getId();
        this.nome = b.getNome();
        this.regiao = b.getRegiao();
        this.descricao = b.getDescricao();
        this.referencia = b.getReferencia();
        this.informacoes = b.getInformacoes();
        this.latitude = b.getLatitude();
        this.longitude = b.getLongitude();
        this.ativo = b.isAtivo();
        this.ocorrenciasAbertas = ocorrenciasAbertas;
        this.ocorrenciasTotal = ocorrenciasTotal;
    }

    public Long getId() { return id; }
    public String getNome() { return nome; }
    public String getRegiao() { return regiao; }
    public String getDescricao() { return descricao; }
    public String getReferencia() { return referencia; }
    public String getInformacoes() { return informacoes; }
    public Double getLatitude() { return latitude; }
    public Double getLongitude() { return longitude; }
    public boolean isAtivo() { return ativo; }
    public long getOcorrenciasAbertas() { return ocorrenciasAbertas; }
    public long getOcorrenciasTotal() { return ocorrenciasTotal; }
}

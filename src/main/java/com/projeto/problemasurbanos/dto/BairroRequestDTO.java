package com.projeto.problemasurbanos.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class BairroRequestDTO {

    @NotBlank(message = "O nome do bairro e obrigatorio")
    @Size(min = 2, max = 80, message = "O nome deve ter entre 2 e 80 caracteres")
    private String nome;

    @Size(max = 80, message = "A regiao deve ter no maximo 80 caracteres")
    private String regiao;

    @Size(max = 600, message = "A descricao deve ter no maximo 600 caracteres")
    private String descricao;

    @Size(max = 300, message = "A referencia geografica deve ter no maximo 300 caracteres")
    private String referencia;

    @Size(max = 2000, message = "As informacoes devem ter no maximo 2000 caracteres")
    private String informacoes;

    @DecimalMin(value = "-90.0", message = "Latitude deve estar entre -90 e 90")
    @DecimalMax(value = "90.0", message = "Latitude deve estar entre -90 e 90")
    private Double latitude;

    @DecimalMin(value = "-180.0", message = "Longitude deve estar entre -180 e 180")
    @DecimalMax(value = "180.0", message = "Longitude deve estar entre -180 e 180")
    private Double longitude;

    private static String limpa(String s) { return (s == null || s.isBlank()) ? null : s.trim(); }

    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome == null ? null : nome.trim(); }
    public String getRegiao() { return regiao; }
    public void setRegiao(String regiao) { this.regiao = limpa(regiao); }
    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = limpa(descricao); }
    public String getReferencia() { return referencia; }
    public void setReferencia(String referencia) { this.referencia = limpa(referencia); }
    public String getInformacoes() { return informacoes; }
    public void setInformacoes(String informacoes) { this.informacoes = limpa(informacoes); }
    public Double getLatitude() { return latitude; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }
    public Double getLongitude() { return longitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }
}

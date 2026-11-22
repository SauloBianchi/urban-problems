package com.projeto.problemasurbanos.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** O que a pessoa ja informou ao registrar uma ocorrencia (para procurar parecidas). So categoria e obrigatoria. */
public class DuplicadoRequestDTO {

    @NotBlank(message = "Informe a categoria")
    @Size(max = 50, message = "A categoria deve ter no maximo 50 caracteres")
    private String categoria;

    @DecimalMin(value = "-90.0", message = "Latitude deve estar entre -90 e 90")
    @DecimalMax(value = "90.0", message = "Latitude deve estar entre -90 e 90")
    private Double latitude;

    @DecimalMin(value = "-180.0", message = "Longitude deve estar entre -180 e 180")
    @DecimalMax(value = "180.0", message = "Longitude deve estar entre -180 e 180")
    private Double longitude;

    @Size(max = 255, message = "O endereco deve ter no maximo 255 caracteres")
    private String localizacao;

    @Size(max = 1000, message = "A descricao deve ter no maximo 1000 caracteres")
    private String descricao;

    public String getCategoria() { return categoria; }
    public void setCategoria(String categoria) { this.categoria = categoria == null ? null : categoria.trim(); }
    public Double getLatitude() { return latitude; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }
    public Double getLongitude() { return longitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }
    public String getLocalizacao() { return localizacao; }
    public void setLocalizacao(String localizacao) { this.localizacao = localizacao == null ? null : localizacao.trim(); }
    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = descricao == null ? null : descricao.trim(); }
}

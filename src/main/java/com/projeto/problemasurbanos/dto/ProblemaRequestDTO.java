package com.projeto.problemasurbanos.dto;

import com.projeto.problemasurbanos.entity.Prioridade;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class ProblemaRequestDTO {

    // Opcional: se vier vazio o sistema gera. Quando informado, precisa ser unico.
    @Pattern(regexp = "^[A-Za-z0-9\\-]{3,30}$", message = "O codigo deve ter de 3 a 30 caracteres (letras, numeros e hifen)")
    private String codigo;

    @NotBlank(message = "A categoria e obrigatoria")
    @Size(max = 40, message = "Categoria invalida")
    private String categoria;

    @NotBlank(message = "A localizacao e obrigatoria")
    @Size(max = 255, message = "A localizacao deve ter no maximo 255 caracteres")
    private String localizacao;

    @Size(max = 255, message = "O complemento deve ter no maximo 255 caracteres")
    private String complemento;

    @DecimalMin(value = "-90.0", message = "Latitude deve estar entre -90 e 90")
    @DecimalMax(value = "90.0", message = "Latitude deve estar entre -90 e 90")
    private Double latitude;

    @jakarta.validation.constraints.Size(max = 80, message = "Bairro deve ter no maximo 80 caracteres")
    private String bairro;

    @DecimalMin(value = "-180.0", message = "Longitude deve estar entre -180 e 180")
    @DecimalMax(value = "180.0", message = "Longitude deve estar entre -180 e 180")
    private Double longitude;

    @NotBlank(message = "A descricao e obrigatoria")
    @Size(min = 10, max = 1000, message = "A descricao deve ter entre 10 e 1000 caracteres")
    private String descricao;

    @NotNull(message = "A prioridade e obrigatoria")
    private Prioridade prioridade;

    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) {
        this.codigo = (codigo == null || codigo.isBlank()) ? null : codigo.trim().toUpperCase();
    }
    public String getCategoria() { return categoria; }
    public void setCategoria(String categoria) { this.categoria = categoria == null ? null : categoria.trim().toUpperCase(); }

    public String getLocalizacao() { return localizacao; }
    public void setLocalizacao(String localizacao) { this.localizacao = localizacao; }

    public String getComplemento() { return complemento; }
    public void setComplemento(String complemento) { this.complemento = complemento; }

    public String getBairro() { return bairro; }
    public void setBairro(String bairro) { this.bairro = (bairro == null || bairro.isBlank()) ? null : bairro.trim(); }
    public Double getLatitude() { return latitude; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }

    public Double getLongitude() { return longitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }

    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = descricao; }

    public Prioridade getPrioridade() { return prioridade; }
    public void setPrioridade(Prioridade prioridade) { this.prioridade = prioridade; }
}

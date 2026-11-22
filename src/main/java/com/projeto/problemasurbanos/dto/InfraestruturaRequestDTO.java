package com.projeto.problemasurbanos.dto;

import com.projeto.problemasurbanos.entity.Conservacao;
import com.projeto.problemasurbanos.entity.TipoInfraestrutura;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class InfraestruturaRequestDTO {

    // Opcional na criacao (vazio = o sistema gera, ex.: POSTE-0001). Ignorado na edicao: o codigo nao muda.
    @Pattern(regexp = "^[A-Z0-9][A-Z0-9-]{2,29}$", message = "O codigo deve ter de 3 a 30 letras, numeros ou hifens")
    private String codigo;

    @NotNull(message = "Informe o tipo da infraestrutura")
    private TipoInfraestrutura tipo;

    @Size(max = 1000, message = "A descricao deve ter no maximo 1000 caracteres")
    private String descricao;

    @Size(max = 200, message = "O endereco deve ter no maximo 200 caracteres")
    private String endereco;

    private Long bairroId;

    @DecimalMin(value = "-90.0", message = "Latitude deve estar entre -90 e 90")
    @DecimalMax(value = "90.0", message = "Latitude deve estar entre -90 e 90")
    private Double latitude;

    @DecimalMin(value = "-180.0", message = "Longitude deve estar entre -180 e 180")
    @DecimalMax(value = "180.0", message = "Longitude deve estar entre -180 e 180")
    private Double longitude;

    private Conservacao conservacao;

    private static String limpa(String s) { return (s == null || s.isBlank()) ? null : s.trim(); }

    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { String c = limpa(codigo); this.codigo = c == null ? null : c.toUpperCase(); }
    public TipoInfraestrutura getTipo() { return tipo; }
    public void setTipo(TipoInfraestrutura tipo) { this.tipo = tipo; }
    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = limpa(descricao); }
    public String getEndereco() { return endereco; }
    public void setEndereco(String endereco) { this.endereco = limpa(endereco); }
    public Long getBairroId() { return bairroId; }
    public void setBairroId(Long bairroId) { this.bairroId = bairroId; }
    public Double getLatitude() { return latitude; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }
    public Double getLongitude() { return longitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }
    public Conservacao getConservacao() { return conservacao; }
    public void setConservacao(Conservacao conservacao) { this.conservacao = conservacao; }
}

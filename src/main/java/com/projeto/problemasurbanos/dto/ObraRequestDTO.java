package com.projeto.problemasurbanos.dto;

import com.projeto.problemasurbanos.entity.StatusObra;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public class ObraRequestDTO {

    @NotBlank(message = "O titulo e obrigatorio")
    @Size(min = 3, max = 150, message = "O titulo deve ter entre 3 e 150 caracteres")
    private String titulo;

    @Size(max = 2000, message = "A descricao deve ter no maximo 2000 caracteres")
    private String descricao;

    // So no cadastro: PLANEJADA (padrao) ou EM_ANDAMENTO. Depois, o status muda so pelas atualizacoes da obra.
    private StatusObra statusInicial;

    private Long bairroId;

    @Size(max = 200, message = "O endereco deve ter no maximo 200 caracteres")
    private String endereco;

    @DecimalMin(value = "-90.0", message = "Latitude deve estar entre -90 e 90")
    @DecimalMax(value = "90.0", message = "Latitude deve estar entre -90 e 90")
    private Double latitude;

    @DecimalMin(value = "-180.0", message = "Longitude deve estar entre -180 e 180")
    @DecimalMax(value = "180.0", message = "Longitude deve estar entre -180 e 180")
    private Double longitude;

    private Long secretariaId;
    private Long equipeId;
    private LocalDate dataInicio;
    private LocalDate previsaoConclusao;

    // Ausente = publica
    private Boolean publica;

    private static String limpa(String s) { return (s == null || s.isBlank()) ? null : s.trim(); }

    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo == null ? null : titulo.trim(); }
    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = limpa(descricao); }
    public StatusObra getStatusInicial() { return statusInicial; }
    public void setStatusInicial(StatusObra statusInicial) { this.statusInicial = statusInicial; }
    public Long getBairroId() { return bairroId; }
    public void setBairroId(Long bairroId) { this.bairroId = bairroId; }
    public String getEndereco() { return endereco; }
    public void setEndereco(String endereco) { this.endereco = limpa(endereco); }
    public Double getLatitude() { return latitude; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }
    public Double getLongitude() { return longitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }
    public Long getSecretariaId() { return secretariaId; }
    public void setSecretariaId(Long secretariaId) { this.secretariaId = secretariaId; }
    public Long getEquipeId() { return equipeId; }
    public void setEquipeId(Long equipeId) { this.equipeId = equipeId; }
    public LocalDate getDataInicio() { return dataInicio; }
    public void setDataInicio(LocalDate dataInicio) { this.dataInicio = dataInicio; }
    public LocalDate getPrevisaoConclusao() { return previsaoConclusao; }
    public void setPrevisaoConclusao(LocalDate previsaoConclusao) { this.previsaoConclusao = previsaoConclusao; }
    public Boolean getPublica() { return publica; }
    public void setPublica(Boolean publica) { this.publica = publica; }
}

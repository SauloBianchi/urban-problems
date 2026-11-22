package com.projeto.problemasurbanos.dto;

import com.projeto.problemasurbanos.entity.CategoriaEquipamento;
import com.projeto.problemasurbanos.entity.Conservacao;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class EquipamentoRequestDTO {

    @NotBlank(message = "O nome e obrigatorio")
    @Size(min = 3, max = 120, message = "O nome deve ter entre 3 e 120 caracteres")
    private String nome;

    @NotNull(message = "Informe a categoria do equipamento")
    private CategoriaEquipamento categoria;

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

    @Size(max = 200, message = "O horario deve ter no maximo 200 caracteres")
    private String horarioFuncionamento;

    @Size(max = 1000, message = "As informacoes devem ter no maximo 1000 caracteres")
    private String informacoes;

    private Long secretariaId;

    private static String limpa(String s) { return (s == null || s.isBlank()) ? null : s.trim(); }

    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome == null ? null : nome.trim(); }
    public CategoriaEquipamento getCategoria() { return categoria; }
    public void setCategoria(CategoriaEquipamento categoria) { this.categoria = categoria; }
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
    public String getHorarioFuncionamento() { return horarioFuncionamento; }
    public void setHorarioFuncionamento(String horarioFuncionamento) { this.horarioFuncionamento = limpa(horarioFuncionamento); }
    public String getInformacoes() { return informacoes; }
    public void setInformacoes(String informacoes) { this.informacoes = limpa(informacoes); }
    public Long getSecretariaId() { return secretariaId; }
    public void setSecretariaId(Long secretariaId) { this.secretariaId = secretariaId; }
}

package com.projeto.problemasurbanos.dto;

import com.projeto.problemasurbanos.entity.CategoriaAviso;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

public class AvisoRequestDTO {

    @NotBlank(message = "Informe o titulo do aviso")
    @Size(min = 3, max = 150, message = "O titulo deve ter entre 3 e 150 caracteres")
    private String titulo;

    @NotBlank(message = "Informe a descricao do aviso")
    @Size(min = 5, max = 2000, message = "A descricao deve ter entre 5 e 2000 caracteres")
    private String descricao;

    @NotNull(message = "Informe a categoria do aviso")
    private CategoriaAviso categoria;

    // Vazio = cidade toda
    private List<Long> bairroIds;

    // Sem inicio = hoje; sem fim = vale ate despublicar
    private LocalDate inicio;
    private LocalDate fim;

    private Boolean publicado;
    private Long secretariaId;
    private Long obraId;
    private Long servicoId;

    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo == null ? null : titulo.trim(); }
    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = descricao == null ? null : descricao.trim(); }
    public CategoriaAviso getCategoria() { return categoria; }
    public void setCategoria(CategoriaAviso categoria) { this.categoria = categoria; }
    public List<Long> getBairroIds() { return bairroIds; }
    public void setBairroIds(List<Long> bairroIds) { this.bairroIds = bairroIds; }
    public LocalDate getInicio() { return inicio; }
    public void setInicio(LocalDate inicio) { this.inicio = inicio; }
    public LocalDate getFim() { return fim; }
    public void setFim(LocalDate fim) { this.fim = fim; }
    public Boolean getPublicado() { return publicado; }
    public void setPublicado(Boolean publicado) { this.publicado = publicado; }
    public Long getSecretariaId() { return secretariaId; }
    public void setSecretariaId(Long secretariaId) { this.secretariaId = secretariaId; }
    public Long getObraId() { return obraId; }
    public void setObraId(Long obraId) { this.obraId = obraId; }
    public Long getServicoId() { return servicoId; }
    public void setServicoId(Long servicoId) { this.servicoId = servicoId; }
}

package com.projeto.problemasurbanos.dto;

import com.projeto.problemasurbanos.entity.Prioridade;
import com.projeto.problemasurbanos.entity.TipoAtividade;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public class AtividadeRequestDTO {

    @NotBlank(message = "Informe o titulo da atividade")
    @Size(min = 3, max = 150, message = "O titulo deve ter entre 3 e 150 caracteres")
    private String titulo;

    @NotNull(message = "Informe o tipo da atividade")
    private TipoAtividade tipo;

    @Size(max = 1000, message = "A descricao deve ter no maximo 1000 caracteres")
    private String descricao;

    @Size(max = 100, message = "O responsavel deve ter no maximo 100 caracteres")
    private String responsavel;

    private Long equipeId;
    private Long secretariaId;
    private Long bairroId;

    @Size(max = 200, message = "O local deve ter no maximo 200 caracteres")
    private String local;

    @NotNull(message = "Informe a data prevista")
    private LocalDate dataPrevista;

    private LocalDate prazo;

    // Sem prioridade = media
    private Prioridade prioridade;

    @Size(max = 500, message = "As observacoes devem ter no maximo 500 caracteres")
    private String observacoes;

    // Sem valor = publica (moradores veem)
    private Boolean publica;

    private static String limpa(String s) { return (s == null || s.isBlank()) ? null : s.trim(); }

    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo == null ? null : titulo.trim(); }
    public TipoAtividade getTipo() { return tipo; }
    public void setTipo(TipoAtividade tipo) { this.tipo = tipo; }
    public String getDescricao() { return descricao; }
    public void setDescricao(String v) { this.descricao = limpa(v); }
    public String getResponsavel() { return responsavel; }
    public void setResponsavel(String v) { this.responsavel = limpa(v); }
    public Long getEquipeId() { return equipeId; }
    public void setEquipeId(Long equipeId) { this.equipeId = equipeId; }
    public Long getSecretariaId() { return secretariaId; }
    public void setSecretariaId(Long secretariaId) { this.secretariaId = secretariaId; }
    public Long getBairroId() { return bairroId; }
    public void setBairroId(Long bairroId) { this.bairroId = bairroId; }
    public String getLocal() { return local; }
    public void setLocal(String v) { this.local = limpa(v); }
    public LocalDate getDataPrevista() { return dataPrevista; }
    public void setDataPrevista(LocalDate dataPrevista) { this.dataPrevista = dataPrevista; }
    public LocalDate getPrazo() { return prazo; }
    public void setPrazo(LocalDate prazo) { this.prazo = prazo; }
    public Prioridade getPrioridade() { return prioridade; }
    public void setPrioridade(Prioridade prioridade) { this.prioridade = prioridade; }
    public String getObservacoes() { return observacoes; }
    public void setObservacoes(String v) { this.observacoes = limpa(v); }
    public Boolean getPublica() { return publica; }
    public void setPublica(Boolean publica) { this.publica = publica; }
}

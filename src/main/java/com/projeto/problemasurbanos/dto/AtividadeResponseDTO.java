package com.projeto.problemasurbanos.dto;

import com.projeto.problemasurbanos.entity.AtividadeProgramada;
import com.projeto.problemasurbanos.entity.Prioridade;
import com.projeto.problemasurbanos.entity.SituacaoAtividade;
import com.projeto.problemasurbanos.entity.TipoAtividade;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class AtividadeResponseDTO {

    private final Long id;
    private final String titulo;
    private final TipoAtividade tipo;
    private final String tipoRotulo;
    private final String descricao;
    private final Long bairroId;
    private final String bairroNome;
    private final String local;
    private final Long secretariaId;
    private final String secretariaNome;
    private final LocalDate dataPrevista;
    private final LocalDate prazo;
    private final Prioridade prioridade;
    private final SituacaoAtividade situacao;
    private final String situacaoRotulo;
    private final boolean atrasada;
    private final boolean publica;
    private final LocalDateTime concluidaEm;
    // So para a equipe (nulos para morador)
    private final String responsavel;
    private final Long equipeId;
    private final String equipeNome;
    private final String observacoes;
    private final String autor;

    public AtividadeResponseDTO(AtividadeProgramada a, boolean equipe, LocalDate hoje) {
        this.id = a.getId();
        this.titulo = a.getTitulo();
        this.tipo = a.getTipo();
        this.tipoRotulo = a.getTipo().getRotulo();
        this.descricao = a.getDescricao();
        this.bairroId = a.getBairro() != null ? a.getBairro().getId() : null;
        this.bairroNome = a.getBairro() != null ? a.getBairro().getNome() : null;
        this.local = a.getLocal();
        this.secretariaId = a.getSecretaria() != null ? a.getSecretaria().getId() : null;
        this.secretariaNome = a.getSecretaria() != null ? a.getSecretaria().getNome() : null;
        this.dataPrevista = a.getDataPrevista();
        this.prazo = a.getPrazo();
        this.prioridade = a.getPrioridade();
        this.situacao = a.getSituacao();
        this.situacaoRotulo = a.getSituacao().getRotulo();
        this.atrasada = a.isAtrasada(hoje);
        this.publica = a.isPublica();
        this.concluidaEm = a.getConcluidaEm();
        this.responsavel = equipe ? a.getResponsavel() : null;
        this.equipeId = equipe && a.getEquipe() != null ? a.getEquipe().getId() : null;
        this.equipeNome = equipe && a.getEquipe() != null ? a.getEquipe().getNome() : null;
        this.observacoes = equipe ? a.getObservacoes() : null;
        this.autor = equipe ? a.getAutor() : null;
    }

    public Long getId() { return id; }
    public String getTitulo() { return titulo; }
    public TipoAtividade getTipo() { return tipo; }
    public String getTipoRotulo() { return tipoRotulo; }
    public String getDescricao() { return descricao; }
    public Long getBairroId() { return bairroId; }
    public String getBairroNome() { return bairroNome; }
    public String getLocal() { return local; }
    public Long getSecretariaId() { return secretariaId; }
    public String getSecretariaNome() { return secretariaNome; }
    public LocalDate getDataPrevista() { return dataPrevista; }
    public LocalDate getPrazo() { return prazo; }
    public Prioridade getPrioridade() { return prioridade; }
    public SituacaoAtividade getSituacao() { return situacao; }
    public String getSituacaoRotulo() { return situacaoRotulo; }
    public boolean isAtrasada() { return atrasada; }
    public boolean isPublica() { return publica; }
    public LocalDateTime getConcluidaEm() { return concluidaEm; }
    public String getResponsavel() { return responsavel; }
    public Long getEquipeId() { return equipeId; }
    public String getEquipeNome() { return equipeNome; }
    public String getObservacoes() { return observacoes; }
    public String getAutor() { return autor; }
}

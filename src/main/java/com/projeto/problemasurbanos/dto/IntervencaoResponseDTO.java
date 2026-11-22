package com.projeto.problemasurbanos.dto;

import com.projeto.problemasurbanos.entity.Intervencao;
import com.projeto.problemasurbanos.entity.TipoIntervencao;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class IntervencaoResponseDTO {

    private final Long id;
    private final Long infraestruturaId;
    private final String infraestruturaCodigo;
    private final Long obraId;
    private final String obraTitulo;
    private final Long solicitacaoId;
    private final String solicitacaoCodigo;
    private final LocalDate data;
    private final TipoIntervencao tipo;
    private final String tipoRotulo;
    private final String descricao;
    private final Long equipeId;
    private final String equipeNome;
    private final String autor;
    private final LocalDateTime criadaEm;

    public IntervencaoResponseDTO(Intervencao i) {
        this.id = i.getId();
        this.infraestruturaId = i.getInfraestrutura().getId();
        this.infraestruturaCodigo = i.getInfraestrutura().getCodigo();
        this.obraId = i.getObra() != null ? i.getObra().getId() : null;
        this.obraTitulo = i.getObra() != null ? i.getObra().getTitulo() : null;
        this.solicitacaoId = i.getSolicitacao() != null ? i.getSolicitacao().getId() : null;
        this.solicitacaoCodigo = i.getSolicitacao() != null ? String.format("#URB-%04d", i.getSolicitacao().getId()) : null;
        this.data = i.getData();
        this.tipo = i.getTipo();
        this.tipoRotulo = i.getTipo().getRotulo();
        this.descricao = i.getDescricao();
        this.equipeId = i.getEquipe() != null ? i.getEquipe().getId() : null;
        this.equipeNome = i.getEquipe() != null ? i.getEquipe().getNome() : null;
        this.autor = i.getAutor();
        this.criadaEm = i.getCriadaEm();
    }

    public Long getId() { return id; }
    public Long getInfraestruturaId() { return infraestruturaId; }
    public String getInfraestruturaCodigo() { return infraestruturaCodigo; }
    public Long getObraId() { return obraId; }
    public String getObraTitulo() { return obraTitulo; }
    public Long getSolicitacaoId() { return solicitacaoId; }
    public String getSolicitacaoCodigo() { return solicitacaoCodigo; }
    public LocalDate getData() { return data; }
    public TipoIntervencao getTipo() { return tipo; }
    public String getTipoRotulo() { return tipoRotulo; }
    public String getDescricao() { return descricao; }
    public Long getEquipeId() { return equipeId; }
    public String getEquipeNome() { return equipeNome; }
    public String getAutor() { return autor; }
    public LocalDateTime getCriadaEm() { return criadaEm; }
}

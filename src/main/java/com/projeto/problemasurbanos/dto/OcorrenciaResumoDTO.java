package com.projeto.problemasurbanos.dto;

import com.projeto.problemasurbanos.entity.Prioridade;
import com.projeto.problemasurbanos.entity.Solicitacao;
import com.projeto.problemasurbanos.entity.StatusSolicitacao;

import java.time.LocalDate;
import java.time.LocalDateTime;

// Resumo de uma ocorrencia para a ficha da infraestrutura. Nao traz dados da pessoa que abriu.
public class OcorrenciaResumoDTO {

    private final Long id;
    private final String codigo;
    private final String categoria;
    private final String localizacao;
    private final Prioridade prioridade;
    private final StatusSolicitacao status;
    private final LocalDateTime dataAbertura;
    private final LocalDate prazo;
    private final Long infraestruturaId;
    private final String infraestruturaCodigo;

    public OcorrenciaResumoDTO(Solicitacao s) {
        this.id = s.getId();
        this.codigo = String.format("#URB-%04d", s.getId());
        this.categoria = s.getProblema().getCategoria();
        this.localizacao = s.getProblema().getLocalizacao();
        this.prioridade = s.getProblema().getPrioridade();
        this.status = s.getStatus();
        this.dataAbertura = s.getDataAbertura();
        this.prazo = s.getPrazo();
        this.infraestruturaId = s.getInfraestrutura() != null ? s.getInfraestrutura().getId() : null;
        this.infraestruturaCodigo = s.getInfraestrutura() != null ? s.getInfraestrutura().getCodigo() : null;
    }

    public Long getId() { return id; }
    public String getCodigo() { return codigo; }
    public String getCategoria() { return categoria; }
    public String getLocalizacao() { return localizacao; }
    public Prioridade getPrioridade() { return prioridade; }
    public StatusSolicitacao getStatus() { return status; }
    public LocalDateTime getDataAbertura() { return dataAbertura; }
    public LocalDate getPrazo() { return prazo; }
    public Long getInfraestruturaId() { return infraestruturaId; }
    public String getInfraestruturaCodigo() { return infraestruturaCodigo; }
}

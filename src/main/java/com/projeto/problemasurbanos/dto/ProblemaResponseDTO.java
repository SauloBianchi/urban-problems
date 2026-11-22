package com.projeto.problemasurbanos.dto;

import com.projeto.problemasurbanos.entity.Prioridade;
import com.projeto.problemasurbanos.entity.Problema;
import java.time.LocalDate;

public class ProblemaResponseDTO {

    private Long id;
    private String codigo;
    private String categoria;
    private String localizacao;
    private String complemento;
    private Double latitude;
    private String bairro;
    private Long bairroId;
    private Double longitude;
    private String descricao;
    private Prioridade prioridade;
    private LocalDate dataRegistro;

    public ProblemaResponseDTO(Problema problema) {
        this.id = problema.getId();
        this.codigo = problema.getCodigo();
        this.categoria = problema.getCategoria();
        this.localizacao = problema.getLocalizacao();
        this.complemento = problema.getComplemento();
        this.latitude = problema.getLatitude();
        this.bairro = problema.getBairro();
        this.bairroId = problema.getBairroOficial() != null ? problema.getBairroOficial().getId() : null;
        this.longitude = problema.getLongitude();
        this.descricao = problema.getDescricao();
        this.prioridade = problema.getPrioridade();
        this.dataRegistro = problema.getDataRegistro();
    }

    public Long getId() { return id; }
    public String getCodigo() { return codigo; }
    public String getCategoria() { return categoria; }
    public String getLocalizacao() { return localizacao; }
    public String getComplemento() { return complemento; }
    public String getBairro() { return bairro; }
    public Long getBairroId() { return bairroId; }
    public Double getLatitude() { return latitude; }
    public Double getLongitude() { return longitude; }
    public String getDescricao() { return descricao; }
    public Prioridade getPrioridade() { return prioridade; }
    public LocalDate getDataRegistro() { return dataRegistro; }
}

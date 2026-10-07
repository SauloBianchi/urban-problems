package com.projeto.problemasurbanos.dto;

import com.projeto.problemasurbanos.entity.CategoriaProblema;
import com.projeto.problemasurbanos.entity.Prioridade;
import com.projeto.problemasurbanos.entity.Problema;
import java.time.LocalDate;

public class ProblemaResponseDTO {

    private Long id;
    private CategoriaProblema categoria;
    private String localizacao;
    private String complemento;
    private Double latitude;
    private Double longitude;
    private String descricao;
    private Prioridade prioridade;
    private LocalDate dataRegistro;

    public ProblemaResponseDTO(Problema problema) {
        this.id = problema.getId();
        this.categoria = problema.getCategoria();
        this.localizacao = problema.getLocalizacao();
        this.complemento = problema.getComplemento();
        this.latitude = problema.getLatitude();
        this.longitude = problema.getLongitude();
        this.descricao = problema.getDescricao();
        this.prioridade = problema.getPrioridade();
        this.dataRegistro = problema.getDataRegistro();
    }

    public Long getId() { return id; }
    public CategoriaProblema getCategoria() { return categoria; }
    public String getLocalizacao() { return localizacao; }
    public String getComplemento() { return complemento; }
    public Double getLatitude() { return latitude; }
    public Double getLongitude() { return longitude; }
    public String getDescricao() { return descricao; }
    public Prioridade getPrioridade() { return prioridade; }
    public LocalDate getDataRegistro() { return dataRegistro; }
}

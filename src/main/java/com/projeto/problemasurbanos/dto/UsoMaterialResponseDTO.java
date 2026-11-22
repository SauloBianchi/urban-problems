package com.projeto.problemasurbanos.dto;

import com.projeto.problemasurbanos.entity.Intervencao;
import com.projeto.problemasurbanos.entity.UsoMaterial;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class UsoMaterialResponseDTO {

    private static final java.time.format.DateTimeFormatter DIA = java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final Long id;
    private final String material;
    private final BigDecimal quantidade;
    private final String unidade;
    private final BigDecimal custoUnitario;
    private final BigDecimal custoTotal;
    private final LocalDate dataUtilizacao;
    private final Long obraId;
    private final String obraTitulo;
    private final Long intervencaoId;
    private final String intervencaoResumo;
    private final Long infraestruturaId;
    private final String infraestruturaCodigo;
    private final String bairroNome;
    private final Long equipeId;
    private final String equipeNome;
    private final String observacoes;
    private final String autor;
    private final LocalDateTime criadoEm;

    public UsoMaterialResponseDTO(UsoMaterial u) {
        Intervencao iv = u.getIntervencao();
        this.id = u.getId();
        this.material = u.getMaterial();
        this.quantidade = u.getQuantidade();
        this.unidade = u.getUnidade();
        this.custoUnitario = u.getCustoUnitario();
        this.custoTotal = u.getCustoTotal();
        this.dataUtilizacao = u.getDataUtilizacao();
        this.obraId = u.getObra() != null ? u.getObra().getId() : null;
        this.obraTitulo = u.getObra() != null ? u.getObra().getTitulo() : null;
        this.intervencaoId = iv != null ? iv.getId() : null;
        this.intervencaoResumo = iv != null ? iv.getTipo().getRotulo() + " em " + iv.getData().format(DIA) + " (" + iv.getInfraestrutura().getCodigo() + ")" : null;
        this.infraestruturaId = iv != null ? iv.getInfraestrutura().getId() : null;
        this.infraestruturaCodigo = iv != null ? iv.getInfraestrutura().getCodigo() : null;
        // Bairro: o da obra; se a obra nao tiver (ou nao houver obra), o da infraestrutura da intervencao
        String bairro = null;
        if (u.getObra() != null && u.getObra().getBairro() != null) {
            bairro = u.getObra().getBairro().getNome();
        } else if (iv != null && iv.getInfraestrutura().getBairro() != null) {
            bairro = iv.getInfraestrutura().getBairro().getNome();
        }
        this.bairroNome = bairro;
        this.equipeId = u.getEquipe() != null ? u.getEquipe().getId() : null;
        this.equipeNome = u.getEquipe() != null ? u.getEquipe().getNome() : null;
        this.observacoes = u.getObservacoes();
        this.autor = u.getAutor();
        this.criadoEm = u.getCriadoEm();
    }

    public Long getId() { return id; }
    public String getMaterial() { return material; }
    public BigDecimal getQuantidade() { return quantidade; }
    public String getUnidade() { return unidade; }
    public BigDecimal getCustoUnitario() { return custoUnitario; }
    public BigDecimal getCustoTotal() { return custoTotal; }
    public LocalDate getDataUtilizacao() { return dataUtilizacao; }
    public Long getObraId() { return obraId; }
    public String getObraTitulo() { return obraTitulo; }
    public Long getIntervencaoId() { return intervencaoId; }
    public String getIntervencaoResumo() { return intervencaoResumo; }
    public Long getInfraestruturaId() { return infraestruturaId; }
    public String getInfraestruturaCodigo() { return infraestruturaCodigo; }
    public String getBairroNome() { return bairroNome; }
    public Long getEquipeId() { return equipeId; }
    public String getEquipeNome() { return equipeNome; }
    public String getObservacoes() { return observacoes; }
    public String getAutor() { return autor; }
    public LocalDateTime getCriadoEm() { return criadoEm; }
}

package com.projeto.problemasurbanos.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "problemas")
public class Problema {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Codigo unico do problema (ex: "PRB-7K2M9Q"); a equipe pode informar o seu, senao o sistema gera.
    // Fica anulavel no banco so para nao quebrar bases antigas; o Service sempre preenche.
    @Column(unique = true, length = 30)
    private String codigo;

    // Codigo da Categoria (ex: "BURACO"); a lista de categorias e editavel pela equipe
    @Column(nullable = false, length = 40)
    private String categoria;

    @Column(nullable = false)
    private String localizacao; // endereco / logradouro

    // Ponto de referencia (ex: "Em frente a farmacia") - opcional
    private String complemento;

    // Coordenadas do mapa (mira cartografica do layout) - opcionais
    private Double latitude;
    private Double longitude;

    // Bairro (opcional): usado nos indicadores por bairro. Vem do preenchimento do endereco, nunca e inventado.
    @Column(length = 80)
    private String bairro;

    // Preenchido quando o bairro informado corresponde a um bairro cadastrado (o nome em "bairro" passa a ser o oficial)
    @ManyToOne
    @JoinColumn(name = "bairro_id")
    private Bairro bairroOficial;

    @Column(nullable = false, length = 1000)
    private String descricao;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Prioridade prioridade;

    @Column(name = "data_registro", nullable = false, updatable = false)
    private LocalDate dataRegistro;

    @OneToMany(mappedBy = "problema")
    private List<Solicitacao> solicitacoes = new ArrayList<>();

    @PrePersist
    public void prePersist() {
        this.dataRegistro = LocalDate.now();
    }

    public Problema() {}

    // Getters e Setters

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }

    public String getCategoria() { return categoria; }
    public void setCategoria(String categoria) { this.categoria = categoria; }

    public String getLocalizacao() { return localizacao; }
    public void setLocalizacao(String localizacao) { this.localizacao = localizacao; }

    public String getComplemento() { return complemento; }
    public void setComplemento(String complemento) { this.complemento = complemento; }

    public Double getLatitude() { return latitude; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }
    public String getBairro() { return bairro; }
    public void setBairro(String bairro) { this.bairro = bairro; }
    public Bairro getBairroOficial() { return bairroOficial; }
    public void setBairroOficial(Bairro bairroOficial) { this.bairroOficial = bairroOficial; }

    public Double getLongitude() { return longitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }

    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = descricao; }

    public Prioridade getPrioridade() { return prioridade; }
    public void setPrioridade(Prioridade prioridade) { this.prioridade = prioridade; }

    public LocalDate getDataRegistro() { return dataRegistro; }
    public void setDataRegistro(LocalDate dataRegistro) { this.dataRegistro = dataRegistro; }

    public List<Solicitacao> getSolicitacoes() { return solicitacoes; }
    public void setSolicitacoes(List<Solicitacao> solicitacoes) { this.solicitacoes = solicitacoes; }
}

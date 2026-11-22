package com.projeto.problemasurbanos.entity;

import jakarta.persistence.*;

// Bairro/localidade cadastrado pela administracao. Liga cidadaos, ocorrencias e (nas proximas partes) equipamentos, obras e fiscalizacoes.
@Entity
@Table(name = "bairros")
public class Bairro {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 80)
    private String nome;

    // Regiao administrativa a que pertence (texto livre, ex.: "Regiao Central")
    @Column(length = 80)
    private String regiao;

    @Column(length = 600)
    private String descricao;

    // Limites ou referencias geograficas em texto (ex.: "entre a Av. X, o Rio Y e a Rua Z")
    @Column(length = 300)
    private String referencia;

    // Informacoes gerais mostradas ao cidadao na pagina "Meu bairro"
    @Column(length = 2000)
    private String informacoes;

    // Ponto central (opcional): usado para centralizar o mapa do bairro
    private Double latitude;
    private Double longitude;

    private boolean ativo = true;

    public Long getId() { return id; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public String getRegiao() { return regiao; }
    public void setRegiao(String regiao) { this.regiao = regiao; }
    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = descricao; }
    public String getReferencia() { return referencia; }
    public void setReferencia(String referencia) { this.referencia = referencia; }
    public String getInformacoes() { return informacoes; }
    public void setInformacoes(String informacoes) { this.informacoes = informacoes; }
    public Double getLatitude() { return latitude; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }
    public Double getLongitude() { return longitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }
    public boolean isAtivo() { return ativo; }
    public void setAtivo(boolean ativo) { this.ativo = ativo; }
}

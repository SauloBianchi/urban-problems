package com.projeto.problemasurbanos.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

// Elemento da infraestrutura urbana identificado por um codigo unico (poste, bueiro, trecho de via etc.).
// Itens em uso (com intervencoes ou ocorrencias) sao desativados, nao excluidos.
@Entity
@Table(name = "infraestruturas")
public class Infraestrutura {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Gerado (PREFIXO-0001) ou informado pela administracao; nao muda depois de criado
    @Column(nullable = false, unique = true, length = 30)
    private String codigo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TipoInfraestrutura tipo;

    @Column(length = 1000)
    private String descricao;

    @Column(length = 200)
    private String endereco;

    @ManyToOne
    @JoinColumn(name = "bairro_id")
    private Bairro bairro;

    private Double latitude;
    private Double longitude;

    // Opcional: quando nao informada, a tela mostra "Nao avaliada"
    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private Conservacao conservacao;

    private boolean ativo = true;

    @Column(nullable = false)
    private LocalDateTime criadaEm = LocalDateTime.now();

    private LocalDateTime atualizadaEm;

    @PreUpdate
    void aoAtualizar() { this.atualizadaEm = LocalDateTime.now(); }

    public Long getId() { return id; }
    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }
    public TipoInfraestrutura getTipo() { return tipo; }
    public void setTipo(TipoInfraestrutura tipo) { this.tipo = tipo; }
    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = descricao; }
    public String getEndereco() { return endereco; }
    public void setEndereco(String endereco) { this.endereco = endereco; }
    public Bairro getBairro() { return bairro; }
    public void setBairro(Bairro bairro) { this.bairro = bairro; }
    public Double getLatitude() { return latitude; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }
    public Double getLongitude() { return longitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }
    public Conservacao getConservacao() { return conservacao; }
    public void setConservacao(Conservacao conservacao) { this.conservacao = conservacao; }
    public boolean isAtivo() { return ativo; }
    public void setAtivo(boolean ativo) { this.ativo = ativo; }
    public LocalDateTime getCriadaEm() { return criadaEm; }
    public LocalDateTime getAtualizadaEm() { return atualizadaEm; }
}

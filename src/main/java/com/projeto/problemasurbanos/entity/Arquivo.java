package com.projeto.problemasurbanos.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

// Foto ou documento ligado a UMA entidade (equipamento, obra, infraestrutura ou fiscalizacao).
// Cada vinculo e uma chave estrangeira propria, para o banco garantir a integridade.
@Entity
@Table(name = "arquivos")
public class Arquivo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "equipamento_id")
    private Equipamento equipamento;

    @ManyToOne
    @JoinColumn(name = "obra_id")
    private Obra obra;

    @ManyToOne
    @JoinColumn(name = "infraestrutura_id")
    private Infraestrutura infraestrutura;

    @ManyToOne
    @JoinColumn(name = "fiscalizacao_id")
    private Fiscalizacao fiscalizacao;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private CategoriaArquivo categoria;

    @Column(nullable = false, length = 150)
    private String titulo;

    @Column(nullable = false, length = 150)
    private String nomeOriginal;

    // Nome do arquivo em disco (UUID + extensao): nunca o nome enviado pelo usuario
    @Column(nullable = false, unique = true, length = 80)
    private String arquivo;

    @Column(nullable = false, length = 100)
    private String tipoConteudo;

    private long tamanho;

    // Publico = visivel aos cidadaos (se a entidade tambem for visivel); interno = so a equipe
    private boolean publico = true;

    @Column(length = 100)
    private String enviadoPor;

    @Column(nullable = false)
    private LocalDateTime data = LocalDateTime.now();

    public Long getId() { return id; }
    public Equipamento getEquipamento() { return equipamento; }
    public void setEquipamento(Equipamento equipamento) { this.equipamento = equipamento; }
    public Obra getObra() { return obra; }
    public void setObra(Obra obra) { this.obra = obra; }
    public Infraestrutura getInfraestrutura() { return infraestrutura; }
    public void setInfraestrutura(Infraestrutura infraestrutura) { this.infraestrutura = infraestrutura; }
    public Fiscalizacao getFiscalizacao() { return fiscalizacao; }
    public void setFiscalizacao(Fiscalizacao fiscalizacao) { this.fiscalizacao = fiscalizacao; }
    public CategoriaArquivo getCategoria() { return categoria; }
    public void setCategoria(CategoriaArquivo categoria) { this.categoria = categoria; }
    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }
    public String getNomeOriginal() { return nomeOriginal; }
    public void setNomeOriginal(String nomeOriginal) { this.nomeOriginal = nomeOriginal; }
    public String getArquivo() { return arquivo; }
    public void setArquivo(String arquivo) { this.arquivo = arquivo; }
    public String getTipoConteudo() { return tipoConteudo; }
    public void setTipoConteudo(String tipoConteudo) { this.tipoConteudo = tipoConteudo; }
    public long getTamanho() { return tamanho; }
    public void setTamanho(long tamanho) { this.tamanho = tamanho; }
    public boolean isPublico() { return publico; }
    public void setPublico(boolean publico) { this.publico = publico; }
    public String getEnviadoPor() { return enviadoPor; }
    public void setEnviadoPor(String enviadoPor) { this.enviadoPor = enviadoPor; }
    public LocalDateTime getData() { return data; }
}

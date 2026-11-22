package com.projeto.problemasurbanos.entity;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

// Vistoria de fiscalizacao (modulo so da equipe). Fotos e documentos ficam em Arquivo (FK fiscalizacao_id); o historico em
// FiscalizacaoHistorico. Pode originar uma ocorrencia (solicitacao), criada pelo fluxo normal de registro.
@Entity
@Table(name = "fiscalizacoes")
public class Fiscalizacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDateTime dataHora;

    @Column(name = "local_texto", nullable = false, length = 200)
    private String local;

    @ManyToOne
    @JoinColumn(name = "bairro_id")
    private Bairro bairro;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TipoIrregularidade tipo;

    @Column(nullable = false, length = 2000)
    private String descricao;

    // Nome do fiscal responsavel (texto: o fiscal pode nao ter conta)
    @Column(nullable = false, length = 100)
    private String fiscal;

    @Column(length = 1000)
    private String providencias;

    private LocalDate prazoRegularizacao;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ResultadoFiscalizacao resultado = ResultadoFiscalizacao.PENDENTE;

    @ManyToOne
    @JoinColumn(name = "solicitacao_id")
    private Solicitacao solicitacao;

    @Column(length = 100)
    private String autor;

    @Column(nullable = false)
    private LocalDateTime criadaEm = LocalDateTime.now();

    private LocalDateTime atualizadaEm;

    @PreUpdate
    void aoAtualizar() { this.atualizadaEm = LocalDateTime.now(); }

    /** Indicador calculado: irregular e o prazo de regularizacao ja passou. */
    public boolean isPrazoVencido(LocalDate hoje) {
        return resultado == ResultadoFiscalizacao.IRREGULAR && prazoRegularizacao != null && prazoRegularizacao.isBefore(hoje);
    }

    public Long getId() { return id; }
    public LocalDateTime getDataHora() { return dataHora; }
    public void setDataHora(LocalDateTime dataHora) { this.dataHora = dataHora; }
    public String getLocal() { return local; }
    public void setLocal(String local) { this.local = local; }
    public Bairro getBairro() { return bairro; }
    public void setBairro(Bairro bairro) { this.bairro = bairro; }
    public TipoIrregularidade getTipo() { return tipo; }
    public void setTipo(TipoIrregularidade tipo) { this.tipo = tipo; }
    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = descricao; }
    public String getFiscal() { return fiscal; }
    public void setFiscal(String fiscal) { this.fiscal = fiscal; }
    public String getProvidencias() { return providencias; }
    public void setProvidencias(String providencias) { this.providencias = providencias; }
    public LocalDate getPrazoRegularizacao() { return prazoRegularizacao; }
    public void setPrazoRegularizacao(LocalDate prazoRegularizacao) { this.prazoRegularizacao = prazoRegularizacao; }
    public ResultadoFiscalizacao getResultado() { return resultado; }
    public void setResultado(ResultadoFiscalizacao resultado) { this.resultado = resultado; }
    public Solicitacao getSolicitacao() { return solicitacao; }
    public void setSolicitacao(Solicitacao solicitacao) { this.solicitacao = solicitacao; }
    public String getAutor() { return autor; }
    public void setAutor(String autor) { this.autor = autor; }
    public LocalDateTime getCriadaEm() { return criadaEm; }
    public LocalDateTime getAtualizadaEm() { return atualizadaEm; }
}

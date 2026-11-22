package com.projeto.problemasurbanos.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

// Foto anexada a uma solicitacao (o arquivo fica em disco, na pasta de uploads)
@Entity
@Table(name = "anexos")
public class Anexo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "solicitacao_id", nullable = false)
    private Solicitacao solicitacao;

    @Column(nullable = false, length = 80)
    private String arquivo; // nome gerado pelo servidor (UUID.ext), nunca o nome enviado

    @Column(nullable = false, length = 160)
    private String nomeOriginal;

    @Column(nullable = false, length = 40)
    private String contentType;

    private long tamanho;

    // "Antes" ou "depois" do atendimento: so a equipe marca (opcional)
    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private MomentoFoto momento;

    @Column(nullable = false)
    private LocalDateTime data = LocalDateTime.now();

    public Long getId() { return id; }
    public Solicitacao getSolicitacao() { return solicitacao; }
    public void setSolicitacao(Solicitacao solicitacao) { this.solicitacao = solicitacao; }
    public String getArquivo() { return arquivo; }
    public void setArquivo(String arquivo) { this.arquivo = arquivo; }
    public String getNomeOriginal() { return nomeOriginal; }
    public void setNomeOriginal(String nomeOriginal) { this.nomeOriginal = nomeOriginal; }
    public String getContentType() { return contentType; }
    public void setContentType(String contentType) { this.contentType = contentType; }
    public long getTamanho() { return tamanho; }
    public void setTamanho(long tamanho) { this.tamanho = tamanho; }
    public LocalDateTime getData() { return data; }

    public MomentoFoto getMomento() { return momento; }
    public void setMomento(MomentoFoto momento) { this.momento = momento; }
}

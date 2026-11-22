package com.projeto.problemasurbanos.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.BatchSize;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;

// Aviso ou interdicao para os moradores. Sem bairros = vale para a cidade toda. A situacao (rascunho, agendado,
// vigente, encerrado) e calculada de "publicado" e da vigencia, nunca gravada.
@Entity
@Table(name = "avisos")
public class Aviso {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String titulo;

    @Column(nullable = false, length = 2000)
    private String descricao;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private CategoriaAviso categoria;

    @ManyToMany
    @JoinTable(name = "aviso_bairros", joinColumns = @JoinColumn(name = "aviso_id"), inverseJoinColumns = @JoinColumn(name = "bairro_id"))
    @BatchSize(size = 50)
    private Set<Bairro> bairros = new LinkedHashSet<>();

    @Column(nullable = false)
    private LocalDate inicio;

    // Sem data final = vale ate a equipe despublicar
    private LocalDate fim;

    private boolean publicado;

    @ManyToOne
    @JoinColumn(name = "secretaria_id")
    private Secretaria secretaria;

    @ManyToOne
    @JoinColumn(name = "obra_id")
    private Obra obra;

    @ManyToOne
    @JoinColumn(name = "servico_id")
    private ServicoPublico servico;

    @Column(length = 100)
    private String autor;

    @Column(nullable = false)
    private LocalDateTime criadoEm = LocalDateTime.now();

    private LocalDateTime atualizadoEm;

    @PreUpdate
    void aoAtualizar() { this.atualizadoEm = LocalDateTime.now(); }

    public SituacaoAviso getSituacao(LocalDate hoje) { return SituacaoAviso.de(publicado, inicio, fim, hoje); }

    public Long getId() { return id; }
    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }
    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = descricao; }
    public CategoriaAviso getCategoria() { return categoria; }
    public void setCategoria(CategoriaAviso categoria) { this.categoria = categoria; }
    public Set<Bairro> getBairros() { return bairros; }
    public void setBairros(Set<Bairro> bairros) { this.bairros = bairros; }
    public LocalDate getInicio() { return inicio; }
    public void setInicio(LocalDate inicio) { this.inicio = inicio; }
    public LocalDate getFim() { return fim; }
    public void setFim(LocalDate fim) { this.fim = fim; }
    public boolean isPublicado() { return publicado; }
    public void setPublicado(boolean publicado) { this.publicado = publicado; }
    public Secretaria getSecretaria() { return secretaria; }
    public void setSecretaria(Secretaria secretaria) { this.secretaria = secretaria; }
    public Obra getObra() { return obra; }
    public void setObra(Obra obra) { this.obra = obra; }
    public ServicoPublico getServico() { return servico; }
    public void setServico(ServicoPublico servico) { this.servico = servico; }
    public String getAutor() { return autor; }
    public void setAutor(String autor) { this.autor = autor; }
    public LocalDateTime getCriadoEm() { return criadoEm; }
    public LocalDateTime getAtualizadoEm() { return atualizadoEm; }
}

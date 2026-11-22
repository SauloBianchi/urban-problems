package com.projeto.problemasurbanos.dto;

import com.projeto.problemasurbanos.entity.Aviso;
import com.projeto.problemasurbanos.entity.Bairro;
import com.projeto.problemasurbanos.entity.CategoriaAviso;
import com.projeto.problemasurbanos.entity.SituacaoAviso;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

public class AvisoResponseDTO {

    private final Long id;
    private final String titulo;
    private final String descricao;
    private final CategoriaAviso categoria;
    private final String categoriaRotulo;
    private final List<BairroRefDTO> bairros;
    private final boolean todaCidade;
    private final LocalDate inicio;
    private final LocalDate fim;
    private final boolean publicado;
    private final SituacaoAviso situacao;
    private final String situacaoRotulo;
    private final Long secretariaId;
    private final String secretariaNome;
    private final Long obraId;
    private final String obraTitulo;
    private final Long servicoId;
    private final String servicoNome;
    private final String autor;
    private final LocalDateTime criadoEm;

    // admin=false (morador): sem o nome de quem cadastrou, e a obra so aparece se for publica
    public AvisoResponseDTO(Aviso a, boolean admin, LocalDate hoje) {
        this.id = a.getId();
        this.titulo = a.getTitulo();
        this.descricao = a.getDescricao();
        this.categoria = a.getCategoria();
        this.categoriaRotulo = a.getCategoria().getRotulo();
        this.bairros = a.getBairros().stream().sorted(Comparator.comparing(Bairro::getNome, String.CASE_INSENSITIVE_ORDER))
                .map(b -> new BairroRefDTO(b.getId(), b.getNome())).toList();
        this.todaCidade = a.getBairros().isEmpty();
        this.inicio = a.getInicio();
        this.fim = a.getFim();
        this.publicado = a.isPublicado();
        SituacaoAviso s = a.getSituacao(hoje);
        this.situacao = s;
        this.situacaoRotulo = s.getRotulo();
        this.secretariaId = a.getSecretaria() != null ? a.getSecretaria().getId() : null;
        this.secretariaNome = a.getSecretaria() != null ? a.getSecretaria().getNome() : null;
        boolean mostraObra = a.getObra() != null && (admin || a.getObra().isPublica());
        this.obraId = mostraObra ? a.getObra().getId() : null;
        this.obraTitulo = mostraObra ? a.getObra().getTitulo() : null;
        this.servicoId = a.getServico() != null ? a.getServico().getId() : null;
        this.servicoNome = a.getServico() != null ? a.getServico().getNome() : null;
        this.autor = admin ? a.getAutor() : null;
        this.criadoEm = a.getCriadoEm();
    }

    public Long getId() { return id; }
    public String getTitulo() { return titulo; }
    public String getDescricao() { return descricao; }
    public CategoriaAviso getCategoria() { return categoria; }
    public String getCategoriaRotulo() { return categoriaRotulo; }
    public List<BairroRefDTO> getBairros() { return bairros; }
    public boolean isTodaCidade() { return todaCidade; }
    public LocalDate getInicio() { return inicio; }
    public LocalDate getFim() { return fim; }
    public boolean isPublicado() { return publicado; }
    public SituacaoAviso getSituacao() { return situacao; }
    public String getSituacaoRotulo() { return situacaoRotulo; }
    public Long getSecretariaId() { return secretariaId; }
    public String getSecretariaNome() { return secretariaNome; }
    public Long getObraId() { return obraId; }
    public String getObraTitulo() { return obraTitulo; }
    public Long getServicoId() { return servicoId; }
    public String getServicoNome() { return servicoNome; }
    public String getAutor() { return autor; }
    public LocalDateTime getCriadoEm() { return criadoEm; }
}

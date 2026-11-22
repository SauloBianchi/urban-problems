package com.projeto.problemasurbanos.dto;

import com.projeto.problemasurbanos.entity.Arquivo;
import com.projeto.problemasurbanos.entity.CategoriaArquivo;

import java.time.LocalDateTime;

// Arquivo da aba "Documentos": os dados do arquivo mais a entidade a que ele esta ligado
public class DocumentoResponseDTO {

    private final Long id;
    private final CategoriaArquivo categoria;
    private final String categoriaRotulo;
    private final String titulo;
    private final String nomeOriginal;
    private final String tipoConteudo;
    private final long tamanho;
    private final boolean publico;
    private final boolean imagem;
    private final String enviadoPor;
    private final LocalDateTime data;
    private final String url;
    private final String entidadeTipo;
    private final String entidadeTipoRotulo;
    private final Long entidadeId;
    private final String entidadeNome;

    public DocumentoResponseDTO(Arquivo a) {
        ArquivoResponseDTO base = new ArquivoResponseDTO(a);
        this.id = base.getId();
        this.categoria = base.getCategoria();
        this.categoriaRotulo = base.getCategoriaRotulo();
        this.titulo = base.getTitulo();
        this.nomeOriginal = base.getNomeOriginal();
        this.tipoConteudo = base.getTipoConteudo();
        this.tamanho = base.getTamanho();
        this.publico = base.isPublico();
        this.imagem = base.isImagem();
        this.enviadoPor = base.getEnviadoPor();
        this.data = base.getData();
        this.url = base.getUrl();
        if (a.getEquipamento() != null) {
            this.entidadeTipo = "EQUIPAMENTO"; this.entidadeTipoRotulo = "Equipamento";
            this.entidadeId = a.getEquipamento().getId(); this.entidadeNome = a.getEquipamento().getNome();
        } else if (a.getObra() != null) {
            this.entidadeTipo = "OBRA"; this.entidadeTipoRotulo = "Obra";
            this.entidadeId = a.getObra().getId(); this.entidadeNome = a.getObra().getTitulo();
        } else if (a.getInfraestrutura() != null) {
            this.entidadeTipo = "INFRAESTRUTURA"; this.entidadeTipoRotulo = "Infraestrutura";
            this.entidadeId = a.getInfraestrutura().getId(); this.entidadeNome = a.getInfraestrutura().getCodigo();
        } else if (a.getFiscalizacao() != null) {
            this.entidadeTipo = "FISCALIZACAO"; this.entidadeTipoRotulo = "Fiscalização";
            this.entidadeId = a.getFiscalizacao().getId(); this.entidadeNome = "Vistoria #" + a.getFiscalizacao().getId() + " · " + a.getFiscalizacao().getLocal();
        } else {
            this.entidadeTipo = null; this.entidadeTipoRotulo = null; this.entidadeId = null; this.entidadeNome = null;
        }
    }

    public Long getId() { return id; }
    public CategoriaArquivo getCategoria() { return categoria; }
    public String getCategoriaRotulo() { return categoriaRotulo; }
    public String getTitulo() { return titulo; }
    public String getNomeOriginal() { return nomeOriginal; }
    public String getTipoConteudo() { return tipoConteudo; }
    public long getTamanho() { return tamanho; }
    public boolean isPublico() { return publico; }
    public boolean isImagem() { return imagem; }
    public String getEnviadoPor() { return enviadoPor; }
    public LocalDateTime getData() { return data; }
    public String getUrl() { return url; }
    public String getEntidadeTipo() { return entidadeTipo; }
    public String getEntidadeTipoRotulo() { return entidadeTipoRotulo; }
    public Long getEntidadeId() { return entidadeId; }
    public String getEntidadeNome() { return entidadeNome; }
}

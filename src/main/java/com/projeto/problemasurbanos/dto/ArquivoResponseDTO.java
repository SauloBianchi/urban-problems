package com.projeto.problemasurbanos.dto;

import com.projeto.problemasurbanos.entity.Arquivo;
import com.projeto.problemasurbanos.entity.CategoriaArquivo;

import java.time.LocalDateTime;

public class ArquivoResponseDTO {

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

    public ArquivoResponseDTO(Arquivo a) {
        this.id = a.getId();
        this.categoria = a.getCategoria();
        this.categoriaRotulo = a.getCategoria().getRotulo();
        this.titulo = a.getTitulo();
        this.nomeOriginal = a.getNomeOriginal();
        this.tipoConteudo = a.getTipoConteudo();
        this.tamanho = a.getTamanho();
        this.publico = a.isPublico();
        this.imagem = a.getTipoConteudo().startsWith("image/");
        this.enviadoPor = a.getEnviadoPor();
        this.data = a.getData();
        this.url = "/arquivos/" + a.getId();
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
}

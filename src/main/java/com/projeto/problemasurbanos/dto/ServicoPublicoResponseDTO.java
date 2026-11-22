package com.projeto.problemasurbanos.dto;

import com.projeto.problemasurbanos.entity.ServicoPublico;

public class ServicoPublicoResponseDTO {

    private final Long id;
    private final String nome;
    private final String descricao;
    private final String requisitos;
    private final String informacoesNecessarias;
    private final String orientacoes;
    private final String categoriaCodigo;
    private final String categoriaNome;
    private final String grupoCategoria;
    private final Long secretariaId;
    private final String secretariaNome;
    private final boolean ativo;

    public ServicoPublicoResponseDTO(ServicoPublico s, String categoriaNome) {
        this.id = s.getId();
        this.nome = s.getNome();
        this.descricao = s.getDescricao();
        this.requisitos = s.getRequisitos();
        this.informacoesNecessarias = s.getInformacoesNecessarias();
        this.orientacoes = s.getOrientacoes();
        this.categoriaCodigo = s.getCategoriaCodigo();
        this.categoriaNome = categoriaNome;
        this.grupoCategoria = s.getGrupoCategoria();
        this.secretariaId = s.getSecretaria() != null ? s.getSecretaria().getId() : null;
        this.secretariaNome = s.getSecretaria() != null ? s.getSecretaria().getNome() : null;
        this.ativo = s.isAtivo();
    }

    public Long getId() { return id; }
    public String getNome() { return nome; }
    public String getDescricao() { return descricao; }
    public String getRequisitos() { return requisitos; }
    public String getInformacoesNecessarias() { return informacoesNecessarias; }
    public String getOrientacoes() { return orientacoes; }
    public String getCategoriaCodigo() { return categoriaCodigo; }
    public String getCategoriaNome() { return categoriaNome; }
    public String getGrupoCategoria() { return grupoCategoria; }
    public Long getSecretariaId() { return secretariaId; }
    public String getSecretariaNome() { return secretariaNome; }
    public boolean isAtivo() { return ativo; }
}

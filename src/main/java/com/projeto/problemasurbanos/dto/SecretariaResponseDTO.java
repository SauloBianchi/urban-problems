package com.projeto.problemasurbanos.dto;

import com.projeto.problemasurbanos.entity.Secretaria;

import java.util.Set;
import java.util.TreeSet;

public class SecretariaResponseDTO {

    private final Long id;
    private final String nome;
    private final String sigla;
    private final String descricao;
    private final String responsavel;
    private final String email;
    private final String telefone;
    private final Set<String> categorias;
    private final boolean ativa;

    public SecretariaResponseDTO(Secretaria s) {
        this.id = s.getId();
        this.nome = s.getNome();
        this.sigla = s.getSigla();
        this.descricao = s.getDescricao();
        this.responsavel = s.getResponsavel();
        this.email = s.getEmail();
        this.telefone = s.getTelefone();
        this.categorias = new TreeSet<>(s.getCategorias());
        this.ativa = s.isAtiva();
    }

    public Long getId() { return id; }
    public String getNome() { return nome; }
    public String getSigla() { return sigla; }
    public String getDescricao() { return descricao; }
    public String getResponsavel() { return responsavel; }
    public String getEmail() { return email; }
    public String getTelefone() { return telefone; }
    public Set<String> getCategorias() { return categorias; }
    public boolean isAtiva() { return ativa; }
}

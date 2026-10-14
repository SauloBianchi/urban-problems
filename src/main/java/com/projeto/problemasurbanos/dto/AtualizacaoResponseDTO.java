package com.projeto.problemasurbanos.dto;

import com.projeto.problemasurbanos.entity.Atualizacao;
import com.projeto.problemasurbanos.entity.TipoAtualizacao;

import java.time.LocalDateTime;

public class AtualizacaoResponseDTO {

    private final Long id;
    private final TipoAtualizacao tipo;
    private final String texto;
    private final String autor;
    private final LocalDateTime data;

    public AtualizacaoResponseDTO(Atualizacao a) {
        this.id = a.getId();
        this.tipo = a.getTipo();
        this.texto = a.getTexto();
        this.autor = a.getAutor();
        this.data = a.getData();
    }

    public Long getId() { return id; }
    public TipoAtualizacao getTipo() { return tipo; }
    public String getTexto() { return texto; }
    public String getAutor() { return autor; }
    public LocalDateTime getData() { return data; }
}

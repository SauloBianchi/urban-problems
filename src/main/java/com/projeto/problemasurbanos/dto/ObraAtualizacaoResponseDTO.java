package com.projeto.problemasurbanos.dto;

import com.projeto.problemasurbanos.entity.ObraAtualizacao;
import com.projeto.problemasurbanos.entity.StatusObra;

import java.time.LocalDateTime;

public class ObraAtualizacaoResponseDTO {

    private final Long id;
    private final LocalDateTime data;
    private final String texto;
    private final StatusObra statusAnterior;
    private final StatusObra statusNovo;
    private final String statusNovoRotulo;
    private final String autor;

    public ObraAtualizacaoResponseDTO(ObraAtualizacao a) {
        this.id = a.getId();
        this.data = a.getData();
        this.texto = a.getTexto();
        this.statusAnterior = a.getStatusAnterior();
        this.statusNovo = a.getStatusNovo();
        this.statusNovoRotulo = a.getStatusNovo() != null ? a.getStatusNovo().getRotulo() : null;
        this.autor = a.getAutor();
    }

    public Long getId() { return id; }
    public LocalDateTime getData() { return data; }
    public String getTexto() { return texto; }
    public StatusObra getStatusAnterior() { return statusAnterior; }
    public StatusObra getStatusNovo() { return statusNovo; }
    public String getStatusNovoRotulo() { return statusNovoRotulo; }
    public String getAutor() { return autor; }
}

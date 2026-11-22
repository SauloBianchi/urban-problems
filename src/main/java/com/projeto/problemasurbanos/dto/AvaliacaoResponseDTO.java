package com.projeto.problemasurbanos.dto;

import com.projeto.problemasurbanos.entity.Avaliacao;

import java.time.LocalDateTime;

public class AvaliacaoResponseDTO {

    private final Long id;
    private final Long solicitacaoId;
    private final int nota;
    private final String comentario;
    private final LocalDateTime data;

    public AvaliacaoResponseDTO(Avaliacao a) {
        this.id = a.getId();
        this.solicitacaoId = a.getSolicitacao().getId();
        this.nota = a.getNota();
        this.comentario = a.getComentario();
        this.data = a.getData();
    }

    public Long getId() { return id; }
    public Long getSolicitacaoId() { return solicitacaoId; }
    public int getNota() { return nota; }
    public String getComentario() { return comentario; }
    public LocalDateTime getData() { return data; }
}

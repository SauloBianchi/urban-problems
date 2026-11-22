package com.projeto.problemasurbanos.dto;

import com.projeto.problemasurbanos.entity.FiscalizacaoHistorico;
import com.projeto.problemasurbanos.entity.ResultadoFiscalizacao;

import java.time.LocalDateTime;

public class FiscalizacaoHistoricoResponseDTO {

    private final Long id;
    private final LocalDateTime data;
    private final String texto;
    private final ResultadoFiscalizacao resultadoAnterior;
    private final ResultadoFiscalizacao resultadoNovo;
    private final String autor;

    public FiscalizacaoHistoricoResponseDTO(FiscalizacaoHistorico h) {
        this.id = h.getId();
        this.data = h.getData();
        this.texto = h.getTexto();
        this.resultadoAnterior = h.getResultadoAnterior();
        this.resultadoNovo = h.getResultadoNovo();
        this.autor = h.getAutor();
    }

    public Long getId() { return id; }
    public LocalDateTime getData() { return data; }
    public String getTexto() { return texto; }
    public ResultadoFiscalizacao getResultadoAnterior() { return resultadoAnterior; }
    public ResultadoFiscalizacao getResultadoNovo() { return resultadoNovo; }
    public String getAutor() { return autor; }
}

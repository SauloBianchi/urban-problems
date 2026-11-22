package com.projeto.problemasurbanos.dto;

import com.projeto.problemasurbanos.entity.Conservacao;
import com.projeto.problemasurbanos.entity.Infraestrutura;
import com.projeto.problemasurbanos.entity.TipoInfraestrutura;

import java.time.LocalDateTime;
import java.util.List;

public class InfraestruturaResponseDTO {

    private final Long id;
    private final String codigo;
    private final TipoInfraestrutura tipo;
    private final String tipoRotulo;
    private final String descricao;
    private final String endereco;
    private final Long bairroId;
    private final String bairroNome;
    private final Double latitude;
    private final Double longitude;
    private final Conservacao conservacao;
    private final String conservacaoRotulo;
    private final boolean ativo;
    private final LocalDateTime criadaEm;
    private final LocalDateTime atualizadaEm;
    // So na ficha (nulos nas listas)
    private final List<IntervencaoResponseDTO> intervencoes;
    private final List<OcorrenciaResumoDTO> ocorrencias;
    private final List<ArquivoResponseDTO> arquivos;

    public InfraestruturaResponseDTO(Infraestrutura i, List<IntervencaoResponseDTO> intervencoes,
                                     List<OcorrenciaResumoDTO> ocorrencias, List<ArquivoResponseDTO> arquivos) {
        this.id = i.getId();
        this.codigo = i.getCodigo();
        this.tipo = i.getTipo();
        this.tipoRotulo = i.getTipo().getRotulo();
        this.descricao = i.getDescricao();
        this.endereco = i.getEndereco();
        this.bairroId = i.getBairro() != null ? i.getBairro().getId() : null;
        this.bairroNome = i.getBairro() != null ? i.getBairro().getNome() : null;
        this.latitude = i.getLatitude();
        this.longitude = i.getLongitude();
        this.conservacao = i.getConservacao();
        this.conservacaoRotulo = i.getConservacao() != null ? i.getConservacao().getRotulo() : null;
        this.ativo = i.isAtivo();
        this.criadaEm = i.getCriadaEm();
        this.atualizadaEm = i.getAtualizadaEm();
        this.intervencoes = intervencoes;
        this.ocorrencias = ocorrencias;
        this.arquivos = arquivos;
    }

    public Long getId() { return id; }
    public String getCodigo() { return codigo; }
    public TipoInfraestrutura getTipo() { return tipo; }
    public String getTipoRotulo() { return tipoRotulo; }
    public String getDescricao() { return descricao; }
    public String getEndereco() { return endereco; }
    public Long getBairroId() { return bairroId; }
    public String getBairroNome() { return bairroNome; }
    public Double getLatitude() { return latitude; }
    public Double getLongitude() { return longitude; }
    public Conservacao getConservacao() { return conservacao; }
    public String getConservacaoRotulo() { return conservacaoRotulo; }
    public boolean isAtivo() { return ativo; }
    public LocalDateTime getCriadaEm() { return criadaEm; }
    public LocalDateTime getAtualizadaEm() { return atualizadaEm; }
    public List<IntervencaoResponseDTO> getIntervencoes() { return intervencoes; }
    public List<OcorrenciaResumoDTO> getOcorrencias() { return ocorrencias; }
    public List<ArquivoResponseDTO> getArquivos() { return arquivos; }
}

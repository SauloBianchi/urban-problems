package com.projeto.problemasurbanos.dto;

import com.projeto.problemasurbanos.entity.Obra;
import com.projeto.problemasurbanos.entity.StatusObra;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class ObraResponseDTO {

    private final Long id;
    private final String titulo;
    private final String descricao;
    private final StatusObra status;
    private final String statusRotulo;
    private final Long bairroId;
    private final String bairroNome;
    private final String endereco;
    private final Double latitude;
    private final Double longitude;
    private final Long secretariaId;
    private final String secretariaNome;
    private final Long equipeId;
    private final String equipeNome;
    private final LocalDate dataInicio;
    private final LocalDate previsaoConclusao;
    private final LocalDate dataConclusao;
    private final boolean publica;
    private final boolean atrasada;
    private final LocalDateTime criadaEm;
    // So no detalhe (nulos nas listas)
    private final List<ObraAtualizacaoResponseDTO> atualizacoes;
    private final List<ArquivoResponseDTO> arquivos;

    public ObraResponseDTO(Obra o, List<ObraAtualizacaoResponseDTO> atualizacoes, List<ArquivoResponseDTO> arquivos) {
        this.id = o.getId();
        this.titulo = o.getTitulo();
        this.descricao = o.getDescricao();
        this.status = o.getStatus();
        this.statusRotulo = o.getStatus().getRotulo();
        this.bairroId = o.getBairro() != null ? o.getBairro().getId() : null;
        this.bairroNome = o.getBairro() != null ? o.getBairro().getNome() : null;
        this.endereco = o.getEndereco();
        this.latitude = o.getLatitude();
        this.longitude = o.getLongitude();
        this.secretariaId = o.getSecretaria() != null ? o.getSecretaria().getId() : null;
        this.secretariaNome = o.getSecretaria() != null ? o.getSecretaria().getNome() : null;
        this.equipeId = o.getEquipe() != null ? o.getEquipe().getId() : null;
        this.equipeNome = o.getEquipe() != null ? o.getEquipe().getNome() : null;
        this.dataInicio = o.getDataInicio();
        this.previsaoConclusao = o.getPrevisaoConclusao();
        this.dataConclusao = o.getDataConclusao();
        this.publica = o.isPublica();
        // Atrasada: ainda nao finalizada e a previsao de conclusao ja passou
        this.atrasada = !o.getStatus().finalizada() && o.getPrevisaoConclusao() != null && o.getPrevisaoConclusao().isBefore(LocalDate.now());
        this.criadaEm = o.getCriadaEm();
        this.atualizacoes = atualizacoes;
        this.arquivos = arquivos;
    }

    public Long getId() { return id; }
    public String getTitulo() { return titulo; }
    public String getDescricao() { return descricao; }
    public StatusObra getStatus() { return status; }
    public String getStatusRotulo() { return statusRotulo; }
    public Long getBairroId() { return bairroId; }
    public String getBairroNome() { return bairroNome; }
    public String getEndereco() { return endereco; }
    public Double getLatitude() { return latitude; }
    public Double getLongitude() { return longitude; }
    public Long getSecretariaId() { return secretariaId; }
    public String getSecretariaNome() { return secretariaNome; }
    public Long getEquipeId() { return equipeId; }
    public String getEquipeNome() { return equipeNome; }
    public LocalDate getDataInicio() { return dataInicio; }
    public LocalDate getPrevisaoConclusao() { return previsaoConclusao; }
    public LocalDate getDataConclusao() { return dataConclusao; }
    public boolean isPublica() { return publica; }
    public boolean isAtrasada() { return atrasada; }
    public LocalDateTime getCriadaEm() { return criadaEm; }
    public List<ObraAtualizacaoResponseDTO> getAtualizacoes() { return atualizacoes; }
    public List<ArquivoResponseDTO> getArquivos() { return arquivos; }
}

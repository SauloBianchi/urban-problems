package com.projeto.problemasurbanos.dto;

import com.projeto.problemasurbanos.entity.CategoriaEquipamento;
import com.projeto.problemasurbanos.entity.Conservacao;
import com.projeto.problemasurbanos.entity.Equipamento;

import java.time.LocalDateTime;
import java.util.List;

public class EquipamentoResponseDTO {

    private final Long id;
    private final String nome;
    private final CategoriaEquipamento categoria;
    private final String categoriaRotulo;
    private final String descricao;
    private final String endereco;
    private final Long bairroId;
    private final String bairroNome;
    private final Double latitude;
    private final Double longitude;
    private final Conservacao conservacao;
    private final String conservacaoRotulo;
    private final String horarioFuncionamento;
    private final String informacoes;
    private final Long secretariaId;
    private final String secretariaNome;
    private final boolean ativo;
    private final LocalDateTime criadoEm;
    private final LocalDateTime atualizadoEm;
    // So no detalhe (nulo nas listas)
    private final List<ArquivoResponseDTO> arquivos;

    public EquipamentoResponseDTO(Equipamento e, List<ArquivoResponseDTO> arquivos) {
        this.id = e.getId();
        this.nome = e.getNome();
        this.categoria = e.getCategoria();
        this.categoriaRotulo = e.getCategoria().getRotulo();
        this.descricao = e.getDescricao();
        this.endereco = e.getEndereco();
        this.bairroId = e.getBairro() != null ? e.getBairro().getId() : null;
        this.bairroNome = e.getBairro() != null ? e.getBairro().getNome() : null;
        this.latitude = e.getLatitude();
        this.longitude = e.getLongitude();
        this.conservacao = e.getConservacao();
        this.conservacaoRotulo = e.getConservacao() != null ? e.getConservacao().getRotulo() : null;
        this.horarioFuncionamento = e.getHorarioFuncionamento();
        this.informacoes = e.getInformacoes();
        this.secretariaId = e.getSecretaria() != null ? e.getSecretaria().getId() : null;
        this.secretariaNome = e.getSecretaria() != null ? e.getSecretaria().getNome() : null;
        this.ativo = e.isAtivo();
        this.criadoEm = e.getCriadoEm();
        this.atualizadoEm = e.getAtualizadoEm();
        this.arquivos = arquivos;
    }

    public Long getId() { return id; }
    public String getNome() { return nome; }
    public CategoriaEquipamento getCategoria() { return categoria; }
    public String getCategoriaRotulo() { return categoriaRotulo; }
    public String getDescricao() { return descricao; }
    public String getEndereco() { return endereco; }
    public Long getBairroId() { return bairroId; }
    public String getBairroNome() { return bairroNome; }
    public Double getLatitude() { return latitude; }
    public Double getLongitude() { return longitude; }
    public Conservacao getConservacao() { return conservacao; }
    public String getConservacaoRotulo() { return conservacaoRotulo; }
    public String getHorarioFuncionamento() { return horarioFuncionamento; }
    public String getInformacoes() { return informacoes; }
    public Long getSecretariaId() { return secretariaId; }
    public String getSecretariaNome() { return secretariaNome; }
    public boolean isAtivo() { return ativo; }
    public LocalDateTime getCriadoEm() { return criadoEm; }
    public LocalDateTime getAtualizadoEm() { return atualizadoEm; }
    public List<ArquivoResponseDTO> getArquivos() { return arquivos; }
}

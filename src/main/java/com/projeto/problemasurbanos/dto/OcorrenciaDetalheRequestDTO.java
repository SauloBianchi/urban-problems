package com.projeto.problemasurbanos.dto;

import com.projeto.problemasurbanos.entity.FrequenciaProblema;
import com.projeto.problemasurbanos.entity.ImpactoCirculacao;
import com.projeto.problemasurbanos.entity.ImpactoMoradores;
import com.projeto.problemasurbanos.entity.NivelRisco;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * Informacoes complementares da ocorrencia. Todos os campos sao opcionais e funcionam como substituicao: o que vier
 * vazio limpa o valor (para os campos que se aplicam a categoria). Campo que nao se aplica a categoria, enviado com valor,
 * e recusado; secretaria e justificativa so a equipe pode enviar.
 */
public class OcorrenciaDetalheRequestDTO {

    @Size(max = 300, message = "O endereco completo deve ter no maximo 300 caracteres")
    private String enderecoCompleto;

    @PastOrPresent(message = "A data de inicio do problema nao pode estar no futuro")
    private LocalDate dataInicioProblema;

    private FrequenciaProblema frequencia;
    private NivelRisco nivelRisco;
    private ImpactoCirculacao impactoCirculacao;
    private ImpactoMoradores impactoMoradores;

    @Min(value = 0, message = "O numero de pessoas afetadas nao pode ser negativo")
    @Max(value = 1_000_000, message = "O numero de pessoas afetadas e grande demais")
    private Integer pessoasAfetadas;

    @Min(value = 0, message = "O numero de imoveis atingidos nao pode ser negativo")
    @Max(value = 100_000, message = "O numero de imoveis atingidos e grande demais")
    private Integer imoveisAtingidos;

    private Boolean necessidadeInterdicao;

    // Somente equipe
    private Long secretariaId;

    @Size(max = 1000, message = "A justificativa deve ter no maximo 1000 caracteres")
    private String justificativaRecusa;

    private static String limpa(String s) { return (s == null || s.isBlank()) ? null : s.trim(); }

    public String getEnderecoCompleto() { return enderecoCompleto; }
    public void setEnderecoCompleto(String v) { this.enderecoCompleto = limpa(v); }
    public LocalDate getDataInicioProblema() { return dataInicioProblema; }
    public void setDataInicioProblema(LocalDate v) { this.dataInicioProblema = v; }
    public FrequenciaProblema getFrequencia() { return frequencia; }
    public void setFrequencia(FrequenciaProblema v) { this.frequencia = v; }
    public NivelRisco getNivelRisco() { return nivelRisco; }
    public void setNivelRisco(NivelRisco v) { this.nivelRisco = v; }
    public ImpactoCirculacao getImpactoCirculacao() { return impactoCirculacao; }
    public void setImpactoCirculacao(ImpactoCirculacao v) { this.impactoCirculacao = v; }
    public ImpactoMoradores getImpactoMoradores() { return impactoMoradores; }
    public void setImpactoMoradores(ImpactoMoradores v) { this.impactoMoradores = v; }
    public Integer getPessoasAfetadas() { return pessoasAfetadas; }
    public void setPessoasAfetadas(Integer v) { this.pessoasAfetadas = v; }
    public Integer getImoveisAtingidos() { return imoveisAtingidos; }
    public void setImoveisAtingidos(Integer v) { this.imoveisAtingidos = v; }
    public Boolean getNecessidadeInterdicao() { return necessidadeInterdicao; }
    public void setNecessidadeInterdicao(Boolean v) { this.necessidadeInterdicao = v; }
    public Long getSecretariaId() { return secretariaId; }
    public void setSecretariaId(Long v) { this.secretariaId = v; }
    public String getJustificativaRecusa() { return justificativaRecusa; }
    public void setJustificativaRecusa(String v) { this.justificativaRecusa = limpa(v); }
}

package com.projeto.problemasurbanos.dto;

import com.projeto.problemasurbanos.entity.TipoIrregularidade;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class FiscalizacaoRequestDTO {

    @NotNull(message = "Informe a data e a hora da vistoria")
    @PastOrPresent(message = "A data da vistoria nao pode estar no futuro")
    private LocalDateTime dataHora;

    @NotBlank(message = "Informe o local da vistoria")
    @Size(min = 3, max = 200, message = "O local deve ter entre 3 e 200 caracteres")
    private String local;

    private Long bairroId;

    @NotNull(message = "Informe o tipo de irregularidade")
    private TipoIrregularidade tipo;

    @NotBlank(message = "Descreva o que foi encontrado")
    @Size(min = 5, max = 2000, message = "A descricao deve ter entre 5 e 2000 caracteres")
    private String descricao;

    // Sem fiscal informado, vale o nome de quem esta cadastrando
    @Size(max = 100, message = "O fiscal deve ter no maximo 100 caracteres")
    private String fiscal;

    @Size(max = 1000, message = "As providencias devem ter no maximo 1000 caracteres")
    private String providencias;

    private LocalDate prazoRegularizacao;

    private static String limpa(String s) { return (s == null || s.isBlank()) ? null : s.trim(); }

    public LocalDateTime getDataHora() { return dataHora; }
    public void setDataHora(LocalDateTime dataHora) { this.dataHora = dataHora; }
    public String getLocal() { return local; }
    public void setLocal(String local) { this.local = local == null ? null : local.trim(); }
    public Long getBairroId() { return bairroId; }
    public void setBairroId(Long bairroId) { this.bairroId = bairroId; }
    public TipoIrregularidade getTipo() { return tipo; }
    public void setTipo(TipoIrregularidade tipo) { this.tipo = tipo; }
    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = descricao == null ? null : descricao.trim(); }
    public String getFiscal() { return fiscal; }
    public void setFiscal(String fiscal) { this.fiscal = limpa(fiscal); }
    public String getProvidencias() { return providencias; }
    public void setProvidencias(String providencias) { this.providencias = limpa(providencias); }
    public LocalDate getPrazoRegularizacao() { return prazoRegularizacao; }
    public void setPrazoRegularizacao(LocalDate prazoRegularizacao) { this.prazoRegularizacao = prazoRegularizacao; }
}

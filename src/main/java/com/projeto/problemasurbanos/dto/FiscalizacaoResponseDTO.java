package com.projeto.problemasurbanos.dto;

import com.projeto.problemasurbanos.entity.Fiscalizacao;
import com.projeto.problemasurbanos.entity.ResultadoFiscalizacao;
import com.projeto.problemasurbanos.entity.TipoIrregularidade;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class FiscalizacaoResponseDTO {

    private final Long id;
    private final LocalDateTime dataHora;
    private final String local;
    private final Long bairroId;
    private final String bairroNome;
    private final TipoIrregularidade tipo;
    private final String tipoRotulo;
    private final String descricao;
    private final String fiscal;
    private final String providencias;
    private final LocalDate prazoRegularizacao;
    private final boolean prazoVencido;
    private final ResultadoFiscalizacao resultado;
    private final String resultadoRotulo;
    private final Long solicitacaoId;
    private final String solicitacaoCodigo;
    private final String autor;
    private final LocalDateTime criadaEm;
    // So na ficha (nulos nas listas)
    private final List<FiscalizacaoHistoricoResponseDTO> historico;
    private final List<ArquivoResponseDTO> arquivos;

    public FiscalizacaoResponseDTO(Fiscalizacao f, LocalDate hoje, List<FiscalizacaoHistoricoResponseDTO> historico, List<ArquivoResponseDTO> arquivos) {
        this.id = f.getId();
        this.dataHora = f.getDataHora();
        this.local = f.getLocal();
        this.bairroId = f.getBairro() != null ? f.getBairro().getId() : null;
        this.bairroNome = f.getBairro() != null ? f.getBairro().getNome() : null;
        this.tipo = f.getTipo();
        this.tipoRotulo = f.getTipo().getRotulo();
        this.descricao = f.getDescricao();
        this.fiscal = f.getFiscal();
        this.providencias = f.getProvidencias();
        this.prazoRegularizacao = f.getPrazoRegularizacao();
        this.prazoVencido = f.isPrazoVencido(hoje);
        this.resultado = f.getResultado();
        this.resultadoRotulo = f.getResultado().getRotulo();
        this.solicitacaoId = f.getSolicitacao() != null ? f.getSolicitacao().getId() : null;
        this.solicitacaoCodigo = f.getSolicitacao() != null ? String.format("#URB-%04d", f.getSolicitacao().getId()) : null;
        this.autor = f.getAutor();
        this.criadaEm = f.getCriadaEm();
        this.historico = historico;
        this.arquivos = arquivos;
    }

    public Long getId() { return id; }
    public LocalDateTime getDataHora() { return dataHora; }
    public String getLocal() { return local; }
    public Long getBairroId() { return bairroId; }
    public String getBairroNome() { return bairroNome; }
    public TipoIrregularidade getTipo() { return tipo; }
    public String getTipoRotulo() { return tipoRotulo; }
    public String getDescricao() { return descricao; }
    public String getFiscal() { return fiscal; }
    public String getProvidencias() { return providencias; }
    public LocalDate getPrazoRegularizacao() { return prazoRegularizacao; }
    public boolean isPrazoVencido() { return prazoVencido; }
    public ResultadoFiscalizacao getResultado() { return resultado; }
    public String getResultadoRotulo() { return resultadoRotulo; }
    public Long getSolicitacaoId() { return solicitacaoId; }
    public String getSolicitacaoCodigo() { return solicitacaoCodigo; }
    public String getAutor() { return autor; }
    public LocalDateTime getCriadaEm() { return criadaEm; }
    public List<FiscalizacaoHistoricoResponseDTO> getHistorico() { return historico; }
    public List<ArquivoResponseDTO> getArquivos() { return arquivos; }
}

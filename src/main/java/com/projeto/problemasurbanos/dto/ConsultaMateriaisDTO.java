package com.projeto.problemasurbanos.dto;

import java.math.BigDecimal;

// Pagina de usos de material + totais de TODAS as linhas do filtro (nao so da pagina mostrada)
public class ConsultaMateriaisDTO {

    private final PaginaDTO<UsoMaterialResponseDTO> pagina;
    private final long lancamentos;
    private final BigDecimal custoTotal;

    public ConsultaMateriaisDTO(PaginaDTO<UsoMaterialResponseDTO> pagina, long lancamentos, BigDecimal custoTotal) {
        this.pagina = pagina;
        this.lancamentos = lancamentos;
        this.custoTotal = custoTotal;
    }

    public PaginaDTO<UsoMaterialResponseDTO> getPagina() { return pagina; }
    public long getLancamentos() { return lancamentos; }
    public BigDecimal getCustoTotal() { return custoTotal; }
}

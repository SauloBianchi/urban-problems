package com.projeto.problemasurbanos.dto;

import org.springframework.data.domain.Page;

import java.util.List;
import java.util.function.Function;

// Pagina de resultados para as listagens grandes (pagina comeca em 0)
public class PaginaDTO<T> {

    private final List<T> itens;
    private final long total;
    private final int pagina;
    private final int tamanho;
    private final int totalPaginas;

    public <E> PaginaDTO(Page<E> pagina, Function<E, T> conversor) {
        this.itens = pagina.getContent().stream().map(conversor).toList();
        this.total = pagina.getTotalElements();
        this.pagina = pagina.getNumber();
        this.tamanho = pagina.getSize();
        this.totalPaginas = pagina.getTotalPages();
    }

    public List<T> getItens() { return itens; }
    public long getTotal() { return total; }
    public int getPagina() { return pagina; }
    public int getTamanho() { return tamanho; }
    public int getTotalPaginas() { return totalPaginas; }
}

package com.projeto.problemasurbanos.dto;

import java.util.List;

/** Registros ligados a um registro (para navegar entre eles). Cada item diz o tipo e o id; a tela sabe para onde levar. */
public record RelacionadosDTO(Origem origem, List<Grupo> grupos) {

    public record Origem(String tipo, Long id, String titulo) { }

    /** total = quantos existem; itens = os mais recentes (no maximo 8); resumo = uma linha opcional (ex.: custo total). */
    public record Grupo(String chave, String rotulo, long total, String resumo, List<Item> itens) { }

    public record Item(String tipo, Long id, String titulo, String subtitulo) { }
}

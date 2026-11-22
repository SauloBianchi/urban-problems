package com.projeto.problemasurbanos.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Campos complementares de uma ocorrencia: os que se aplicam a categoria (com opcoes) e os valores atuais. */
public record OcorrenciaDetalheDTO(
        Long solicitacaoId,
        String categoria,
        String grupo,
        boolean editavel,
        List<Campo> campos,
        String enderecoCompleto,
        LocalDate dataInicioProblema,
        String frequencia,
        String nivelRisco,
        String impactoCirculacao,
        String impactoMoradores,
        Integer pessoasAfetadas,
        Integer imoveisAtingidos,
        Boolean necessidadeInterdicao,
        Long secretariaId,
        String secretariaNome,
        String justificativaRecusa,
        String resolucao,
        LocalDateTime atualizadoEm,
        String atualizadoPor) {

    public record Opcao(String valor, String rotulo) { }

    public record Campo(String chave, String rotulo, String tipo, boolean somenteEquipe, List<Opcao> opcoes) { }
}

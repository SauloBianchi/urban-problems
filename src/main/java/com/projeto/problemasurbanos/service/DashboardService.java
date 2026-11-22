package com.projeto.problemasurbanos.service;

import com.projeto.problemasurbanos.dto.DashboardResumoDTO;
import com.projeto.problemasurbanos.dto.ResumoAvaliacoesDTO;
import com.projeto.problemasurbanos.entity.Solicitacao;
import com.projeto.problemasurbanos.entity.StatusSolicitacao;
import com.projeto.problemasurbanos.exception.BusinessException;
import com.projeto.problemasurbanos.repository.AvaliacaoRepository;
import com.projeto.problemasurbanos.repository.SolicitacaoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class DashboardService {

    private final SolicitacaoRepository solicitacaoRepository;
    private final AvaliacaoRepository avaliacaoRepository;

    public DashboardService(SolicitacaoRepository solicitacaoRepository, AvaliacaoRepository avaliacaoRepository) {
        this.solicitacaoRepository = solicitacaoRepository;
        this.avaliacaoRepository = avaliacaoRepository;
    }

    @Transactional(readOnly = true)
    public DashboardResumoDTO resumo(LocalDate de, LocalDate ate, Long bairroId, String categoria, Long equipeId) {
        // Validação de datas
        if (de != null && ate != null && de.isAfter(ate)) {
            throw new BusinessException("A data inicial não pode ser posterior à data final.");
        }

        // Busca única: todas as solicitações (sem parâmetros opcionais nulos no JPQL)
        List<Solicitacao> todas = solicitacaoRepository.findAll();

        // Aplica filtros em Java com streams (filtro por data de ABERTURA)
        List<Solicitacao> filtradas = todas.stream()
                .filter(s -> de == null || !s.getDataAbertura().toLocalDate().isBefore(de))
                .filter(s -> ate == null || !s.getDataAbertura().toLocalDate().isAfter(ate))
                .filter(s -> bairroId == null || (s.getProblema() != null && s.getProblema().getBairroOficial() != null
                        && bairroId.equals(s.getProblema().getBairroOficial().getId())))
                .filter(s -> categoria == null || (s.getProblema() != null && categoria.equals(s.getProblema().getCategoria())))
                .filter(s -> equipeId == null || (s.getEquipe() != null && equipeId.equals(s.getEquipe().getId())))
                .toList();

        // Mapa id -> data do ÚLTIMO encerramento (usa temposDeResolucao que já traz a conclusao correta;
        // para respeitar filtros, cruzamos com a lista filtrada em Java)
        Map<Long, LocalDateTime> ultimaConclusao = new LinkedHashMap<>();
        for (Solicitacao s : filtradas) {
            if (s.getStatus() == StatusSolicitacao.ENCERRADA && s.getConcluidoEm() != null) {
                ultimaConclusao.put(s.getId(), s.getConcluidoEm());
            }
        }

        // Totais por status
        long total = filtradas.size();
        long abertas = filtradas.stream().filter(s -> s.getStatus() == StatusSolicitacao.ABERTA).count();
        long emAndamento = filtradas.stream().filter(s -> s.getStatus() == StatusSolicitacao.EM_ANDAMENTO).count();
        long encerradas = filtradas.stream().filter(s -> s.getStatus() == StatusSolicitacao.ENCERRADA).count();
        long atrasadas = filtradas.stream().filter(s -> s.getStatus() == StatusSolicitacao.ATRASADA).count();

        DashboardResumoDTO.TotaisDTO totais = new DashboardResumoDTO.TotaisDTO(total, abertas, emAndamento, encerradas, atrasadas);

        // Percentuais (0 a 100, 1 casa decimal; 0 se total for 0)
        Double percentualResolvidas = total == 0 ? 0.0 : Math.round((encerradas * 100.0 / total) * 10.0) / 10.0;
        Double percentualAtrasadas = total == 0 ? 0.0 : Math.round((atrasadas * 100.0 / total) * 10.0) / 10.0;

        // Tempo médio de resolução (só das encerradas que têm data de encerramento)
        // Usa a mesma fonte que DestaquesPublicosService: temposDeResolucao (mas filtrado em Java)
        Double tempoMedioResolucaoDias = null;
        if (!ultimaConclusao.isEmpty()) {
            double mediaHoras = ultimaConclusao.entrySet().stream()
                    .mapToDouble(e -> {
                        Solicitacao s = filtradas.stream().filter(x -> x.getId().equals(e.getKey())).findFirst().orElse(null);
                        if (s == null) return 0;
                        return java.time.Duration.between(s.getDataAbertura(), e.getValue()).toMinutes() / 60.0;
                    })
                    .average()
                    .orElse(0);
            tempoMedioResolucaoDias = Math.round(mediaHoras / 24.0 * 10.0) / 10.0;
        }

        // Por categoria: top 8 (categoria, total), ordenado do maior para o menor
        List<DashboardResumoDTO.CategoriaCountDTO> porCategoria = filtradas.stream()
                .filter(s -> s.getProblema() != null && s.getProblema().getCategoria() != null)
                .collect(Collectors.groupingBy(s -> s.getProblema().getCategoria(), Collectors.counting()))
                .entrySet().stream()
                .map(e -> new DashboardResumoDTO.CategoriaCountDTO(e.getKey(), e.getValue()))
                .sorted(Comparator.comparingLong(DashboardResumoDTO.CategoriaCountDTO::getTotal).reversed())
                .limit(8)
                .toList();

        // Por bairro: top 8 (bairro, total); ocorrências sem bairro entram em "Sem bairro"
        List<DashboardResumoDTO.BairroCountDTO> porBairro = filtradas.stream()
                .map(s -> {
                    if (s.getProblema() != null && s.getProblema().getBairroOficial() != null) {
                        return s.getProblema().getBairroOficial().getNome();
                    }
                    return "Sem bairro";
                })
                .collect(Collectors.groupingBy(b -> b, Collectors.counting()))
                .entrySet().stream()
                .map(e -> new DashboardResumoDTO.BairroCountDTO(e.getKey(), e.getValue()))
                .sorted(Comparator.comparingLong(DashboardResumoDTO.BairroCountDTO::getTotal).reversed())
                .limit(8)
                .toList();

        // Por prioridade: contagem por prioridade
        Map<String, Long> porPrioridade = filtradas.stream()
                .filter(s -> s.getProblema() != null && s.getProblema().getPrioridade() != null)
                .collect(Collectors.groupingBy(
                        s -> s.getProblema().getPrioridade().name(),
                        Collectors.counting()
                ));

        // Por equipe: (equipe, total, encerradas); sem equipe entra em "Sem equipe"
        List<DashboardResumoDTO.EquipeCountDTO> porEquipe = filtradas.stream()
                .collect(Collectors.groupingBy(
                        s -> s.getEquipe() != null ? s.getEquipe().getNome() : "Sem equipe",
                        Collectors.collectingAndThen(
                                Collectors.toList(),
                                list -> new DashboardResumoDTO.EquipeCountDTO(
                                        list.get(0).getEquipe() != null ? list.get(0).getEquipe().getNome() : "Sem equipe",
                                        (long) list.size(),
                                        list.stream().filter(x -> x.getStatus() == StatusSolicitacao.ENCERRADA).count()
                                )
                        )
                ))
                .values().stream()
                .sorted(Comparator.comparingLong(DashboardResumoDTO.EquipeCountDTO::getTotal).reversed())
                .toList();

        // Série mensal: últimos 6 meses a partir do mês atual (rótulo "2026-11", abertas, encerradas), SEMPRE com os 6 meses
        // Abertas = mês da data_abertura; Encerradas = mês da data de encerramento (última)
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM");
        YearMonth mesAtual = YearMonth.now();
        List<DashboardResumoDTO.SerieMensalDTO> serieMensal = java.util.stream.IntStream.rangeClosed(-5, 0)
                .mapToObj(i -> mesAtual.plusMonths(i))
                .map(ym -> {
                    String label = ym.format(fmt);
                    LocalDateTime inicioMes = ym.atDay(1).atStartOfDay();
                    LocalDateTime fimMes = ym.plusMonths(1).atDay(1).atStartOfDay().minusNanos(1);
                    long abertasMes = filtradas.stream()
                            .filter(s -> !s.getDataAbertura().isBefore(inicioMes) && !s.getDataAbertura().isAfter(fimMes))
                            .count();
                    long encerradasMes = filtradas.stream()
                            .filter(s -> s.getStatus() == StatusSolicitacao.ENCERRADA)
                            .filter(s -> ultimaConclusao.containsKey(s.getId()))
                            .filter(s -> {
                                LocalDateTime conc = ultimaConclusao.get(s.getId());
                                return !conc.isBefore(inicioMes) && !conc.isAfter(fimMes);
                            })
                            .count();
                    return new DashboardResumoDTO.SerieMensalDTO(label, abertasMes, encerradasMes);
                })
                .toList();

        // Avaliação média e total de avaliações (reaproveita o resumo existente)
        ResumoAvaliacoesDTO resumoAvaliacoes = avaliacaoRepository.distribuicao().isEmpty()
                ? new ResumoAvaliacoesDTO(0, null, new LinkedHashMap<>())
                : new ResumoAvaliacoesDTO(
                        avaliacaoRepository.distribuicao().stream().mapToLong(l -> (Long) l[1]).sum(),
                        avaliacaoRepository.mediaGeral() == null ? null : Math.round(avaliacaoRepository.mediaGeral() * 100.0) / 100.0,
                        new LinkedHashMap<>());

        Double avaliacaoMedia = resumoAvaliacoes.getMedia();
        Long totalAvaliacoes = resumoAvaliacoes.getTotal();

        return new DashboardResumoDTO(totais, percentualResolvidas, percentualAtrasadas, tempoMedioResolucaoDias,
                porCategoria, porBairro, porPrioridade, porEquipe, serieMensal,
                avaliacaoMedia, totalAvaliacoes);
    }
}
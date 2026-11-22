package com.projeto.problemasurbanos.service;

import com.projeto.problemasurbanos.dto.DestaquesPublicosDTO;
import com.projeto.problemasurbanos.dto.DestaquesPublicosDTO.Destaque;
import com.projeto.problemasurbanos.dto.DestaquesPublicosDTO.Indicadores;
import com.projeto.problemasurbanos.entity.Solicitacao;
import com.projeto.problemasurbanos.entity.StatusObra;
import com.projeto.problemasurbanos.entity.StatusSolicitacao;
import com.projeto.problemasurbanos.repository.ApoioRepository;
import com.projeto.problemasurbanos.repository.AvisoRepository;
import com.projeto.problemasurbanos.repository.ObraRepository;
import com.projeto.problemasurbanos.repository.SolicitacaoRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Dados da pagina inicial, abertos a qualquer visitante: indicadores gerais, as ocorrencias abertas mais recentes e as mais
 * apoiadas. So agregados e informacoes anonimas: nada de endereco, descricao, coordenadas, nome ou e-mail. Obras e avisos
 * contam so os que ja sao publicos (mesmas regras das proprias telas).
 */
@Service
public class DestaquesPublicosService {

    static final int DIAS_RECENTES = 30;
    static final int DIAS_PARA_TEMPO_MEDIO = 365;
    static final int LIMITE = 5;

    private final SolicitacaoRepository solicitacaoRepository;
    private final ApoioRepository apoioRepository;
    private final ObraRepository obraRepository;
    private final AvisoRepository avisoRepository;

    public DestaquesPublicosService(SolicitacaoRepository solicitacaoRepository, ApoioRepository apoioRepository,
                                    ObraRepository obraRepository, AvisoRepository avisoRepository) {
        this.solicitacaoRepository = solicitacaoRepository;
        this.apoioRepository = apoioRepository;
        this.obraRepository = obraRepository;
        this.avisoRepository = avisoRepository;
    }

    @Transactional(readOnly = true)
    public DestaquesPublicosDTO destaques() {
        LocalDate hoje = LocalDate.now();
        StatusSolicitacao enc = StatusSolicitacao.ENCERRADA;

        // tempo medio de resolucao (em dias, 1 casa) das encerradas no ultimo ano; nulo se nao houver nenhuma
        List<Object[]> tempos = solicitacaoRepository.temposDeResolucao(enc, hoje.minusDays(DIAS_PARA_TEMPO_MEDIO).atStartOfDay());
        Double tempoMedio = null;
        if (!tempos.isEmpty()) {
            double horas = tempos.stream().mapToDouble(t -> Math.max(0, Duration.between((LocalDateTime) t[0], (LocalDateTime) t[1]).toMinutes()) / 60.0).average().orElse(0);
            tempoMedio = Math.round(horas / 24.0 * 10.0) / 10.0;
        }
        Indicadores ind = new Indicadores(
                solicitacaoRepository.countByStatusNot(enc),
                solicitacaoRepository.countByStatusAndConcluidoEmGreaterThanEqual(enc, hoje.minusDays(DIAS_RECENTES).atStartOfDay()),
                DIAS_RECENTES, tempoMedio,
                obraRepository.filtrar(false, StatusObra.EM_ANDAMENTO, null, null, null, null, PageRequest.of(0, 1)).getTotalElements(),
                avisoRepository.filtrar(false, hoje, null, null, null, PageRequest.of(0, 1)).getTotalElements());

        List<Destaque> recentes = solicitacaoRepository.abertasMaisRecentes(enc, PageRequest.of(0, LIMITE)).stream()
                .map(s -> destaque(s, apoioRepository.countBySolicitacaoId(s.getId()))).toList();

        List<Destaque> maisApoiadas = apoioRepository.maisApoiadasAbertas(enc, PageRequest.of(0, LIMITE)).stream()
                .map(l -> solicitacaoRepository.findById((Long) l[0]).map(s -> destaque(s, (Long) l[1])).orElse(null))
                .filter(d -> d != null).toList();

        return new DestaquesPublicosDTO(ind, recentes, maisApoiadas);
    }

    private Destaque destaque(Solicitacao s, long apoios) {
        return new Destaque(s.getId(), String.format("#URB-%04d", s.getId()), s.getProblema().getCategoria(),
                s.getProblema().getBairroOficial() != null ? s.getProblema().getBairroOficial().getNome() : null,
                s.getStatus(), s.getDataAbertura(), apoios);
    }
}

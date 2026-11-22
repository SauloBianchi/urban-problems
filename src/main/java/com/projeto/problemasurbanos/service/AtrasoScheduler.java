package com.projeto.problemasurbanos.service;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * RN4 em segundo plano: de tempos em tempos, marca como ATRASADA toda solicitacao com prazo vencido,
 * mesmo que ninguem esteja consultando o sistema. A regra em si continua no SolicitacaoService.
 * Para desligar (ex.: testes): app.atraso.agendado=false.
 */
@Component
@ConditionalOnProperty(name = "app.atraso.agendado", havingValue = "true", matchIfMissing = true)
public class AtrasoScheduler {

    private final SolicitacaoService solicitacaoService;

    public AtrasoScheduler(SolicitacaoService solicitacaoService) {
        this.solicitacaoService = solicitacaoService;
    }

    // a cada 5 minutos (app.atraso.intervalo-ms), comecando 30 segundos depois da aplicacao subir
    @Scheduled(initialDelay = 30000, fixedDelayString = "${app.atraso.intervalo-ms:300000}")
    public void verificarPrazos() {
        solicitacaoService.atualizarSolicitacoesAtrasadas();
    }
}

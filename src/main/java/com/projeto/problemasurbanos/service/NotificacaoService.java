package com.projeto.problemasurbanos.service;

import com.projeto.problemasurbanos.entity.Notificacao;
import com.projeto.problemasurbanos.entity.Pessoa;
import com.projeto.problemasurbanos.entity.PreferenciaNotificacao;
import com.projeto.problemasurbanos.entity.Problema;
import com.projeto.problemasurbanos.entity.TipoNotificacao;
import com.projeto.problemasurbanos.repository.NotificacaoRepository;
import com.projeto.problemasurbanos.repository.PreferenciaNotificacaoRepository;
import com.projeto.problemasurbanos.security.Papeis;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Notificacoes dentro do sistema (e copia por e-mail, se a pessoa pediu). Respeita as preferencias de cada pessoa: cada
 * motivo (status, equipe, comentario da prefeitura, conclusao, ocorrencia proxima) so gera aviso se estiver ligado.
 * Avisos de servico para a equipe (GERAL) nao dependem de preferencia. Nao duplica: um aviso identico (mesmo texto e mesma
 * ocorrencia) que a pessoa ainda nao leu, recebido nas ultimas 24 horas, nao e repetido.
 */
@Service
public class NotificacaoService {

    static final int JANELA_SEM_DUPLICAR_HORAS = 24;
    private static final double RAIO_TERRA_KM = 6371.0;

    private final NotificacaoRepository notificacaoRepository;
    private final PreferenciaNotificacaoRepository preferenciaRepository;
    private final NotificacaoEmailService emailService;
    private final Papeis papeis;

    public NotificacaoService(NotificacaoRepository notificacaoRepository, PreferenciaNotificacaoRepository preferenciaRepository,
                              NotificacaoEmailService emailService, Papeis papeis) {
        this.notificacaoRepository = notificacaoRepository;
        this.preferenciaRepository = preferenciaRepository;
        this.emailService = emailService;
        this.papeis = papeis;
    }

    /** Aviso de servico (sem preferencia). */
    @Transactional
    public void notificar(Pessoa destino, String texto, Long solicitacaoId) {
        notificar(destino, TipoNotificacao.GERAL, texto, solicitacaoId);
    }

    /** @return true se a notificacao foi criada; false se a pessoa desligou este motivo ou o aviso seria repetido */
    @Transactional
    public boolean notificar(Pessoa destino, TipoNotificacao tipo, String texto, Long solicitacaoId) {
        PreferenciaNotificacao pref = preferenciaRepository.findByPessoaId(destino.getId()).orElse(null);
        if (!quer(pref, tipo)) {
            return false;
        }
        String t = texto.length() > 500 ? texto.substring(0, 500) : texto;
        if (notificacaoRepository.existeIgualNaoLida(destino.getId(), t, solicitacaoId, LocalDateTime.now().minusHours(JANELA_SEM_DUPLICAR_HORAS))) {
            return false;
        }
        Notificacao n = new Notificacao();
        n.setPessoa(destino);
        n.setTexto(t);
        n.setSolicitacaoId(solicitacaoId);
        notificacaoRepository.save(n);
        if (pref != null && pref.isPorEmail()) {
            emailService.enviar(destino, t);
        }
        return true;
    }

    // Avisa a equipe da prefeitura (menos quem causou o evento)
    @Transactional
    public void notificarAdmins(String texto, Long solicitacaoId, Long ignorarPessoaId) {
        for (Pessoa admin : papeis.administradores()) {
            if (!admin.getId().equals(ignorarPessoaId)) {
                notificar(admin, texto, solicitacaoId);
            }
        }
    }

    /**
     * Avisa quem pediu "ocorrencias proximas" e tem o ponto de referencia a ate raioKm (distancia em linha reta) do local da nova
     * ocorrencia. Nao avisa quem abriu a ocorrencia. Sem coordenadas no problema, ninguem e avisado.
     */
    @Transactional
    public int notificarProximos(Problema problema, Long autorId, Long solicitacaoId, String protocolo, String nomeCategoria) {
        if (problema.getLatitude() == null || problema.getLongitude() == null) {
            return 0;
        }
        double lat = problema.getLatitude(), lon = problema.getLongitude();
        double faixa = 20.0 / 111.0 + 0.01; // o raio maximo e 20 km; 1 grau de latitude ~ 111 km
        int avisados = 0;
        for (PreferenciaNotificacao p : preferenciaRepository.interessadasNaFaixa(lat - faixa, lat + faixa)) {
            if (p.getPessoa().getId().equals(autorId)) {
                continue;
            }
            double km = distanciaKm(lat, lon, p.getLatitudeBase(), p.getLongitudeBase());
            if (km <= p.getRaioKm()) {
                String onde = problema.getLocalizacao() != null ? " em " + problema.getLocalizacao() : "";
                String texto = "Nova ocorrência " + protocolo + " (" + nomeCategoria + ")" + onde + ", a cerca de " + formatarKm(km) + " do seu ponto de referência.";
                if (notificar(p.getPessoa(), TipoNotificacao.OCORRENCIA_PROXIMA, texto, solicitacaoId)) {
                    avisados++;
                }
            }
        }
        return avisados;
    }

    @Transactional(readOnly = true)
    public List<Notificacao> recentes(Long pessoaId) {
        return notificacaoRepository.findTop30ByPessoaIdOrderByDataDescIdDesc(pessoaId);
    }

    @Transactional(readOnly = true)
    public long naoLidas(Long pessoaId) {
        return notificacaoRepository.countByPessoaIdAndLidaFalse(pessoaId);
    }

    @Transactional
    public void marcarLida(Long id, Long pessoaId) {
        notificacaoRepository.findById(id).ifPresent(n -> {
            if (n.getPessoa().getId().equals(pessoaId)) {
                n.setLida(true);
                notificacaoRepository.save(n);
            }
        });
    }

    @Transactional
    public void marcarTodasLidas(Long pessoaId) {
        List<Notificacao> pendentes = notificacaoRepository.findByPessoaIdAndLidaFalse(pessoaId);
        pendentes.forEach(n -> n.setLida(true));
        notificacaoRepository.saveAll(pendentes);
    }

    // Sem preferencia salva valem os padroes (todos os motivos do dia a dia ligados; "proxima" e e-mail desligados)
    private boolean quer(PreferenciaNotificacao pref, TipoNotificacao tipo) {
        PreferenciaNotificacao p = pref != null ? pref : new PreferenciaNotificacao();
        return switch (tipo) {
            case STATUS_ATUALIZADO, ATRASO -> p.isStatusAtualizado();
            case EQUIPE_ATRIBUIDA -> p.isEquipeAtribuida();
            case OBSERVACAO_PUBLICA -> p.isObservacaoPublica();
            case CONCLUIDA -> p.isConcluida();
            case OCORRENCIA_PROXIMA -> p.isOcorrenciaProxima();
            case GERAL -> true;
        };
    }

    /** Distancia em linha reta (haversine), em km. */
    static double distanciaKm(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1), dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return RAIO_TERRA_KM * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    private static String formatarKm(double km) {
        return km < 1 ? Math.max(10, Math.round(km * 100) * 10) + " m" : String.format(java.util.Locale.forLanguageTag("pt-BR"), "%.1f km", km);
    }
}

package com.projeto.problemasurbanos.service;

import com.projeto.problemasurbanos.dto.DuplicadoDTO;
import com.projeto.problemasurbanos.dto.DuplicadoRequestDTO;
import com.projeto.problemasurbanos.entity.Pessoa;
import com.projeto.problemasurbanos.entity.Problema;
import com.projeto.problemasurbanos.entity.Solicitacao;
import com.projeto.problemasurbanos.entity.StatusSolicitacao;
import com.projeto.problemasurbanos.repository.ApoioRepository;
import com.projeto.problemasurbanos.repository.PessoaRepository;
import com.projeto.problemasurbanos.repository.SolicitacaoRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/**
 * Procura ocorrencias ABERTAS parecidas com a que a pessoa esta registrando: mesma categoria e (a ate 150 m, se ha coordenadas;
 * ou no mesmo endereco, se nao ha). A descricao so entra como "similaridade" para a tela destacar. NUNCA bloqueia o cadastro: so
 * informa, e a pessoa decide entre apoiar a existente (POST /solicitacoes/{id}/apoio) ou registrar mesmo assim.
 */
@Service
public class DuplicadoService {

    static final int RAIO_METROS = 150;
    static final int LIMITE_RESULTADOS = 5;
    private static final int LIMITE_CANDIDATAS = 300;
    private static final Set<String> IGNORAR = Set.of("para", "com", "uma", "uns", "umas", "que", "dos", "das", "por", "mais", "esta", "esse", "essa",
            "isso", "nao", "tem", "ter", "estao", "foi", "ser", "seu", "sua", "como", "muito", "ainda", "onde", "quando", "ha", "ja");

    private final SolicitacaoRepository solicitacaoRepository;
    private final ApoioRepository apoioRepository;
    private final PessoaRepository pessoaRepository;

    public DuplicadoService(SolicitacaoRepository solicitacaoRepository, ApoioRepository apoioRepository, PessoaRepository pessoaRepository) {
        this.solicitacaoRepository = solicitacaoRepository;
        this.apoioRepository = apoioRepository;
        this.pessoaRepository = pessoaRepository;
    }

    @Transactional(readOnly = true)
    public List<DuplicadoDTO> buscar(DuplicadoRequestDTO dto, String email) {
        boolean comCoordenadas = dto.getLatitude() != null && dto.getLongitude() != null;
        String enderecoNormal = normalizar(dto.getLocalizacao());
        if (!comCoordenadas && enderecoNormal.length() < 5) {
            return List.of(); // sem coordenadas nem endereco util nao ha como saber se e o mesmo lugar
        }
        Long meuId = pessoaRepository.findByEmail(email).map(Pessoa::getId).orElse(null);
        StatusSolicitacao enc = StatusSolicitacao.ENCERRADA;

        List<Solicitacao> candidatas;
        if (comCoordenadas) {
            double dLat = RAIO_METROS / 111_000.0;
            double dLon = dLat / Math.max(0.01, Math.cos(Math.toRadians(dto.getLatitude())));
            candidatas = solicitacaoRepository.abertasNaCaixa(dto.getCategoria(), enc, dto.getLatitude() - dLat, dto.getLatitude() + dLat,
                    dto.getLongitude() - dLon, dto.getLongitude() + dLon, PageRequest.of(0, LIMITE_CANDIDATAS));
        } else {
            candidatas = solicitacaoRepository.abertasDaCategoria(dto.getCategoria(), enc, PageRequest.of(0, LIMITE_CANDIDATAS));
        }
        Set<String> palavras = palavras(dto.getDescricao());

        return candidatas.stream().map(s -> {
            Problema p = s.getProblema();
            Integer distancia = null;
            if (comCoordenadas) {
                if (p.getLatitude() == null || p.getLongitude() == null) {
                    return null; // sem coordenadas nao da para dizer que e perto
                }
                distancia = (int) Math.round(NotificacaoService.distanciaKm(dto.getLatitude(), dto.getLongitude(), p.getLatitude(), p.getLongitude()) * 1000);
                if (distancia > RAIO_METROS) {
                    return null;
                }
            } else if (!mesmoEndereco(enderecoNormal, normalizar(p.getLocalizacao()))) {
                return null;
            }
            return new DuplicadoDTO(s.getId(), String.format("#URB-%04d", s.getId()), p.getCategoria(), p.getLocalizacao(), s.getStatus(), s.getDataAbertura(),
                    apoioRepository.countBySolicitacaoId(s.getId()), distancia, similaridade(palavras, palavras(p.getDescricao())),
                    meuId != null && apoioRepository.findBySolicitacaoIdAndPessoaId(s.getId(), meuId).isPresent(),
                    meuId != null && s.getPessoa() != null && Objects.equals(s.getPessoa().getId(), meuId));
        }).filter(Objects::nonNull)
                .sorted(Comparator.comparing((DuplicadoDTO d) -> d.distanciaMetros() == null ? Integer.MAX_VALUE : d.distanciaMetros())
                        .thenComparing(Comparator.comparingInt(DuplicadoDTO::similaridade).reversed()))
                .limit(LIMITE_RESULTADOS).toList();
    }

    // Mesmo endereco: iguais, ou um contido no outro (com pelo menos 5 letras), ja sem acento nem caixa
    static boolean mesmoEndereco(String a, String b) {
        if (a.isEmpty() || b.isEmpty()) {
            return false;
        }
        return a.equals(b) || (a.length() >= 5 && b.contains(a)) || (b.length() >= 5 && a.contains(b));
    }

    /** Semelhanca de Jaccard entre os conjuntos de palavras, de 0 a 100. */
    static int similaridade(Set<String> a, Set<String> b) {
        if (a.isEmpty() || b.isEmpty()) {
            return 0;
        }
        Set<String> uniao = new HashSet<>(a);
        uniao.addAll(b);
        Set<String> comum = new HashSet<>(a);
        comum.retainAll(b);
        return (int) Math.round(100.0 * comum.size() / uniao.size());
    }

    static Set<String> palavras(String texto) {
        Set<String> r = new HashSet<>();
        for (String w : normalizar(texto).split("[^a-z0-9]+")) {
            if (w.length() >= 3 && !IGNORAR.contains(w)) {
                r.add(w);
            }
        }
        return r;
    }

    static String normalizar(String s) {
        if (s == null) {
            return "";
        }
        return Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9 ]+", " ").replaceAll("\\s+", " ").trim();
    }
}

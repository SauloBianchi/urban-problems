package com.projeto.problemasurbanos.service;

import com.projeto.problemasurbanos.dto.OcorrenciaDetalheDTO;
import com.projeto.problemasurbanos.dto.OcorrenciaDetalheRequestDTO;
import com.projeto.problemasurbanos.entity.CampoOcorrencia;
import com.projeto.problemasurbanos.entity.Categoria;
import com.projeto.problemasurbanos.entity.FrequenciaProblema;
import com.projeto.problemasurbanos.entity.ImpactoCirculacao;
import com.projeto.problemasurbanos.entity.ImpactoMoradores;
import com.projeto.problemasurbanos.entity.NivelRisco;
import com.projeto.problemasurbanos.entity.OcorrenciaDetalhe;
import com.projeto.problemasurbanos.entity.Secretaria;
import com.projeto.problemasurbanos.entity.Solicitacao;
import com.projeto.problemasurbanos.entity.StatusSolicitacao;
import com.projeto.problemasurbanos.exception.BusinessException;
import com.projeto.problemasurbanos.exception.ResourceNotFoundException;
import com.projeto.problemasurbanos.repository.CategoriaRepository;
import com.projeto.problemasurbanos.repository.OcorrenciaDetalheRepository;
import com.projeto.problemasurbanos.repository.SecretariaRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Informacoes complementares da ocorrencia. Quem abriu a ocorrencia (e a equipe) le e edita; nenhum campo e obrigatorio e os que
 * aparecem dependem do grupo da categoria. Secretaria responsavel e justificativa de recusa sao so da equipe (o morador le, nao
 * escreve). O dono deixa de poder editar quando a ocorrencia esta encerrada. Cada mudanca vira linha em HistoricoAlteracao.
 * O acesso (dono ou equipe) e conferido por SolicitacaoService.buscarPorId, o mesmo da tela de detalhe.
 */
@Service
public class OcorrenciaDetalheService {

    private static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final OcorrenciaDetalheRepository detalheRepository;
    private final SolicitacaoService solicitacaoService;
    private final SecretariaRepository secretariaRepository;
    private final CategoriaRepository categoriaRepository;
    private final HistoricoAlteracaoService historicoService;

    public OcorrenciaDetalheService(OcorrenciaDetalheRepository detalheRepository, SolicitacaoService solicitacaoService,
                                    SecretariaRepository secretariaRepository, CategoriaRepository categoriaRepository,
                                    HistoricoAlteracaoService historicoService) {
        this.detalheRepository = detalheRepository;
        this.solicitacaoService = solicitacaoService;
        this.secretariaRepository = secretariaRepository;
        this.categoriaRepository = categoriaRepository;
        this.historicoService = historicoService;
    }

    @Transactional
    public OcorrenciaDetalheDTO obter(Long solicitacaoId, String email, boolean admin) {
        Solicitacao s = solicitacaoService.buscarPorId(solicitacaoId, email, admin);
        return resposta(s, detalheRepository.findBySolicitacaoId(solicitacaoId).orElse(null), admin);
    }

    @Transactional
    public OcorrenciaDetalheDTO salvar(Long solicitacaoId, OcorrenciaDetalheRequestDTO dto, String email, boolean admin) {
        Solicitacao s = solicitacaoService.buscarPorId(solicitacaoId, email, admin);
        if (!admin) {
            if (dto.getSecretariaId() != null || dto.getJustificativaRecusa() != null) {
                throw new AccessDeniedException("Somente a equipe pode informar a secretaria responsavel e a justificativa.");
            }
            if (s.getStatus() == StatusSolicitacao.ENCERRADA) {
                throw new BusinessException("Esta ocorrencia esta encerrada: so a equipe altera as informacoes complementares.");
            }
        }
        Set<CampoOcorrencia> aplicaveis = CampoOcorrencia.paraGrupo(grupoDe(s));
        recusarNaoAplicaveis(dto, aplicaveis);

        Secretaria secretaria = null;
        OcorrenciaDetalhe d = detalheRepository.findBySolicitacaoId(solicitacaoId).orElse(null);
        if (admin && dto.getSecretariaId() != null) {
            secretaria = secretariaRepository.findById(dto.getSecretariaId())
                    .orElseThrow(() -> new ResourceNotFoundException("Secretaria nao encontrada com id: " + dto.getSecretariaId()));
            boolean mudou = d == null || d.getSecretariaResponsavel() == null || !d.getSecretariaResponsavel().getId().equals(secretaria.getId());
            if (mudou && !secretaria.isAtiva()) {
                throw new BusinessException("A secretaria escolhida esta desativada.");
            }
        }
        OcorrenciaDetalhe base = d != null ? d : new OcorrenciaDetalhe();
        final Secretaria sec = secretaria;

        // Cada mudanca guarda o texto antes e depois e o que fazer para aplica-la
        record Mudanca(CampoOcorrencia campo, String antes, String depois, Runnable aplicar) { }
        List<Mudanca> mudancas = new ArrayList<>();
        java.util.function.BiConsumer<CampoOcorrencia, Object[]> considerar = (campo, v) -> {
            if (!aplicaveis.contains(campo) || (campo.isSomenteEquipe() && !admin)) {
                return;
            }
            String antes = texto(v[0]), depois = texto(v[1]);
            if (!Objects.equals(antes, depois)) {
                mudancas.add(new Mudanca(campo, antes, depois, (Runnable) v[2]));
            }
        };
        considerar.accept(CampoOcorrencia.ENDERECO_COMPLETO, new Object[]{base.getEnderecoCompleto(), dto.getEnderecoCompleto(), (Runnable) () -> base.setEnderecoCompleto(dto.getEnderecoCompleto())});
        considerar.accept(CampoOcorrencia.DATA_INICIO, new Object[]{base.getDataInicioProblema(), dto.getDataInicioProblema(), (Runnable) () -> base.setDataInicioProblema(dto.getDataInicioProblema())});
        considerar.accept(CampoOcorrencia.FREQUENCIA, new Object[]{base.getFrequencia(), dto.getFrequencia(), (Runnable) () -> base.setFrequencia(dto.getFrequencia())});
        considerar.accept(CampoOcorrencia.NIVEL_RISCO, new Object[]{base.getNivelRisco(), dto.getNivelRisco(), (Runnable) () -> base.setNivelRisco(dto.getNivelRisco())});
        considerar.accept(CampoOcorrencia.IMPACTO_CIRCULACAO, new Object[]{base.getImpactoCirculacao(), dto.getImpactoCirculacao(), (Runnable) () -> base.setImpactoCirculacao(dto.getImpactoCirculacao())});
        considerar.accept(CampoOcorrencia.IMPACTO_MORADORES, new Object[]{base.getImpactoMoradores(), dto.getImpactoMoradores(), (Runnable) () -> base.setImpactoMoradores(dto.getImpactoMoradores())});
        considerar.accept(CampoOcorrencia.PESSOAS_AFETADAS, new Object[]{base.getPessoasAfetadas(), dto.getPessoasAfetadas(), (Runnable) () -> base.setPessoasAfetadas(dto.getPessoasAfetadas())});
        considerar.accept(CampoOcorrencia.IMOVEIS_ATINGIDOS, new Object[]{base.getImoveisAtingidos(), dto.getImoveisAtingidos(), (Runnable) () -> base.setImoveisAtingidos(dto.getImoveisAtingidos())});
        considerar.accept(CampoOcorrencia.NECESSIDADE_INTERDICAO, new Object[]{base.getNecessidadeInterdicao(), dto.getNecessidadeInterdicao(), (Runnable) () -> base.setNecessidadeInterdicao(dto.getNecessidadeInterdicao())});
        considerar.accept(CampoOcorrencia.SECRETARIA, new Object[]{base.getSecretariaResponsavel(), sec, (Runnable) () -> base.setSecretariaResponsavel(sec)});
        considerar.accept(CampoOcorrencia.JUSTIFICATIVA, new Object[]{base.getJustificativaRecusa(), dto.getJustificativaRecusa(), (Runnable) () -> base.setJustificativaRecusa(dto.getJustificativaRecusa())});

        OcorrenciaDetalhe resultado = d;
        if (!mudancas.isEmpty()) {
            String autor = historicoService.autorDe(email);
            base.setSolicitacao(s);
            mudancas.forEach(m -> m.aplicar().run());
            base.setAtualizadoEm(LocalDateTime.now());
            base.setAtualizadoPor(autor);
            resultado = detalheRepository.save(base);
            for (Mudanca m : mudancas) {
                historicoService.registrar(HistoricoAlteracaoService.SOLICITACAO, solicitacaoId, m.campo().getRotulo(), m.antes(), m.depois(), autor);
            }
        }
        return resposta(s, resultado, admin);
    }

    private String grupoDe(Solicitacao s) {
        return categoriaRepository.findByCodigo(s.getProblema().getCategoria()).map(Categoria::getGrupo).orElse(null);
    }

    // Campo com valor que nao se aplica a categoria: recusado (o valor vazio e aceito, apenas nao faz nada)
    private void recusarNaoAplicaveis(OcorrenciaDetalheRequestDTO dto, Set<CampoOcorrencia> aplicaveis) {
        Map<CampoOcorrencia, Object> enviados = new EnumMap<>(CampoOcorrencia.class);
        enviados.put(CampoOcorrencia.ENDERECO_COMPLETO, dto.getEnderecoCompleto());
        enviados.put(CampoOcorrencia.DATA_INICIO, dto.getDataInicioProblema());
        enviados.put(CampoOcorrencia.FREQUENCIA, dto.getFrequencia());
        enviados.put(CampoOcorrencia.NIVEL_RISCO, dto.getNivelRisco());
        enviados.put(CampoOcorrencia.IMPACTO_CIRCULACAO, dto.getImpactoCirculacao());
        enviados.put(CampoOcorrencia.IMPACTO_MORADORES, dto.getImpactoMoradores());
        enviados.put(CampoOcorrencia.PESSOAS_AFETADAS, dto.getPessoasAfetadas());
        enviados.put(CampoOcorrencia.IMOVEIS_ATINGIDOS, dto.getImoveisAtingidos());
        enviados.put(CampoOcorrencia.NECESSIDADE_INTERDICAO, dto.getNecessidadeInterdicao());
        enviados.forEach((campo, valor) -> {
            if (valor != null && !aplicaveis.contains(campo)) {
                throw new BusinessException("O campo \"" + campo.getRotulo() + "\" nao se aplica a esta categoria.");
            }
        });
    }

    private OcorrenciaDetalheDTO resposta(Solicitacao s, OcorrenciaDetalhe d, boolean admin) {
        String codigo = s.getProblema().getCategoria();
        String grupo = grupoDe(s);
        List<OcorrenciaDetalheDTO.Campo> campos = CampoOcorrencia.paraGrupo(grupo).stream()
                .map(c -> new OcorrenciaDetalheDTO.Campo(c.getChave(), c.getRotulo(), c.getTipo().name(), c.isSomenteEquipe(),
                        c.opcoes().stream().map(o -> new OcorrenciaDetalheDTO.Opcao(o[0], o[1])).toList())).toList();
        boolean editavel = admin || s.getStatus() != StatusSolicitacao.ENCERRADA;
        Secretaria sec = d != null ? d.getSecretariaResponsavel() : null;
        return new OcorrenciaDetalheDTO(s.getId(), codigo, grupo, editavel, campos,
                d != null ? d.getEnderecoCompleto() : null, d != null ? d.getDataInicioProblema() : null,
                d != null && d.getFrequencia() != null ? d.getFrequencia().name() : null,
                d != null && d.getNivelRisco() != null ? d.getNivelRisco().name() : null,
                d != null && d.getImpactoCirculacao() != null ? d.getImpactoCirculacao().name() : null,
                d != null && d.getImpactoMoradores() != null ? d.getImpactoMoradores().name() : null,
                d != null ? d.getPessoasAfetadas() : null, d != null ? d.getImoveisAtingidos() : null, d != null ? d.getNecessidadeInterdicao() : null,
                sec != null ? sec.getId() : null, sec != null ? sec.getNome() : null,
                d != null ? d.getJustificativaRecusa() : null, s.getResolucao(),
                d != null ? d.getAtualizadoEm() : null, admin && d != null ? d.getAtualizadoPor() : null);
    }

    // Texto legivel do valor (o que aparece no historico); vazio = null
    private String texto(Object v) {
        if (v == null) {
            return null;
        }
        if (v instanceof String t) {
            return t.isBlank() ? null : t;
        }
        if (v instanceof LocalDate dia) {
            return dia.format(DIA);
        }
        if (v instanceof Boolean b) {
            return b ? "Sim" : "Não";
        }
        if (v instanceof FrequenciaProblema f) {
            return f.getRotulo();
        }
        if (v instanceof NivelRisco n) {
            return n.getRotulo();
        }
        if (v instanceof ImpactoCirculacao i) {
            return i.getRotulo();
        }
        if (v instanceof ImpactoMoradores i) {
            return i.getRotulo();
        }
        if (v instanceof Secretaria sec) {
            return sec.getNome();
        }
        return String.valueOf(v);
    }
}

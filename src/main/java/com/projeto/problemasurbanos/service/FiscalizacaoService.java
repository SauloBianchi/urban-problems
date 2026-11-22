package com.projeto.problemasurbanos.service;

import com.projeto.problemasurbanos.dto.FiscalizacaoHistoricoResponseDTO;
import com.projeto.problemasurbanos.dto.FiscalizacaoOcorrenciaDTO;
import com.projeto.problemasurbanos.dto.FiscalizacaoRequestDTO;
import com.projeto.problemasurbanos.dto.FiscalizacaoResponseDTO;
import com.projeto.problemasurbanos.dto.FiscalizacaoResultadoDTO;
import com.projeto.problemasurbanos.dto.PaginaDTO;
import com.projeto.problemasurbanos.dto.ProblemaRequestDTO;
import com.projeto.problemasurbanos.entity.Bairro;
import com.projeto.problemasurbanos.entity.Fiscalizacao;
import com.projeto.problemasurbanos.entity.FiscalizacaoHistorico;
import com.projeto.problemasurbanos.entity.Pessoa;
import com.projeto.problemasurbanos.entity.Prioridade;
import com.projeto.problemasurbanos.entity.ResultadoFiscalizacao;
import com.projeto.problemasurbanos.entity.Solicitacao;
import com.projeto.problemasurbanos.entity.TipoIrregularidade;
import com.projeto.problemasurbanos.exception.BusinessException;
import com.projeto.problemasurbanos.exception.ResourceNotFoundException;
import com.projeto.problemasurbanos.repository.BairroRepository;
import com.projeto.problemasurbanos.repository.FiscalizacaoHistoricoRepository;
import com.projeto.problemasurbanos.repository.FiscalizacaoRepository;
import com.projeto.problemasurbanos.repository.PessoaRepository;
import com.projeto.problemasurbanos.repository.SolicitacaoRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Fiscalizacoes (vistorias) - modulo so da administracao. O resultado muda por transicoes validadas (pendente -> regular ou
 * irregular; irregular -> regularizada; regular e regularizada sao finais e travam a edicao). Para marcar IRREGULAR e preciso
 * ter providencias e prazo de regularizacao. Tudo o que acontece vira linha de historico. A vistoria pode gerar uma ocorrencia
 * pelo MESMO fluxo de registro das ocorrencias (nao existe fluxo paralelo), em nome de quem esta logado.
 */
@Service
public class FiscalizacaoService {

    private static final LocalDateTime DATA_MINIMA = LocalDate.of(1900, 1, 1).atStartOfDay();
    private static final LocalDateTime DATA_MAXIMA = LocalDate.of(2999, 12, 31).atTime(LocalTime.MAX);

    private final FiscalizacaoRepository fiscalizacaoRepository;
    private final FiscalizacaoHistoricoRepository historicoRepository;
    private final BairroRepository bairroRepository;
    private final PessoaRepository pessoaRepository;
    private final SolicitacaoRepository solicitacaoRepository;
    private final SolicitacaoService solicitacaoService;
    private final ArquivoService arquivoService;

    public FiscalizacaoService(FiscalizacaoRepository fiscalizacaoRepository, FiscalizacaoHistoricoRepository historicoRepository,
                               BairroRepository bairroRepository, PessoaRepository pessoaRepository, SolicitacaoRepository solicitacaoRepository,
                               SolicitacaoService solicitacaoService, ArquivoService arquivoService) {
        this.fiscalizacaoRepository = fiscalizacaoRepository;
        this.historicoRepository = historicoRepository;
        this.bairroRepository = bairroRepository;
        this.pessoaRepository = pessoaRepository;
        this.solicitacaoRepository = solicitacaoRepository;
        this.solicitacaoService = solicitacaoService;
        this.arquivoService = arquivoService;
    }

    @Transactional(readOnly = true)
    public PaginaDTO<FiscalizacaoResponseDTO> listar(LocalDate de, LocalDate ate, Long bairroId, TipoIrregularidade tipo,
                                                     ResultadoFiscalizacao resultado, String fiscal, String busca, int pagina, int tamanho) {
        if (de != null && ate != null && ate.isBefore(de)) {
            throw new BusinessException("A data final nao pode ser anterior a data inicial.");
        }
        LocalDate hoje = LocalDate.now();
        PageRequest pr = PageRequest.of(Math.max(0, pagina), Math.min(Math.max(1, tamanho), 50),
                Sort.by(Sort.Order.desc("dataHora"), Sort.Order.desc("id")));
        return new PaginaDTO<>(fiscalizacaoRepository.filtrar(de == null ? DATA_MINIMA : de.atStartOfDay(), ate == null ? DATA_MAXIMA : ate.atTime(LocalTime.MAX),
                bairroId, tipo, resultado, vazioParaNulo(fiscal), vazioParaNulo(busca), pr), f -> new FiscalizacaoResponseDTO(f, hoje, null, null));
    }

    @Transactional(readOnly = true)
    public FiscalizacaoResponseDTO buscar(Long id) {
        return ficha(obter(id));
    }

    @Transactional
    public FiscalizacaoResponseDTO criar(FiscalizacaoRequestDTO dto, String emailAutor) {
        String nome = nomeDe(emailAutor);
        Fiscalizacao f = new Fiscalizacao();
        f.setAutor(nome);
        aplicar(f, dto, nome);
        f = fiscalizacaoRepository.save(f);
        registrar(f, "Vistoria registrada.", null, null, nome);
        return ficha(f);
    }

    @Transactional
    public FiscalizacaoResponseDTO atualizar(Long id, FiscalizacaoRequestDTO dto, String emailAutor) {
        Fiscalizacao f = obter(id);
        exigirEditavel(f);
        String nome = nomeDe(emailAutor);
        aplicar(f, dto, nome);
        fiscalizacaoRepository.save(f);
        registrar(f, "Dados da vistoria atualizados.", null, null, nome);
        return ficha(f);
    }

    @Transactional
    public FiscalizacaoResponseDTO mudarResultado(Long id, FiscalizacaoResultadoDTO dto, String emailAutor) {
        Fiscalizacao f = obter(id);
        ResultadoFiscalizacao anterior = f.getResultado();
        ResultadoFiscalizacao destino = dto.getResultado();
        if (anterior == destino) {
            throw new BusinessException("A vistoria ja esta " + destino.getRotulo().toLowerCase() + ".");
        }
        if (!anterior.podeIrPara(destino)) {
            throw new BusinessException("Nao e possivel passar de " + anterior.getRotulo() + " para " + destino.getRotulo() + ".");
        }
        if (dto.getProvidencias() != null) {
            f.setProvidencias(dto.getProvidencias());
        }
        if (dto.getPrazoRegularizacao() != null) {
            validarPrazo(dto.getPrazoRegularizacao(), f.getDataHora());
            f.setPrazoRegularizacao(dto.getPrazoRegularizacao());
        }
        if (destino == ResultadoFiscalizacao.IRREGULAR && (f.getProvidencias() == null || f.getPrazoRegularizacao() == null)) {
            throw new BusinessException("Para marcar como irregular, informe as providencias e o prazo de regularizacao.");
        }
        f.setResultado(destino);
        fiscalizacaoRepository.save(f);
        String texto = "Resultado: " + anterior.getRotulo() + " → " + destino.getRotulo() + (dto.getObservacao() != null ? " · " + dto.getObservacao() : "");
        registrar(f, texto, anterior, destino, nomeDe(emailAutor));
        return ficha(f);
    }

    @Transactional
    public FiscalizacaoResponseDTO adicionarProvidencia(Long id, String texto, String emailAutor) {
        Fiscalizacao f = obter(id);
        exigirEditavel(f);
        registrar(f, "Providência: " + texto, null, null, nomeDe(emailAutor));
        return ficha(f);
    }

    /** Gera uma ocorrencia a partir da vistoria, pelo fluxo normal de registro, em nome de quem esta logado. */
    @Transactional
    public FiscalizacaoResponseDTO gerarOcorrencia(Long id, FiscalizacaoOcorrenciaDTO dto, String emailAutor) {
        Fiscalizacao f = obter(id);
        if (f.getSolicitacao() != null) {
            throw new BusinessException("Esta vistoria ja tem a ocorrencia " + String.format("#URB-%04d", f.getSolicitacao().getId()) + ".");
        }
        if (f.getResultado() == ResultadoFiscalizacao.REGULAR) {
            throw new BusinessException("Uma vistoria regular nao gera ocorrencia.");
        }
        pessoaRepository.findByEmail(emailAutor).orElseThrow(() -> new BusinessException(
                "Seu usuario precisa ter cadastro de pessoa para abrir ocorrencias. Faca o cadastro e tente de novo."));
        String descricao = f.getTipo().getRotulo() + " (vistoria #" + f.getId() + "): " + f.getDescricao();
        ProblemaRequestDTO p = new ProblemaRequestDTO();
        p.setCategoria(dto.getCategoria());
        p.setLocalizacao(f.getLocal());
        p.setBairro(f.getBairro() != null ? f.getBairro().getNome() : null);
        p.setDescricao(descricao.length() > 1000 ? descricao.substring(0, 997) + "..." : descricao);
        p.setPrioridade(dto.getPrioridade() != null ? dto.getPrioridade() : Prioridade.MEDIA);
        Solicitacao s = solicitacaoService.registrarCompleto(p, emailAutor);
        f.setSolicitacao(s);
        fiscalizacaoRepository.save(f);
        registrar(f, "Ocorrência " + String.format("#URB-%04d", s.getId()) + " gerada a partir desta vistoria.", null, null, nomeDe(emailAutor));
        return ficha(f);
    }

    /** Liga a vistoria a uma ocorrencia que ja existe (ou desfaz o vinculo quando solicitacaoId e nulo). */
    @Transactional
    public FiscalizacaoResponseDTO vincularOcorrencia(Long id, Long solicitacaoId, String emailAutor) {
        Fiscalizacao f = obter(id);
        String nome = nomeDe(emailAutor);
        if (solicitacaoId == null) {
            if (f.getSolicitacao() == null) {
                throw new BusinessException("Esta vistoria nao tem ocorrencia ligada.");
            }
            registrar(f, "Ocorrência " + String.format("#URB-%04d", f.getSolicitacao().getId()) + " desligada da vistoria.", null, null, nome);
            f.setSolicitacao(null);
        } else {
            Solicitacao s = solicitacaoRepository.findById(solicitacaoId)
                    .orElseThrow(() -> new ResourceNotFoundException("Solicitacao nao encontrada com id: " + solicitacaoId));
            if (f.getSolicitacao() != null && f.getSolicitacao().getId().equals(s.getId())) {
                throw new BusinessException("Esta ocorrencia ja esta ligada a vistoria.");
            }
            f.setSolicitacao(s);
            registrar(f, "Ocorrência " + String.format("#URB-%04d", s.getId()) + " ligada à vistoria.", null, null, nome);
        }
        fiscalizacaoRepository.save(f);
        return ficha(f);
    }

    // Vistoria ja decidida (regular/regularizada), com ocorrencia ou com providencias avancadas fica como registro: so a pendente sai
    @Transactional
    public void excluir(Long id) {
        Fiscalizacao f = obter(id);
        if (f.getResultado() != ResultadoFiscalizacao.PENDENTE || f.getSolicitacao() != null) {
            throw new BusinessException("Vistoria com resultado definido ou com ocorrencia ligada fica como registro e nao pode ser excluida.");
        }
        arquivoService.apagarDaFiscalizacao(id);
        historicoRepository.deleteByFiscalizacaoId(id);
        fiscalizacaoRepository.delete(f);
    }

    private Fiscalizacao obter(Long id) {
        return fiscalizacaoRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Fiscalizacao nao encontrada com id: " + id));
    }

    private void exigirEditavel(Fiscalizacao f) {
        if (f.getResultado().isFinal()) {
            throw new BusinessException("Uma vistoria " + f.getResultado().getRotulo().toLowerCase() + " nao pode mais ser alterada.");
        }
    }

    private FiscalizacaoResponseDTO ficha(Fiscalizacao f) {
        return new FiscalizacaoResponseDTO(f, LocalDate.now(),
                historicoRepository.findByFiscalizacaoIdOrderByDataDescIdDesc(f.getId()).stream().map(FiscalizacaoHistoricoResponseDTO::new).toList(),
                arquivoService.listarDaFiscalizacao(f.getId()));
    }

    private void registrar(Fiscalizacao f, String texto, ResultadoFiscalizacao anterior, ResultadoFiscalizacao novo, String autor) {
        historicoRepository.save(new FiscalizacaoHistorico(f, texto.length() > 1000 ? texto.substring(0, 997) + "..." : texto, anterior, novo, autor));
    }

    private String nomeDe(String email) {
        return pessoaRepository.findByEmail(email).map(Pessoa::getNome).orElse(email);
    }

    private static String vazioParaNulo(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }

    private void validarPrazo(LocalDate prazo, LocalDateTime dataHora) {
        if (prazo.isBefore(dataHora.toLocalDate())) {
            throw new BusinessException("O prazo de regularizacao nao pode ser anterior a data da vistoria.");
        }
    }

    private void aplicar(Fiscalizacao f, FiscalizacaoRequestDTO dto, String nomeAutor) {
        if (dto.getPrazoRegularizacao() != null) {
            validarPrazo(dto.getPrazoRegularizacao(), dto.getDataHora());
        }
        Bairro bairro = null;
        if (dto.getBairroId() != null) {
            bairro = bairroRepository.findById(dto.getBairroId())
                    .orElseThrow(() -> new ResourceNotFoundException("Bairro nao encontrado com id: " + dto.getBairroId()));
            if (!bairro.isAtivo() && (f.getBairro() == null || !f.getBairro().getId().equals(bairro.getId()))) {
                throw new BusinessException("O bairro escolhido esta desativado.");
            }
        }
        f.setDataHora(dto.getDataHora());
        f.setLocal(dto.getLocal());
        f.setBairro(bairro);
        f.setTipo(dto.getTipo());
        f.setDescricao(dto.getDescricao());
        f.setFiscal(dto.getFiscal() != null ? dto.getFiscal() : nomeAutor);
        f.setProvidencias(dto.getProvidencias());
        f.setPrazoRegularizacao(dto.getPrazoRegularizacao());
    }
}

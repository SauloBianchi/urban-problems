package com.projeto.problemasurbanos.service;

import com.projeto.problemasurbanos.dto.ProblemaRequestDTO;
import com.projeto.problemasurbanos.dto.SolicitacaoRequestDTO;
import com.projeto.problemasurbanos.dto.SolicitacaoStatusUpdateDTO;
import com.projeto.problemasurbanos.entity.*;
import com.projeto.problemasurbanos.exception.BusinessException;
import com.projeto.problemasurbanos.exception.ResourceNotFoundException;
import com.projeto.problemasurbanos.repository.AtualizacaoRepository;
import com.projeto.problemasurbanos.repository.PessoaRepository;
import com.projeto.problemasurbanos.repository.ProblemaRepository;
import com.projeto.problemasurbanos.repository.SolicitacaoRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class SolicitacaoService {

    // RN2 - limite de solicitacoes iguais por pessoa dentro dessa janela de tempo
    private static final int LIMITE_SOLICITACOES_IGUAIS = 3;
    private static final int JANELA_HORAS_LIMITE = 24;
    private static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final SolicitacaoRepository solicitacaoRepository;
    private final ProblemaRepository problemaRepository;
    private final PessoaRepository pessoaRepository;
    private final AtualizacaoRepository atualizacaoRepository;
    private final NotificacaoService notificacoes;
    private final CategoriaService categoriaService;
    private final ProblemaService problemaService;

    public SolicitacaoService(SolicitacaoRepository solicitacaoRepository,
                               ProblemaRepository problemaRepository,
                               PessoaRepository pessoaRepository,
                               AtualizacaoRepository atualizacaoRepository,
                               NotificacaoService notificacoes, CategoriaService categoriaService,
                               ProblemaService problemaService) {
        this.solicitacaoRepository = solicitacaoRepository;
        this.problemaRepository = problemaRepository;
        this.pessoaRepository = pessoaRepository;
        this.atualizacaoRepository = atualizacaoRepository;
        this.notificacoes = notificacoes;
        this.categoriaService = categoriaService;
        this.problemaService = problemaService;
    }

    @Transactional
    public Solicitacao registrar(SolicitacaoRequestDTO dto, String emailAutenticado) {
        Problema problema = problemaRepository.findById(dto.getProblemaId())
                .orElseThrow(() -> new ResourceNotFoundException("Problema nao encontrado com id: " + dto.getProblemaId()));
        Pessoa pessoa = pessoaRepository.buscarComTrava(dto.getPessoaId())
                .orElseThrow(() -> new ResourceNotFoundException("Pessoa nao encontrada com id: " + dto.getPessoaId()));

        // Ninguem abre solicitacao em nome de outra pessoa
        if (!pessoa.getEmail().equalsIgnoreCase(emailAutenticado)) {
            throw new AccessDeniedException("Voce so pode abrir solicitacoes em seu proprio nome.");
        }

        // Conta bloqueada pela equipe (abuso): nao abre novas solicitacoes ate a data informada
        if (pessoa.getBloqueadaAte() != null && !pessoa.getBloqueadaAte().isBefore(LocalDate.now())) {
            throw new BusinessException("Sua conta está bloqueada para novas solicitações até "
                    + pessoa.getBloqueadaAte().format(DIA) + ".");
        }

        // RN2 - pessoa nao pode abrir dezenas de solicitacoes iguais em pouco tempo
        validarLimiteDeSolicitacoesIguais(pessoa, problema);

        Solicitacao solicitacao = new Solicitacao();
        solicitacao.setProblema(problema);
        solicitacao.setPessoa(pessoa);
        solicitacao.setStatus(StatusSolicitacao.ABERTA);

        // RN3 - prazo calculado a partir da prioridade, nunca recebido via JSON
        solicitacao.setPrazo(calcularPrazo(LocalDate.now(), problema.getPrioridade()));

        Solicitacao salva = solicitacaoRepository.save(solicitacao);
        registrarAtualizacao(salva, TipoAtualizacao.ABERTURA,
                "Solicitação aberta. Prazo de atendimento: " + salva.getPrazo().format(DIA) + ".", pessoa.getNome());
        notificacoes.notificarAdmins("Nova solicitação " + protocolo(salva) + ": " + categoriaService.nome(problema.getCategoria())
                + " em " + problema.getLocalizacao(), salva.getId(), pessoa.getId());
        notificacoes.notificarProximos(problema, pessoa.getId(), salva.getId(), protocolo(salva), categoriaService.nome(problema.getCategoria()));
        return salva;
    }

    // Registro pelo munícipe: cria o problema E a solicitacao numa unica transacao.
    // Se qualquer regra falhar (RN2, conta bloqueada, categoria invalida), nada fica gravado (sem problema "orfao").
    @Transactional
    public Solicitacao registrarCompleto(ProblemaRequestDTO dto, String emailAutenticado) {
        Pessoa pessoa = pessoaRepository.findByEmail(emailAutenticado)
                .orElseThrow(() -> new ResourceNotFoundException("Pessoa nao encontrada."));
        dto.setCodigo(null); // quem registra pela tela nao escolhe o codigo: o sistema gera um unico
        Problema problema = problemaService.cadastrar(dto);
        SolicitacaoRequestDTO req = new SolicitacaoRequestDTO();
        req.setProblemaId(problema.getId());
        req.setPessoaId(pessoa.getId());
        return registrar(req, emailAutenticado);
    }

    // RN2 - Limite de solicitacoes iguais (mesma pessoa + mesma categoria + mesma localizacao) em 24h
    private void validarLimiteDeSolicitacoesIguais(Pessoa pessoa, Problema problema) {
        LocalDateTime desde = LocalDateTime.now().minusHours(JANELA_HORAS_LIMITE);
        long quantidade = solicitacaoRepository
                .countByPessoaIdAndProblema_CategoriaAndProblema_LocalizacaoIgnoreCaseAndDataAberturaGreaterThanEqual(
                        pessoa.getId(), problema.getCategoria(), problema.getLocalizacao(), desde);

        if (quantidade >= LIMITE_SOLICITACOES_IGUAIS) {
            throw new BusinessException(
                    "Limite de " + LIMITE_SOLICITACOES_IGUAIS + " solicitacoes iguais atingido para esta pessoa "
                            + "nesta regiao nas ultimas " + JANELA_HORAS_LIMITE + "h.");
        }
    }

    // RN3 - prioridade mais alta = prazo menor
    private LocalDate calcularPrazo(LocalDate dataBase, Prioridade prioridade) {
        return switch (prioridade) {
            case ALTA -> dataBase.plusDays(2);
            case MEDIA -> dataBase.plusDays(5);
            case BAIXA -> dataBase.plusDays(10);
        };
    }

    // ---- Consultas: todas passam pela RN4 antes de devolver os dados ----

    @Transactional
    public List<Solicitacao> listarTodas() {
        atualizarSolicitacoesAtrasadas();
        return solicitacaoRepository.findAll();
    }

    // Municipe so ve as proprias; administrador ve qualquer uma
    @Transactional
    public Solicitacao buscarPorId(Long id, String email, boolean admin) {
        atualizarSolicitacoesAtrasadas();
        return comAcesso(id, email, admin);
    }

    @Transactional
    public List<Solicitacao> listarPorPessoa(Long pessoaId) {
        atualizarSolicitacoesAtrasadas();
        return solicitacaoRepository.findByPessoaId(pessoaId);
    }

    @Transactional
    public List<Solicitacao> listarPorProblema(Long problemaId) {
        atualizarSolicitacoesAtrasadas();
        return solicitacaoRepository.findByProblemaId(problemaId);
    }

    @Transactional
    public List<Solicitacao> listarPorStatus(StatusSolicitacao status) {
        atualizarSolicitacoesAtrasadas();
        return solicitacaoRepository.findByStatus(status);
    }

    // Busca interna, sem efeitos colaterais
    private Solicitacao obterPorId(Long id) {
        return solicitacaoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Solicitacao nao encontrada com id: " + id));
    }

    private Solicitacao comAcesso(Long id, String email, boolean admin) {
        Solicitacao s = obterPorId(id);
        if (!admin && !s.getPessoa().getEmail().equalsIgnoreCase(email)) {
            throw new AccessDeniedException("Voce nao tem acesso a esta solicitacao.");
        }
        return s;
    }

    @Transactional
    public Solicitacao atualizarStatus(Long id, SolicitacaoStatusUpdateDTO dto, String emailAutor) {
        Solicitacao solicitacao = obterPorId(id);
        StatusSolicitacao statusAnterior = solicitacao.getStatus();
        String responsavelAnterior = solicitacao.getResponsavel();
        StatusSolicitacao novoStatus = dto.getStatus();

        boolean statusMuda = !statusAnterior.equals(novoStatus);

        // Validação de transição de estado SOMENTE quando o status muda
        if (statusMuda && !statusAnterior.podeIrPara(novoStatus)) {
            throw new BusinessException("Nao e possivel mudar de " + rotulo(statusAnterior) + " para " + rotulo(novoStatus));
        }

        // RN1 - solicitacao encerrada so pode voltar para ABERTA, e somente com justificativa
        if (statusAnterior == StatusSolicitacao.ENCERRADA && statusMuda && novoStatus != StatusSolicitacao.ENCERRADA) {
            if (novoStatus != StatusSolicitacao.ABERTA) {
                throw new BusinessException(
                        "Uma solicitacao encerrada so pode voltar para ABERTA, e somente com justificativa.");
            }
            if (dto.getJustificativaReabertura() == null || dto.getJustificativaReabertura().isBlank()) {
                throw new BusinessException(
                        "Uma solicitacao encerrada so pode ser reaberta com uma justificativa.");
            }
            solicitacao.setJustificativaReabertura(dto.getJustificativaReabertura());
            // Limpa a data de conclusão ao reabrir
            solicitacao.setConcluidoEm(null);
            // Novo prazo a partir da reabertura; senao ela voltaria ja vencida e viraria ATRASADA na hora (RN4)
            solicitacao.setPrazo(calcularPrazo(LocalDate.now(), solicitacao.getProblema().getPrioridade()));
        }

        // RN4 - ao sair de ATRASADA para EM_ANDAMENTO, recalcula o prazo a partir de agora
        if (statusAnterior == StatusSolicitacao.ATRASADA && novoStatus == StatusSolicitacao.EM_ANDAMENTO) {
            solicitacao.setPrazo(calcularPrazo(LocalDate.now(), solicitacao.getProblema().getPrioridade()));
        }

        solicitacao.setStatus(novoStatus);

        // Define data de conclusão ao encerrar
        if (novoStatus == StatusSolicitacao.ENCERRADA && statusAnterior != StatusSolicitacao.ENCERRADA) {
            solicitacao.setConcluidoEm(LocalDateTime.now());
        }

        if (dto.getResponsavel() != null) {
            solicitacao.setResponsavel(dto.getResponsavel());
        }
        if (dto.getResolucao() != null) {
            solicitacao.setResolucao(dto.getResolucao());
        }
        Solicitacao salva = solicitacaoRepository.save(solicitacao);

        // Linha do tempo: registra o que mudou
        List<String> partes = new ArrayList<>();
        if (statusAnterior != novoStatus) {
            partes.add("Status: " + rotulo(statusAnterior) + " → " + rotulo(novoStatus));
        }
        if (dto.getResponsavel() != null && !dto.getResponsavel().isBlank()
                && !dto.getResponsavel().equals(responsavelAnterior)) {
            partes.add("Responsável: " + dto.getResponsavel());
        }
        if (novoStatus == StatusSolicitacao.ENCERRADA && dto.getResolucao() != null && !dto.getResolucao().isBlank()) {
            partes.add("Resolução: " + dto.getResolucao());
        }
        if (statusAnterior == StatusSolicitacao.ENCERRADA && novoStatus == StatusSolicitacao.ABERTA) {
            partes.add("Reaberta (" + dto.getJustificativaReabertura() + "). Novo prazo: " + salva.getPrazo().format(DIA));
        }
        if (!partes.isEmpty()) {
            registrarAtualizacao(salva, TipoAtualizacao.STATUS, String.join(" · ", partes), nomeDe(emailAutor));
            if (!salva.getPessoa().getEmail().equalsIgnoreCase(emailAutor)) {
                // encerrar e um motivo proprio ("concluida"); as demais mudancas seguem a opcao "status atualizado"
                TipoNotificacao motivo = (novoStatus == StatusSolicitacao.ENCERRADA && statusAnterior != StatusSolicitacao.ENCERRADA)
                        ? TipoNotificacao.CONCLUIDA : TipoNotificacao.STATUS_ATUALIZADO;
                notificacoes.notificar(salva.getPessoa(), motivo, "Sua solicitação " + protocolo(salva) + " foi atualizada: "
                        + String.join(" · ", partes), salva.getId());
            }
        }
        return salva;
    }

    // RN4 - solicitacoes com prazo vencido (e ainda nao encerradas) mudam para ATRASADA automaticamente
    @Transactional
    public void atualizarSolicitacoesAtrasadas() {
        List<Solicitacao> vencidas = solicitacaoRepository.findByStatusInAndPrazoBefore(
                List.of(StatusSolicitacao.ABERTA, StatusSolicitacao.EM_ANDAMENTO), LocalDate.now());

        for (Solicitacao solicitacao : vencidas) {
            StatusSolicitacao anterior = solicitacao.getStatus();
            // outra execucao (agendador ou outra consulta) pode ter marcado esta solicitacao agora mesmo
            if (solicitacaoRepository.mudarStatusSe(solicitacao.getId(), anterior, StatusSolicitacao.ATRASADA) == 0) {
                continue;
            }
            solicitacao.setStatus(StatusSolicitacao.ATRASADA);
            registrarAtualizacao(solicitacao, TipoAtualizacao.STATUS,
                    "Prazo de " + solicitacao.getPrazo().format(DIA) + " vencido. Status: "
                            + rotulo(anterior) + " → " + rotulo(StatusSolicitacao.ATRASADA), "Sistema");
            String aviso = "A solicitação " + protocolo(solicitacao) + " passou do prazo e está atrasada.";
            notificacoes.notificar(solicitacao.getPessoa(), TipoNotificacao.ATRASO, aviso, solicitacao.getId());
            notificacoes.notificarAdmins(aviso, solicitacao.getId(), solicitacao.getPessoa().getId());
        }
        solicitacaoRepository.saveAll(vencidas);
    }

    // ---- Linha do tempo e comentarios ----

    @Transactional(readOnly = true)
    public List<Atualizacao> listarAtualizacoes(Long solicitacaoId, String email, boolean admin) {
        comAcesso(solicitacaoId, email, admin);
        return atualizacaoRepository.findBySolicitacaoIdOrderByDataAscIdAsc(solicitacaoId);
    }

    @Transactional
    public Atualizacao comentar(Long solicitacaoId, String texto, String email, boolean admin) {
        Solicitacao s = comAcesso(solicitacaoId, email, admin);
        Atualizacao a = registrarAtualizacao(s, TipoAtualizacao.COMENTARIO, texto.trim(), nomeDe(email));
        String aviso = "Novo comentário de " + nomeDe(email) + " em " + protocolo(s) + ".";
        if (s.getPessoa().getEmail().equalsIgnoreCase(email)) {
            notificacoes.notificarAdmins(aviso, s.getId(), s.getPessoa().getId());
        } else {
            notificacoes.notificar(s.getPessoa(), TipoNotificacao.OBSERVACAO_PUBLICA, aviso, s.getId());
        }
        return a;
    }

    private String protocolo(Solicitacao s) {
        return String.format("#URB-%04d", s.getId());
    }


    private Atualizacao registrarAtualizacao(Solicitacao s, TipoAtualizacao tipo, String texto, String autor) {
        Atualizacao a = new Atualizacao();
        a.setSolicitacao(s);
        a.setTipo(tipo);
        a.setTexto(texto.length() > 1200 ? texto.substring(0, 1200) : texto);
        a.setAutor(autor);
        return atualizacaoRepository.save(a);
    }

    public boolean pessoaTemEmail(Long pessoaId, String email) {
        return pessoaRepository.findById(pessoaId).map(p -> p.getEmail().equalsIgnoreCase(email)).orElse(false);
    }

    private String nomeDe(String email) {
        return pessoaRepository.findByEmail(email).map(Pessoa::getNome).orElse(email);
    }

    private String rotulo(StatusSolicitacao s) {
        return switch (s) {
            case ABERTA -> "Aberta";
            case EM_ANDAMENTO -> "Em andamento";
            case ATRASADA -> "Atrasada";
            case ENCERRADA -> "Encerrada";
        };
    }

    // ---- Estatisticas (portal publico e painel) ----

    // Somente leitura: o endpoint e publico e nao pode gravar nada. O atraso (RN4) e aplicado pelo
    // AtrasoScheduler e a cada consulta autenticada.
    @Transactional(readOnly = true)
    public Map<String, Object> estatisticas() {
        List<Solicitacao> todas = solicitacaoRepository.findAll();
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("total", todas.size());
        for (StatusSolicitacao st : StatusSolicitacao.values()) {
            r.put(st.name(), todas.stream().filter(s -> s.getStatus() == st).count());
        }
        r.put("porCategoria", todas.stream().collect(Collectors.groupingBy(
                s -> s.getProblema().getCategoria(), LinkedHashMap::new, Collectors.counting())));
        long encerradas = todas.stream().filter(s -> s.getStatus() == StatusSolicitacao.ENCERRADA).count();
        r.put("percentualResolvido", todas.isEmpty() ? 0 : Math.round(encerradas * 100.0 / todas.size()));
        return r;
    }
}

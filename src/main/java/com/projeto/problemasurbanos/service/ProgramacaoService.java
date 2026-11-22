package com.projeto.problemasurbanos.service;

import com.projeto.problemasurbanos.dto.AtividadeRequestDTO;
import com.projeto.problemasurbanos.dto.AtividadeResponseDTO;
import com.projeto.problemasurbanos.dto.PaginaDTO;
import com.projeto.problemasurbanos.entity.AtividadeProgramada;
import com.projeto.problemasurbanos.entity.Bairro;
import com.projeto.problemasurbanos.entity.Equipe;
import com.projeto.problemasurbanos.entity.Pessoa;
import com.projeto.problemasurbanos.entity.Prioridade;
import com.projeto.problemasurbanos.entity.Secretaria;
import com.projeto.problemasurbanos.entity.SituacaoAtividade;
import com.projeto.problemasurbanos.entity.TipoAtividade;
import com.projeto.problemasurbanos.exception.BusinessException;
import com.projeto.problemasurbanos.exception.ResourceNotFoundException;
import com.projeto.problemasurbanos.repository.AtividadeProgramadaRepository;
import com.projeto.problemasurbanos.repository.BairroRepository;
import com.projeto.problemasurbanos.repository.EquipeRepository;
import com.projeto.problemasurbanos.repository.PessoaRepository;
import com.projeto.problemasurbanos.repository.SecretariaRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;

/**
 * Programacao de servicos (poda, limpeza, manutencao, inspecao...), em lista e em calendario. Moradores veem so as atividades
 * publicas que nao foram canceladas, sem responsavel, equipe nem observacoes; a equipe gerencia todas. Concluida e cancelada
 * sao situacoes finais (nao se edita nem se reabre). "Atrasada" e um indicador calculado, nao uma situacao.
 */
@Service
public class ProgramacaoService {

    private static final LocalDate DATA_MINIMA = LocalDate.of(1900, 1, 1);
    private static final LocalDate DATA_MAXIMA = LocalDate.of(2999, 12, 31);
    private static final int MAX_CALENDARIO = 500;

    private final AtividadeProgramadaRepository atividadeRepository;
    private final BairroRepository bairroRepository;
    private final EquipeRepository equipeRepository;
    private final SecretariaRepository secretariaRepository;
    private final PessoaRepository pessoaRepository;

    public ProgramacaoService(AtividadeProgramadaRepository atividadeRepository, BairroRepository bairroRepository,
                              EquipeRepository equipeRepository, SecretariaRepository secretariaRepository, PessoaRepository pessoaRepository) {
        this.atividadeRepository = atividadeRepository;
        this.bairroRepository = bairroRepository;
        this.equipeRepository = equipeRepository;
        this.secretariaRepository = secretariaRepository;
        this.pessoaRepository = pessoaRepository;
    }

    @Transactional(readOnly = true)
    public PaginaDTO<AtividadeResponseDTO> listar(boolean admin, boolean todas, LocalDate de, LocalDate ate, Long bairroId,
                                                  SituacaoAtividade situacao, TipoAtividade tipo, Long equipeId, String busca,
                                                  int pagina, int tamanho) {
        LocalDate hoje = LocalDate.now();
        PageRequest pr = PageRequest.of(Math.max(0, pagina), Math.min(Math.max(1, tamanho), 50),
                Sort.by(Sort.Order.asc("dataPrevista"), Sort.Order.asc("id")));
        return new PaginaDTO<>(consultar(admin && todas, de, ate, bairroId, situacao, tipo, equipeId, busca, pr),
                a -> new AtividadeResponseDTO(a, admin, hoje));
    }

    /** Todas as atividades do mes (ate 500), para a visao em calendario. */
    @Transactional(readOnly = true)
    public List<AtividadeResponseDTO> calendario(boolean admin, boolean todas, int ano, int mes, Long bairroId) {
        if (ano < 1900 || ano > 2999 || mes < 1 || mes > 12) {
            throw new BusinessException("Informe um ano e um mes validos.");
        }
        YearMonth ym = YearMonth.of(ano, mes);
        LocalDate hoje = LocalDate.now();
        PageRequest pr = PageRequest.of(0, MAX_CALENDARIO, Sort.by(Sort.Order.asc("dataPrevista"), Sort.Order.asc("id")));
        return consultar(admin && todas, ym.atDay(1), ym.atEndOfMonth(), bairroId, null, null, null, null, pr)
                .map(a -> new AtividadeResponseDTO(a, admin, hoje)).getContent();
    }

    @Transactional(readOnly = true)
    public AtividadeResponseDTO buscar(Long id, boolean admin) {
        AtividadeProgramada a = obter(id);
        if (!admin && (!a.isPublica() || a.getSituacao() == SituacaoAtividade.CANCELADA)) {
            throw new ResourceNotFoundException("Atividade nao encontrada com id: " + id);
        }
        return new AtividadeResponseDTO(a, admin, LocalDate.now());
    }

    @Transactional
    public AtividadeResponseDTO criar(AtividadeRequestDTO dto, String emailAutor) {
        AtividadeProgramada a = new AtividadeProgramada();
        a.setAutor(pessoaRepository.findByEmail(emailAutor).map(Pessoa::getNome).orElse(emailAutor));
        aplicar(a, dto);
        return new AtividadeResponseDTO(atividadeRepository.save(a), true, LocalDate.now());
    }

    @Transactional
    public AtividadeResponseDTO atualizar(Long id, AtividadeRequestDTO dto) {
        AtividadeProgramada a = obter(id);
        if (a.getSituacao().isFinal()) {
            throw new BusinessException("Uma atividade " + a.getSituacao().getRotulo().toLowerCase() + " nao pode mais ser editada.");
        }
        aplicar(a, dto);
        return new AtividadeResponseDTO(atividadeRepository.save(a), true, LocalDate.now());
    }

    @Transactional
    public AtividadeResponseDTO mudarSituacao(Long id, SituacaoAtividade destino) {
        AtividadeProgramada a = obter(id);
        if (a.getSituacao() == destino) {
            throw new BusinessException("A atividade ja esta " + destino.getRotulo().toLowerCase() + ".");
        }
        if (!a.getSituacao().podeIrPara(destino)) {
            throw new BusinessException("Nao e possivel passar de " + a.getSituacao().getRotulo() + " para " + destino.getRotulo() + ".");
        }
        a.setSituacao(destino);
        a.setConcluidaEm(destino == SituacaoAtividade.CONCLUIDA ? LocalDateTime.now() : null);
        return new AtividadeResponseDTO(atividadeRepository.save(a), true, LocalDate.now());
    }

    // So atividades que ainda nao aconteceram (programada) ou foram canceladas saem; as demais ficam como historico
    @Transactional
    public void excluir(Long id) {
        AtividadeProgramada a = obter(id);
        if (a.getSituacao() == SituacaoAtividade.EM_ANDAMENTO || a.getSituacao() == SituacaoAtividade.CONCLUIDA) {
            throw new BusinessException("Atividade em andamento ou concluida fica no historico: cancele em vez de excluir.");
        }
        atividadeRepository.delete(a);
    }

    private org.springframework.data.domain.Page<AtividadeProgramada> consultar(boolean todas, LocalDate de, LocalDate ate, Long bairroId,
                                                                               SituacaoAtividade situacao, TipoAtividade tipo, Long equipeId,
                                                                               String busca, PageRequest pr) {
        if (de != null && ate != null && ate.isBefore(de)) {
            throw new BusinessException("A data final nao pode ser anterior a data inicial.");
        }
        String b = (busca == null || busca.isBlank()) ? null : busca.trim();
        return atividadeRepository.filtrar(todas, SituacaoAtividade.CANCELADA, de == null ? DATA_MINIMA : de, ate == null ? DATA_MAXIMA : ate,
                bairroId, situacao, tipo, equipeId, b, pr);
    }

    private AtividadeProgramada obter(Long id) {
        return atividadeRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Atividade nao encontrada com id: " + id));
    }

    private void aplicar(AtividadeProgramada a, AtividadeRequestDTO dto) {
        if (dto.getPrazo() != null && dto.getPrazo().isBefore(dto.getDataPrevista())) {
            throw new BusinessException("O prazo nao pode ser anterior a data prevista.");
        }
        Bairro bairro = null;
        if (dto.getBairroId() != null) {
            bairro = bairroRepository.findById(dto.getBairroId())
                    .orElseThrow(() -> new ResourceNotFoundException("Bairro nao encontrado com id: " + dto.getBairroId()));
            if (!bairro.isAtivo() && (a.getBairro() == null || !a.getBairro().getId().equals(bairro.getId()))) {
                throw new BusinessException("O bairro escolhido esta desativado.");
            }
        }
        Equipe equipe = null;
        if (dto.getEquipeId() != null) {
            equipe = equipeRepository.findById(dto.getEquipeId())
                    .orElseThrow(() -> new ResourceNotFoundException("Equipe nao encontrada com id: " + dto.getEquipeId()));
            if (!equipe.isAtiva() && (a.getEquipe() == null || !a.getEquipe().getId().equals(equipe.getId()))) {
                throw new BusinessException("A equipe escolhida esta desativada.");
            }
        }
        Secretaria secretaria = null;
        if (dto.getSecretariaId() != null) {
            secretaria = secretariaRepository.findById(dto.getSecretariaId())
                    .orElseThrow(() -> new ResourceNotFoundException("Secretaria nao encontrada com id: " + dto.getSecretariaId()));
            if (!secretaria.isAtiva() && (a.getSecretaria() == null || !a.getSecretaria().getId().equals(secretaria.getId()))) {
                throw new BusinessException("A secretaria escolhida esta desativada.");
            }
        }
        a.setTitulo(dto.getTitulo());
        a.setTipo(dto.getTipo());
        a.setDescricao(dto.getDescricao());
        a.setResponsavel(dto.getResponsavel());
        a.setEquipe(equipe);
        a.setSecretaria(secretaria);
        a.setBairro(bairro);
        a.setLocal(dto.getLocal());
        a.setDataPrevista(dto.getDataPrevista());
        a.setPrazo(dto.getPrazo());
        a.setPrioridade(dto.getPrioridade() != null ? dto.getPrioridade() : Prioridade.MEDIA);
        a.setObservacoes(dto.getObservacoes());
        a.setPublica(dto.getPublica() == null || dto.getPublica());
    }
}

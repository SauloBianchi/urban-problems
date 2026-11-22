package com.projeto.problemasurbanos.service;

import com.projeto.problemasurbanos.dto.AtividadeResponseDTO;
import com.projeto.problemasurbanos.dto.AvisoResponseDTO;
import com.projeto.problemasurbanos.dto.EquipamentoResponseDTO;
import com.projeto.problemasurbanos.dto.MeuBairroDTO;
import com.projeto.problemasurbanos.dto.ObraResponseDTO;
import com.projeto.problemasurbanos.entity.Bairro;
import com.projeto.problemasurbanos.entity.Problema;
import com.projeto.problemasurbanos.entity.Solicitacao;
import com.projeto.problemasurbanos.entity.SituacaoAtividade;
import com.projeto.problemasurbanos.entity.StatusObra;
import com.projeto.problemasurbanos.entity.StatusSolicitacao;
import com.projeto.problemasurbanos.exception.BusinessException;
import com.projeto.problemasurbanos.exception.ResourceNotFoundException;
import com.projeto.problemasurbanos.repository.AtividadeProgramadaRepository;
import com.projeto.problemasurbanos.repository.AvisoRepository;
import com.projeto.problemasurbanos.repository.BairroRepository;
import com.projeto.problemasurbanos.repository.EquipamentoRepository;
import com.projeto.problemasurbanos.repository.ObraRepository;
import com.projeto.problemasurbanos.repository.PessoaRepository;
import com.projeto.problemasurbanos.repository.SolicitacaoRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * "Meu bairro": panorama de um bairro (o da pessoa, ou o que ela escolher) reunindo o que ja existe: ocorrencias abertas e
 * resolvidas recentemente, servicos programados, obras em andamento, avisos vigentes, equipamentos e categorias que se repetem.
 * So le: nao cria nada e nunca devolve dados de quem abriu uma ocorrencia. Obras, avisos, equipamentos e atividades passam
 * pelas mesmas regras de visibilidade das suas proprias telas (so o publico).
 */
@Service
public class MeuBairroService {

    static final int DIAS_RECENTES = 30;
    static final int DIAS_RECORRENCIA = 90;
    private static final int LIMITE_LISTA = 5;

    private final BairroRepository bairroRepository;
    private final PessoaRepository pessoaRepository;
    private final SolicitacaoRepository solicitacaoRepository;
    private final AtividadeProgramadaRepository atividadeRepository;
    private final ObraRepository obraRepository;
    private final AvisoRepository avisoRepository;
    private final EquipamentoRepository equipamentoRepository;

    public MeuBairroService(BairroRepository bairroRepository, PessoaRepository pessoaRepository, SolicitacaoRepository solicitacaoRepository,
                            AtividadeProgramadaRepository atividadeRepository, ObraRepository obraRepository, AvisoRepository avisoRepository,
                            EquipamentoRepository equipamentoRepository) {
        this.bairroRepository = bairroRepository;
        this.pessoaRepository = pessoaRepository;
        this.solicitacaoRepository = solicitacaoRepository;
        this.atividadeRepository = atividadeRepository;
        this.obraRepository = obraRepository;
        this.avisoRepository = avisoRepository;
        this.equipamentoRepository = equipamentoRepository;
    }

    @Transactional(readOnly = true)
    public MeuBairroDTO consultar(String email, Long bairroIdPedido) {
        Long bairroId = bairroIdPedido;
        if (bairroId == null) {
            bairroId = pessoaRepository.findByEmail(email).map(p -> p.getBairro() != null ? p.getBairro().getId() : null).orElse(null);
        }
        if (bairroId == null) {
            throw new BusinessException("Escolha um bairro para ver as informacoes.");
        }
        final Long id = bairroId;
        Bairro b = bairroRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Bairro nao encontrado com id: " + id));

        LocalDate hoje = LocalDate.now();
        LocalDateTime recentes = hoje.minusDays(DIAS_RECENTES).atStartOfDay();
        LocalDateTime recorrencia = hoje.minusDays(DIAS_RECORRENCIA).atStartOfDay();
        PageRequest topo = PageRequest.of(0, LIMITE_LISTA);
        StatusSolicitacao enc = StatusSolicitacao.ENCERRADA;

        List<MeuBairroDTO.OcorrenciaBairro> abertas = solicitacaoRepository.abertasDoBairro(id, enc, topo).stream().map(this::ocorrencia).toList();
        List<MeuBairroDTO.OcorrenciaBairro> resolvidas = solicitacaoRepository.resolvidasDoBairro(id, enc, recentes, topo).stream().map(this::ocorrencia).toList();

        // atividades que ainda vao acontecer (ou estao em andamento) nos proximos 30 dias; so as publicas e nao canceladas
        List<AtividadeResponseDTO> servicos = atividadeRepository.filtrar(false, SituacaoAtividade.CANCELADA, hoje, hoje.plusDays(DIAS_RECENTES), id,
                        null, null, null, null, PageRequest.of(0, 10, Sort.by(Sort.Order.asc("dataPrevista"), Sort.Order.asc("id"))))
                .getContent().stream().filter(a -> !a.getSituacao().isFinal()).map(a -> new AtividadeResponseDTO(a, false, hoje)).toList();

        List<ObraResponseDTO> obras = obraRepository.filtrar(false, StatusObra.EM_ANDAMENTO, id, null, null, null,
                PageRequest.of(0, LIMITE_LISTA, Sort.by("criadaEm").descending())).getContent().stream()
                .map(o -> new ObraResponseDTO(o, null, null)).toList();

        List<AvisoResponseDTO> avisos = avisoRepository.filtrar(false, hoje, null, id, null,
                PageRequest.of(0, LIMITE_LISTA, Sort.by(Sort.Order.desc("inicio"), Sort.Order.desc("id")))).getContent().stream()
                .map(a -> new AvisoResponseDTO(a, false, hoje)).toList();

        var equipamentos = equipamentoRepository.filtrar(false, null, id, null, null, PageRequest.of(0, 8, Sort.by("nome").ascending()));

        List<MeuBairroDTO.Recorrencia> recorrentes = solicitacaoRepository.categoriasRecorrentes(id, recorrencia, PageRequest.of(0, LIMITE_LISTA)).stream()
                .map(l -> new MeuBairroDTO.Recorrencia((String) l[0], (Long) l[1])).toList();

        return new MeuBairroDTO(
                new MeuBairroDTO.BairroInfo(b.getId(), b.getNome(), b.getRegiao(), b.getDescricao(), b.getReferencia(), b.getInformacoes(),
                        b.getLatitude(), b.getLongitude()),
                solicitacaoRepository.contarAbertasDoBairro(id, enc), solicitacaoRepository.contarResolvidasDoBairro(id, enc, recentes), DIAS_RECENTES,
                abertas, resolvidas, servicos, obras, avisos,
                equipamentos.getTotalElements(), equipamentos.getContent().stream().map(e -> new EquipamentoResponseDTO(e, null)).toList(),
                DIAS_RECORRENCIA, recorrentes);
    }

    // Sem pessoa, sem descricao e sem apoios: so o que ja e publico na comunidade
    private MeuBairroDTO.OcorrenciaBairro ocorrencia(Solicitacao s) {
        Problema p = s.getProblema();
        return new MeuBairroDTO.OcorrenciaBairro(s.getId(), String.format("#URB-%04d", s.getId()), p.getCategoria(), p.getLocalizacao(),
                p.getPrioridade(), s.getStatus(), s.getDataAbertura(), s.getConcluidoEm());
    }
}

package com.projeto.problemasurbanos.service;

import com.projeto.problemasurbanos.dto.RelacionadosDTO;
import com.projeto.problemasurbanos.dto.RelacionadosDTO.Grupo;
import com.projeto.problemasurbanos.dto.RelacionadosDTO.Item;
import com.projeto.problemasurbanos.entity.Arquivo;
import com.projeto.problemasurbanos.entity.AtividadeProgramada;
import com.projeto.problemasurbanos.entity.Aviso;
import com.projeto.problemasurbanos.entity.Bairro;
import com.projeto.problemasurbanos.entity.Equipamento;
import com.projeto.problemasurbanos.entity.Fiscalizacao;
import com.projeto.problemasurbanos.entity.Infraestrutura;
import com.projeto.problemasurbanos.entity.Intervencao;
import com.projeto.problemasurbanos.entity.Obra;
import com.projeto.problemasurbanos.entity.Secretaria;
import com.projeto.problemasurbanos.entity.ServicoPublico;
import com.projeto.problemasurbanos.entity.SituacaoAtividade;
import com.projeto.problemasurbanos.entity.Solicitacao;
import com.projeto.problemasurbanos.entity.UsoMaterial;
import com.projeto.problemasurbanos.exception.ResourceNotFoundException;
import com.projeto.problemasurbanos.repository.ArquivoRepository;
import com.projeto.problemasurbanos.repository.AtividadeProgramadaRepository;
import com.projeto.problemasurbanos.repository.AvisoRepository;
import com.projeto.problemasurbanos.repository.BairroRepository;
import com.projeto.problemasurbanos.repository.EquipamentoRepository;
import com.projeto.problemasurbanos.repository.FiscalizacaoRepository;
import com.projeto.problemasurbanos.repository.InfraestruturaRepository;
import com.projeto.problemasurbanos.repository.IntervencaoRepository;
import com.projeto.problemasurbanos.repository.ObraRepository;
import com.projeto.problemasurbanos.repository.SecretariaRepository;
import com.projeto.problemasurbanos.repository.ServicoPublicoRepository;
import com.projeto.problemasurbanos.repository.SolicitacaoRepository;
import com.projeto.problemasurbanos.repository.UsoMaterialRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

/**
 * Navegacao entre registros relacionados (so equipe): a partir de um bairro, obra, secretaria ou ocorrencia, lista o que esta
 * ligado a ele (total e os 8 mais recentes de cada tipo). So le e so junta consultas que ja existem; nao cria dado nenhum.
 * Cada item traz tipo e id; a tela decide para onde leva.
 */
@Service
public class NavegacaoService {

    private static final int LIMITE = 8;
    private static final LocalDateTime INICIO = LocalDate.of(1900, 1, 1).atStartOfDay();
    private static final LocalDateTime FIM = LocalDate.of(2999, 12, 31).atTime(LocalTime.MAX);
    private static final LocalDate DATA_MINIMA = LocalDate.of(1900, 1, 1);
    private static final LocalDate DATA_MAXIMA = LocalDate.of(2999, 12, 31);
    private static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final BairroRepository bairroRepository;
    private final ObraRepository obraRepository;
    private final SecretariaRepository secretariaRepository;
    private final SolicitacaoRepository solicitacaoRepository;
    private final EquipamentoRepository equipamentoRepository;
    private final FiscalizacaoRepository fiscalizacaoRepository;
    private final InfraestruturaRepository infraestruturaRepository;
    private final AtividadeProgramadaRepository atividadeRepository;
    private final AvisoRepository avisoRepository;
    private final ServicoPublicoRepository servicoRepository;
    private final UsoMaterialRepository usoMaterialRepository;
    private final IntervencaoRepository intervencaoRepository;
    private final ArquivoRepository arquivoRepository;

    public NavegacaoService(BairroRepository bairroRepository, ObraRepository obraRepository, SecretariaRepository secretariaRepository,
                            SolicitacaoRepository solicitacaoRepository, EquipamentoRepository equipamentoRepository,
                            FiscalizacaoRepository fiscalizacaoRepository, InfraestruturaRepository infraestruturaRepository,
                            AtividadeProgramadaRepository atividadeRepository, AvisoRepository avisoRepository,
                            ServicoPublicoRepository servicoRepository, UsoMaterialRepository usoMaterialRepository,
                            IntervencaoRepository intervencaoRepository, ArquivoRepository arquivoRepository) {
        this.bairroRepository = bairroRepository;
        this.obraRepository = obraRepository;
        this.secretariaRepository = secretariaRepository;
        this.solicitacaoRepository = solicitacaoRepository;
        this.equipamentoRepository = equipamentoRepository;
        this.fiscalizacaoRepository = fiscalizacaoRepository;
        this.infraestruturaRepository = infraestruturaRepository;
        this.atividadeRepository = atividadeRepository;
        this.avisoRepository = avisoRepository;
        this.servicoRepository = servicoRepository;
        this.usoMaterialRepository = usoMaterialRepository;
        this.intervencaoRepository = intervencaoRepository;
        this.arquivoRepository = arquivoRepository;
    }

    @Transactional(readOnly = true)
    public RelacionadosDTO doBairro(Long id) {
        Bairro b = bairroRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Bairro nao encontrado com id: " + id));
        PageRequest topo = PageRequest.of(0, LIMITE);
        LocalDate hoje = LocalDate.now();
        List<Grupo> g = new ArrayList<>();
        List<Solicitacao> recentes = solicitacaoRepository.recentesDoBairro(id, topo);
        g.add(grupo("ocorrencias", "Ocorrências", solicitacaoRepository.countByProblemaBairroOficialId(id), null, recentes, this::item));
        g.add(grupo("obras", "Obras", obraRepository.filtrar(true, null, id, null, null, null, PageRequest.of(0, LIMITE, Sort.by("id").descending())), this::item));
        g.add(grupo("equipamentos", "Equipamentos", equipamentoRepository.filtrar(true, null, id, null, null, PageRequest.of(0, LIMITE, Sort.by("nome"))), this::item));
        g.add(grupo("fiscalizacoes", "Fiscalizações", fiscalizacaoRepository.filtrar(INICIO, FIM, id, null, null, null, null,
                PageRequest.of(0, LIMITE, Sort.by("dataHora").descending())), this::item));
        g.add(grupo("infraestruturas", "Infraestrutura", infraestruturaRepository.filtrar(true, null, id, null, null, PageRequest.of(0, LIMITE, Sort.by("codigo"))), this::item));
        g.add(grupo("atividades", "Programação de serviços", atividadeRepository.filtrar(true, SituacaoAtividade.CANCELADA, DATA_MINIMA, DATA_MAXIMA,
                id, null, null, null, null, PageRequest.of(0, LIMITE, Sort.by("dataPrevista").descending())), this::item));
        g.add(grupo("avisos", "Avisos (do bairro e da cidade toda)", avisoRepository.filtrar(true, hoje, null, id, null,
                PageRequest.of(0, LIMITE, Sort.by(Sort.Order.desc("inicio"), Sort.Order.desc("id")))), this::item));
        return new RelacionadosDTO(new RelacionadosDTO.Origem("BAIRRO", id, b.getNome()), g);
    }

    @Transactional(readOnly = true)
    public RelacionadosDTO daObra(Long id) {
        Obra o = obraRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Obra nao encontrada com id: " + id));
        List<Grupo> g = new ArrayList<>();
        Page<UsoMaterial> materiais = usoMaterialRepository.filtrar(id, null, null, INICIO.toLocalDate(), DATA_MAXIMA, null,
                PageRequest.of(0, LIMITE, Sort.by(Sort.Order.desc("dataUtilizacao"), Sort.Order.desc("id"))));
        BigDecimal total = BigDecimal.ZERO;
        for (Object[] v : usoMaterialRepository.valoresDoFiltro(id, null, null, INICIO.toLocalDate(), DATA_MAXIMA, null)) {
            total = total.add(UsoMaterial.calcularTotal((BigDecimal) v[0], (BigDecimal) v[1]));
        }
        g.add(grupo("materiais", "Materiais usados", materiais.getTotalElements(), "Custo total: " + NumberFormat.getCurrencyInstance(new Locale("pt", "BR")).format(total),
                materiais.getContent(), this::item));
        List<Arquivo> documentos = arquivoRepository.findByObraIdOrderByDataDescIdDesc(id);
        g.add(grupo("documentos", "Documentos e fotos", documentos.size(), null, documentos.stream().limit(LIMITE).toList(), this::item));
        List<Intervencao> intervencoes = intervencaoRepository.findByObraIdOrderByDataDescIdDesc(id);
        g.add(grupo("intervencoes", "Intervenções em infraestruturas", intervencoes.size(), null, intervencoes.stream().limit(LIMITE).toList(), this::item));
        List<Aviso> avisos = avisoRepository.findByObraIdOrderByIdDesc(id);
        g.add(grupo("avisos", "Avisos", avisos.size(), null, avisos.stream().limit(LIMITE).toList(), this::item));
        return new RelacionadosDTO(new RelacionadosDTO.Origem("OBRA", id, o.getTitulo()), g);
    }

    @Transactional(readOnly = true)
    public RelacionadosDTO daSecretaria(Long id) {
        Secretaria s = secretariaRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Secretaria nao encontrada com id: " + id));
        PageRequest topo = PageRequest.of(0, LIMITE);
        List<Grupo> g = new ArrayList<>();
        g.add(grupo("atividades", "Programação de serviços", atividadeRepository.findBySecretariaIdOrderByDataPrevistaDesc(id, topo), this::item));
        g.add(grupo("obras", "Obras", obraRepository.filtrar(true, null, null, id, null, null, PageRequest.of(0, LIMITE, Sort.by("id").descending())), this::item));
        g.add(grupo("equipamentos", "Equipamentos", equipamentoRepository.findBySecretariaIdOrderByNomeAsc(id, topo), this::item));
        g.add(grupo("avisos", "Avisos", avisoRepository.findBySecretariaIdOrderByIdDesc(id, topo), this::item));
        g.add(grupo("servicos", "Serviços do catálogo", servicoRepository.findBySecretariaIdOrderByNomeAsc(id, topo), this::item));
        return new RelacionadosDTO(new RelacionadosDTO.Origem("SECRETARIA", id, s.getNome()), g);
    }

    @Transactional(readOnly = true)
    public RelacionadosDTO daOcorrencia(Long id) {
        Solicitacao s = solicitacaoRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Solicitacao nao encontrada com id: " + id));
        List<Grupo> g = new ArrayList<>();
        Infraestrutura infra = s.getInfraestrutura();
        g.add(grupo("infraestrutura", "Infraestrutura", infra != null ? 1 : 0, null, infra != null ? List.of(infra) : List.<Infraestrutura>of(), this::item));
        List<Fiscalizacao> fiscs = fiscalizacaoRepository.findBySolicitacaoIdOrderByDataHoraDesc(id);
        g.add(grupo("fiscalizacoes", "Fiscalizações", fiscs.size(), null, fiscs.stream().limit(LIMITE).toList(), this::item));
        List<Intervencao> intervencoes = intervencaoRepository.findBySolicitacaoIdOrderByDataDescIdDesc(id);
        g.add(grupo("intervencoes", "Intervenções", intervencoes.size(), null, intervencoes.stream().limit(LIMITE).toList(), this::item));
        List<UsoMaterial> materiais = usoMaterialRepository.porSolicitacao(id);
        BigDecimal total = materiais.stream().map(UsoMaterial::getCustoTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        g.add(grupo("materiais", "Materiais usados (nas intervenções)", materiais.size(),
                materiais.isEmpty() ? null : "Custo total: " + NumberFormat.getCurrencyInstance(new Locale("pt", "BR")).format(total),
                materiais.stream().limit(LIMITE).toList(), this::item));
        List<Solicitacao> mesmas = solicitacaoRepository.findByProblemaId(s.getProblema().getId()).stream().filter(x -> !x.getId().equals(id)).toList();
        g.add(grupo("mesmoProblema", "Outras ocorrências do mesmo problema", mesmas.size(), null, mesmas.stream().limit(LIMITE).toList(), this::item));
        return new RelacionadosDTO(new RelacionadosDTO.Origem("SOLICITACAO", id, String.format("#URB-%04d", id) + " · " + s.getProblema().getCategoria()), g);
    }

    // ---- montagem ----

    private <T> Grupo grupo(String chave, String rotulo, Page<T> pagina, Function<T, Item> conversor) {
        return grupo(chave, rotulo, pagina.getTotalElements(), null, pagina.getContent(), conversor);
    }

    private <T> Grupo grupo(String chave, String rotulo, long total, String resumo, List<T> itens, Function<T, Item> conversor) {
        return new Grupo(chave, rotulo, total, resumo, itens.stream().map(conversor).toList());
    }

    private Item item(Solicitacao s) {
        return new Item("SOLICITACAO", s.getId(), String.format("#URB-%04d", s.getId()) + " · " + s.getProblema().getCategoria(),
                s.getProblema().getLocalizacao() + " · " + s.getStatus().name());
    }

    private Item item(Obra o) {
        return new Item("OBRA", o.getId(), o.getTitulo(), o.getStatus().getRotulo());
    }

    private Item item(Equipamento e) {
        return new Item("EQUIPAMENTO", e.getId(), e.getNome(), e.getCategoria().getRotulo());
    }

    private Item item(Fiscalizacao f) {
        return new Item("FISCALIZACAO", f.getId(), "Vistoria #" + f.getId() + " · " + f.getTipo().getRotulo(),
                f.getLocal() + " · " + f.getResultado().getRotulo());
    }

    private Item item(Infraestrutura i) {
        return new Item("INFRAESTRUTURA", i.getId(), i.getCodigo(), i.getTipo().getRotulo() + (i.getEndereco() != null ? " · " + i.getEndereco() : ""));
    }

    private Item item(AtividadeProgramada a) {
        return new Item("ATIVIDADE", a.getId(), a.getTitulo(), a.getTipo().getRotulo() + " · " + a.getDataPrevista().format(DIA) + " · " + a.getSituacao().getRotulo());
    }

    private Item item(Aviso a) {
        return new Item("AVISO", a.getId(), a.getTitulo(), a.getCategoria().getRotulo() + " · " + a.getSituacao(LocalDate.now()).getRotulo());
    }

    private Item item(ServicoPublico s) {
        return new Item("SERVICO", s.getId(), s.getNome(), s.isAtivo() ? "Ativo" : "Desativado");
    }

    private Item item(UsoMaterial u) {
        return new Item("MATERIAL", u.getId(), u.getMaterial() + " · " + u.getQuantidade().stripTrailingZeros().toPlainString() + " " + u.getUnidade(),
                u.getDataUtilizacao().format(DIA) + " · " + NumberFormat.getCurrencyInstance(new Locale("pt", "BR")).format(u.getCustoTotal()));
    }

    private Item item(Arquivo a) {
        return new Item("ARQUIVO", a.getId(), a.getTitulo(), a.getCategoria().getRotulo());
    }

    // Uma intervencao leva a ficha da infraestrutura em que foi feita
    private Item item(Intervencao i) {
        return new Item("INFRAESTRUTURA", i.getInfraestrutura().getId(), i.getTipo().getRotulo() + " em " + i.getData().format(DIA),
                i.getInfraestrutura().getCodigo() + " · " + i.getDescricao());
    }
}

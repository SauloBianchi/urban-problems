package com.projeto.problemasurbanos.service;

import com.projeto.problemasurbanos.dto.InfraestruturaRequestDTO;
import com.projeto.problemasurbanos.dto.InfraestruturaResponseDTO;
import com.projeto.problemasurbanos.dto.IntervencaoResponseDTO;
import com.projeto.problemasurbanos.dto.OcorrenciaResumoDTO;
import com.projeto.problemasurbanos.dto.PaginaDTO;
import com.projeto.problemasurbanos.entity.Bairro;
import com.projeto.problemasurbanos.entity.Conservacao;
import com.projeto.problemasurbanos.entity.Infraestrutura;
import com.projeto.problemasurbanos.entity.Solicitacao;
import com.projeto.problemasurbanos.entity.TipoInfraestrutura;
import com.projeto.problemasurbanos.exception.BusinessException;
import com.projeto.problemasurbanos.exception.ResourceNotFoundException;
import com.projeto.problemasurbanos.repository.BairroRepository;
import com.projeto.problemasurbanos.repository.InfraestruturaRepository;
import com.projeto.problemasurbanos.repository.IntervencaoRepository;
import com.projeto.problemasurbanos.repository.SolicitacaoRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cadastro da infraestrutura urbana (so administracao). Cada item tem um codigo unico e nao mutavel (PREFIXO-0001).
 * Itens com intervencoes ou ocorrencias ligadas sao desativados, nao excluidos. A ficha mostra as intervencoes,
 * as ocorrencias ligadas (sem dados pessoais) e os arquivos.
 */
@Service
public class InfraestruturaService {

    private final InfraestruturaRepository infraestruturaRepository;
    private final BairroRepository bairroRepository;
    private final IntervencaoRepository intervencaoRepository;
    private final SolicitacaoRepository solicitacaoRepository;
    private final ArquivoService arquivoService;
    private final HistoricoAlteracaoService historicoService;

    public InfraestruturaService(InfraestruturaRepository infraestruturaRepository, BairroRepository bairroRepository,
                                 IntervencaoRepository intervencaoRepository, SolicitacaoRepository solicitacaoRepository,
                                 ArquivoService arquivoService, HistoricoAlteracaoService historicoService) {
        this.historicoService = historicoService;
        this.infraestruturaRepository = infraestruturaRepository;
        this.bairroRepository = bairroRepository;
        this.intervencaoRepository = intervencaoRepository;
        this.solicitacaoRepository = solicitacaoRepository;
        this.arquivoService = arquivoService;
    }

    @Transactional(readOnly = true)
    public PaginaDTO<InfraestruturaResponseDTO> filtrar(boolean todas, TipoInfraestrutura tipo, Long bairroId,
                                                        Conservacao conservacao, String busca, int pagina, int tamanho) {
        String b = (busca == null || busca.isBlank()) ? null : busca.trim();
        PageRequest pr = PageRequest.of(Math.max(0, pagina), Math.min(Math.max(1, tamanho), 50), Sort.by("codigo").ascending());
        return new PaginaDTO<>(infraestruturaRepository.filtrar(todas, tipo, bairroId, conservacao, b, pr),
                i -> new InfraestruturaResponseDTO(i, null, null, null));
    }

    @Transactional(readOnly = true)
    public InfraestruturaResponseDTO buscar(Long id) {
        return ficha(obter(id));
    }

    @Transactional
    public InfraestruturaResponseDTO criar(InfraestruturaRequestDTO dto) {
        Infraestrutura i = new Infraestrutura();
        i.setTipo(dto.getTipo());
        if (dto.getCodigo() != null) {
            if (infraestruturaRepository.existsByCodigoIgnoreCase(dto.getCodigo())) {
                throw new BusinessException("Ja existe uma infraestrutura com o codigo " + dto.getCodigo() + ".");
            }
            i.setCodigo(dto.getCodigo());
        } else {
            i.setCodigo(gerarCodigo(dto.getTipo()));
        }
        aplicar(i, dto);
        return new InfraestruturaResponseDTO(infraestruturaRepository.save(i), null, null, null);
    }

    // O codigo e o tipo ficam como foram criados (o codigo ja pode estar em documentos e relatorios)
    @Transactional
    public InfraestruturaResponseDTO atualizar(Long id, InfraestruturaRequestDTO dto) {
        Infraestrutura i = obter(id);
        if (dto.getTipo() != i.getTipo()) {
            throw new BusinessException("O tipo nao pode ser alterado depois de criado (o codigo " + i.getCodigo()
                    + " foi gerado a partir dele). Cadastre um novo item e desative este.");
        }
        aplicar(i, dto);
        return new InfraestruturaResponseDTO(infraestruturaRepository.save(i), null, null, null);
    }

    @Transactional
    public InfraestruturaResponseDTO alterarSituacao(Long id, boolean ativo) {
        Infraestrutura i = obter(id);
        i.setAtivo(ativo);
        return new InfraestruturaResponseDTO(infraestruturaRepository.save(i), null, null, null);
    }

    // So itens sem historico (nenhuma intervencao nem ocorrencia) sao excluidos; os arquivos saem junto
    @Transactional
    public void excluir(Long id) {
        Infraestrutura i = obter(id);
        if (intervencaoRepository.countByInfraestruturaId(id) > 0 || solicitacaoRepository.countByInfraestruturaId(id) > 0) {
            throw new BusinessException("Esta infraestrutura tem intervencoes ou ocorrencias registradas: desative em vez de excluir.");
        }
        arquivoService.apagarDaInfraestrutura(id);
        infraestruturaRepository.delete(i);
    }

    /** Liga a ocorrencia a uma infraestrutura (ou desfaz o vinculo quando infraestruturaId e nulo). */
    @Transactional
    public OcorrenciaResumoDTO vincularOcorrencia(Long solicitacaoId, Long infraestruturaId, String emailAutor) {
        Solicitacao s = solicitacaoRepository.findById(solicitacaoId)
                .orElseThrow(() -> new ResourceNotFoundException("Solicitacao nao encontrada com id: " + solicitacaoId));
        String antes = s.getInfraestrutura() != null ? s.getInfraestrutura().getCodigo() : null;
        if (infraestruturaId == null) {
            s.setInfraestrutura(null);
        } else {
            Infraestrutura i = obter(infraestruturaId);
            boolean mudou = s.getInfraestrutura() == null || !s.getInfraestrutura().getId().equals(i.getId());
            if (mudou && !i.isAtivo()) {
                throw new BusinessException("A infraestrutura escolhida esta desativada.");
            }
            s.setInfraestrutura(i);
        }
        String depois = s.getInfraestrutura() != null ? s.getInfraestrutura().getCodigo() : null;
        if (!java.util.Objects.equals(antes, depois)) {
            historicoService.registrar(HistoricoAlteracaoService.SOLICITACAO, solicitacaoId, "Infraestrutura", antes, depois, historicoService.autorDe(emailAutor));
        }
        return new OcorrenciaResumoDTO(solicitacaoRepository.save(s));
    }

    Infraestrutura obter(Long id) {
        return infraestruturaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Infraestrutura nao encontrada com id: " + id));
    }

    private InfraestruturaResponseDTO ficha(Infraestrutura i) {
        return new InfraestruturaResponseDTO(i,
                intervencaoRepository.findByInfraestruturaIdOrderByDataDescIdDesc(i.getId()).stream().map(IntervencaoResponseDTO::new).toList(),
                solicitacaoRepository.findByInfraestruturaIdOrderByDataAberturaDescIdDesc(i.getId()).stream().map(OcorrenciaResumoDTO::new).toList(),
                arquivoService.listarDaInfraestrutura(i.getId(), true));
    }

    // PREFIXO-0001, PREFIXO-0002... (maior numero ja usado + 1). Se dois cadastros simultaneos gerarem o mesmo
    // codigo, a restricao de unicidade do banco recusa o segundo (a tela mostra erro e basta tentar de novo).
    private String gerarCodigo(TipoInfraestrutura tipo) {
        String prefixo = tipo.getPrefixo();
        int maior = 0;
        for (String c : infraestruturaRepository.codigosComPrefixo(prefixo + "-")) {
            String sufixo = c.substring(prefixo.length() + 1);
            if (sufixo.matches("\\d{1,9}")) {
                maior = Math.max(maior, Integer.parseInt(sufixo));
            }
        }
        return String.format("%s-%04d", prefixo, maior + 1);
    }

    private void aplicar(Infraestrutura i, InfraestruturaRequestDTO dto) {
        if ((dto.getLatitude() == null) != (dto.getLongitude() == null)) {
            throw new BusinessException("Informe latitude e longitude juntas, ou nenhuma das duas.");
        }
        Bairro bairro = null;
        if (dto.getBairroId() != null) {
            bairro = bairroRepository.findById(dto.getBairroId())
                    .orElseThrow(() -> new ResourceNotFoundException("Bairro nao encontrado com id: " + dto.getBairroId()));
            boolean mudou = i.getBairro() == null || !i.getBairro().getId().equals(bairro.getId());
            if (mudou && !bairro.isAtivo()) {
                throw new BusinessException("O bairro escolhido esta desativado.");
            }
        }
        i.setDescricao(dto.getDescricao());
        i.setEndereco(dto.getEndereco());
        i.setBairro(bairro);
        i.setLatitude(dto.getLatitude());
        i.setLongitude(dto.getLongitude());
        i.setConservacao(dto.getConservacao());
    }
}

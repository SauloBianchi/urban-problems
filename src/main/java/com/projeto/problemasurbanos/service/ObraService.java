package com.projeto.problemasurbanos.service;

import com.projeto.problemasurbanos.dto.ObraAtualizacaoRequestDTO;
import com.projeto.problemasurbanos.dto.ObraAtualizacaoResponseDTO;
import com.projeto.problemasurbanos.dto.ObraRequestDTO;
import com.projeto.problemasurbanos.dto.ObraResponseDTO;
import com.projeto.problemasurbanos.dto.PaginaDTO;
import com.projeto.problemasurbanos.entity.Bairro;
import com.projeto.problemasurbanos.entity.Equipe;
import com.projeto.problemasurbanos.entity.Obra;
import com.projeto.problemasurbanos.entity.ObraAtualizacao;
import com.projeto.problemasurbanos.entity.Pessoa;
import com.projeto.problemasurbanos.entity.Secretaria;
import com.projeto.problemasurbanos.entity.StatusObra;
import com.projeto.problemasurbanos.exception.BusinessException;
import com.projeto.problemasurbanos.exception.ResourceNotFoundException;
import com.projeto.problemasurbanos.repository.AvisoRepository;
import com.projeto.problemasurbanos.repository.BairroRepository;
import com.projeto.problemasurbanos.repository.EquipeRepository;
import com.projeto.problemasurbanos.repository.IntervencaoRepository;
import com.projeto.problemasurbanos.repository.ObraAtualizacaoRepository;
import com.projeto.problemasurbanos.repository.ObraRepository;
import com.projeto.problemasurbanos.repository.PessoaRepository;
import com.projeto.problemasurbanos.repository.SecretariaRepository;
import com.projeto.problemasurbanos.repository.UsoMaterialRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * Obras e melhorias. O status so muda por atualizacao (ObraAtualizacao), com transicoes validadas aqui no backend:
 * PLANEJADA -> EM_ANDAMENTO | CANCELADA; EM_ANDAMENTO -> CONCLUIDA | SUSPENSA | CANCELADA; SUSPENSA -> EM_ANDAMENTO | CANCELADA.
 * Obra concluida ou cancelada e final: nao muda de status nem e editada.
 */
@Service
public class ObraService {

    private static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final ObraRepository obraRepository;
    private final ObraAtualizacaoRepository atualizacaoRepository;
    private final BairroRepository bairroRepository;
    private final SecretariaRepository secretariaRepository;
    private final EquipeRepository equipeRepository;
    private final PessoaRepository pessoaRepository;
    private final ArquivoService arquivoService;
    private final IntervencaoRepository intervencaoRepository;
    private final UsoMaterialRepository usoMaterialRepository;
    private final AvisoRepository avisoRepository;

    public ObraService(ObraRepository obraRepository, ObraAtualizacaoRepository atualizacaoRepository,
                       BairroRepository bairroRepository, SecretariaRepository secretariaRepository,
                       EquipeRepository equipeRepository, PessoaRepository pessoaRepository, ArquivoService arquivoService,
                       IntervencaoRepository intervencaoRepository, UsoMaterialRepository usoMaterialRepository,
                       AvisoRepository avisoRepository) {
        this.avisoRepository = avisoRepository;
        this.obraRepository = obraRepository;
        this.atualizacaoRepository = atualizacaoRepository;
        this.bairroRepository = bairroRepository;
        this.secretariaRepository = secretariaRepository;
        this.equipeRepository = equipeRepository;
        this.pessoaRepository = pessoaRepository;
        this.arquivoService = arquivoService;
        this.intervencaoRepository = intervencaoRepository;
        this.usoMaterialRepository = usoMaterialRepository;
    }

    // Cidadaos veem so obras publicas; "todas" vale so para a administracao (o controller confere)
    @Transactional(readOnly = true)
    public PaginaDTO<ObraResponseDTO> filtrar(boolean todas, StatusObra status, Long bairroId, Long secretariaId,
                                              Long equipeId, String busca, int pagina, int tamanho) {
        String b = (busca == null || busca.isBlank()) ? null : busca.trim();
        PageRequest pr = PageRequest.of(Math.max(0, pagina), Math.min(Math.max(1, tamanho), 50), Sort.by("criadaEm").descending());
        return new PaginaDTO<>(obraRepository.filtrar(todas, status, bairroId, secretariaId, equipeId, b, pr),
                o -> new ObraResponseDTO(o, null, null));
    }

    @Transactional(readOnly = true)
    public ObraResponseDTO buscar(Long id, boolean admin) {
        Obra o = obter(id);
        if (!o.isPublica() && !admin) {
            throw new ResourceNotFoundException("Obra nao encontrada com id: " + id);
        }
        return detalhe(o, admin);
    }

    @Transactional
    public ObraResponseDTO criar(ObraRequestDTO dto, String emailAutor) {
        StatusObra inicial = dto.getStatusInicial() == null ? StatusObra.PLANEJADA : dto.getStatusInicial();
        if (inicial != StatusObra.PLANEJADA && inicial != StatusObra.EM_ANDAMENTO) {
            throw new BusinessException("Uma obra nova comeca como planejada ou em andamento.");
        }
        Obra o = new Obra();
        aplicar(o, dto);
        o.setStatus(inicial);
        if (inicial == StatusObra.EM_ANDAMENTO && o.getDataInicio() == null) {
            o.setDataInicio(LocalDate.now());
        }
        Obra salva = obraRepository.save(o);
        registrar(salva, "Obra cadastrada.", null, inicial, emailAutor);
        return detalhe(salva, true);
    }

    @Transactional
    public ObraResponseDTO atualizar(Long id, ObraRequestDTO dto, String emailAutor) {
        Obra o = obter(id);
        if (o.getStatus().finalizada()) {
            throw new BusinessException("Uma obra concluida ou cancelada nao pode ser editada.");
        }
        LocalDate previsaoAntes = o.getPrevisaoConclusao();
        aplicar(o, dto);
        Obra salva = obraRepository.save(o);
        // Mudanca de prazo e informacao importante: fica registrada no historico
        if (previsaoAntes == null ? salva.getPrevisaoConclusao() != null : !previsaoAntes.equals(salva.getPrevisaoConclusao())) {
            registrar(salva, "Previsão de conclusão alterada de " + (previsaoAntes == null ? "sem previsão" : previsaoAntes.format(DIA))
                    + " para " + (salva.getPrevisaoConclusao() == null ? "sem previsão" : salva.getPrevisaoConclusao().format(DIA)) + ".",
                    null, null, emailAutor);
        }
        return detalhe(salva, true);
    }

    @Transactional
    public ObraResponseDTO registrarAtualizacao(Long id, ObraAtualizacaoRequestDTO dto, String emailAutor) {
        Obra o = obter(id);
        StatusObra novo = dto.getNovoStatus();
        StatusObra anterior = o.getStatus();
        if (novo != null && novo != anterior) {
            if (!anterior.proximos().contains(novo)) {
                throw new BusinessException("Uma obra " + anterior.getRotulo().toLowerCase() + " nao pode passar para "
                        + novo.getRotulo().toLowerCase() + ".");
            }
            o.setStatus(novo);
            if (novo == StatusObra.EM_ANDAMENTO && o.getDataInicio() == null) {
                o.setDataInicio(LocalDate.now());
            }
            if (novo == StatusObra.CONCLUIDA) {
                o.setDataConclusao(LocalDate.now());
            }
            obraRepository.save(o);
            registrar(o, dto.getTexto(), anterior, novo, emailAutor);
        } else {
            if (anterior.finalizada()) {
                throw new BusinessException("Uma obra concluida ou cancelada nao recebe novas atualizacoes.");
            }
            registrar(o, dto.getTexto(), null, null, emailAutor);
        }
        return detalhe(o, true);
    }

    // So obras planejadas ou canceladas sao excluidas (as demais ja fazem parte do historico da cidade)
    @Transactional
    public void excluir(Long id) {
        Obra o = obter(id);
        if (o.getStatus() != StatusObra.PLANEJADA && o.getStatus() != StatusObra.CANCELADA) {
            throw new BusinessException("So obras planejadas ou canceladas podem ser excluidas.");
        }
        if (avisoRepository.countByObraId(id) > 0) {
            throw new BusinessException("Esta obra e citada em avisos: exclua ou altere os avisos, ou cancele a obra em vez de exclui-la.");
        }
        if (intervencaoRepository.countByObraId(id) > 0 || usoMaterialRepository.countByObraId(id) > 0) {
            throw new BusinessException("Esta obra tem intervencoes ou materiais registrados: cancele-a em vez de exclui-la.");
        }
        atualizacaoRepository.deleteByObraId(id);
        arquivoService.apagarDaObra(id);
        obraRepository.delete(o);
    }

    Obra obter(Long id) {
        return obraRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Obra nao encontrada com id: " + id));
    }

    private ObraResponseDTO detalhe(Obra o, boolean admin) {
        return new ObraResponseDTO(o,
                atualizacaoRepository.findByObraIdOrderByDataDescIdDesc(o.getId()).stream().map(ObraAtualizacaoResponseDTO::new).toList(),
                arquivoService.listarDaObra(o.getId(), admin));
    }

    private void registrar(Obra o, String texto, StatusObra anterior, StatusObra novo, String emailAutor) {
        ObraAtualizacao a = new ObraAtualizacao();
        a.setObra(o);
        a.setTexto(texto);
        a.setStatusAnterior(anterior);
        a.setStatusNovo(novo);
        a.setAutor(pessoaRepository.findByEmail(emailAutor).map(Pessoa::getNome).orElse(emailAutor));
        atualizacaoRepository.save(a);
    }

    private void aplicar(Obra o, ObraRequestDTO dto) {
        if ((dto.getLatitude() == null) != (dto.getLongitude() == null)) {
            throw new BusinessException("Informe latitude e longitude juntas, ou nenhuma das duas.");
        }
        if (dto.getDataInicio() != null && dto.getPrevisaoConclusao() != null && dto.getPrevisaoConclusao().isBefore(dto.getDataInicio())) {
            throw new BusinessException("A previsao de conclusao nao pode ser anterior a data de inicio.");
        }
        Bairro bairro = null;
        if (dto.getBairroId() != null) {
            bairro = bairroRepository.findById(dto.getBairroId())
                    .orElseThrow(() -> new ResourceNotFoundException("Bairro nao encontrado com id: " + dto.getBairroId()));
            if ((o.getBairro() == null || !o.getBairro().getId().equals(bairro.getId())) && !bairro.isAtivo()) {
                throw new BusinessException("O bairro escolhido esta desativado.");
            }
        }
        Secretaria secretaria = null;
        if (dto.getSecretariaId() != null) {
            secretaria = secretariaRepository.findById(dto.getSecretariaId())
                    .orElseThrow(() -> new ResourceNotFoundException("Secretaria nao encontrada com id: " + dto.getSecretariaId()));
            if ((o.getSecretaria() == null || !o.getSecretaria().getId().equals(secretaria.getId())) && !secretaria.isAtiva()) {
                throw new BusinessException("A secretaria escolhida esta desativada.");
            }
        }
        Equipe equipe = null;
        if (dto.getEquipeId() != null) {
            equipe = equipeRepository.findById(dto.getEquipeId())
                    .orElseThrow(() -> new ResourceNotFoundException("Equipe nao encontrada com id: " + dto.getEquipeId()));
            if ((o.getEquipe() == null || !o.getEquipe().getId().equals(equipe.getId())) && !equipe.isAtiva()) {
                throw new BusinessException("A equipe escolhida esta desativada.");
            }
        }
        o.setTitulo(dto.getTitulo());
        o.setDescricao(dto.getDescricao());
        o.setBairro(bairro);
        o.setEndereco(dto.getEndereco());
        o.setLatitude(dto.getLatitude());
        o.setLongitude(dto.getLongitude());
        o.setSecretaria(secretaria);
        o.setEquipe(equipe);
        o.setDataInicio(dto.getDataInicio());
        o.setPrevisaoConclusao(dto.getPrevisaoConclusao());
        o.setPublica(dto.getPublica() == null || dto.getPublica());
    }
}

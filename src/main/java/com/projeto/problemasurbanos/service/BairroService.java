package com.projeto.problemasurbanos.service;

import com.projeto.problemasurbanos.dto.BairroRequestDTO;
import com.projeto.problemasurbanos.dto.BairroResponseDTO;
import com.projeto.problemasurbanos.entity.Bairro;
import com.projeto.problemasurbanos.exception.BusinessException;
import com.projeto.problemasurbanos.exception.ResourceNotFoundException;
import com.projeto.problemasurbanos.repository.BairroRepository;
import com.projeto.problemasurbanos.repository.PessoaRepository;
import com.projeto.problemasurbanos.repository.ProblemaRepository;
import com.projeto.problemasurbanos.repository.SolicitacaoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.List;
import java.util.Optional;

@Service
public class BairroService {

    private final BairroRepository bairroRepository;
    private final PessoaRepository pessoaRepository;
    private final ProblemaRepository problemaRepository;
    private final SolicitacaoRepository solicitacaoRepository;
    private final com.projeto.problemasurbanos.repository.EquipamentoRepository equipamentoRepository;
    private final com.projeto.problemasurbanos.repository.ObraRepository obraRepository;
    private final com.projeto.problemasurbanos.repository.InfraestruturaRepository infraestruturaRepository;
    private final com.projeto.problemasurbanos.repository.AvisoRepository avisoRepository;
    private final com.projeto.problemasurbanos.repository.AtividadeProgramadaRepository atividadeRepository;
    private final com.projeto.problemasurbanos.repository.FiscalizacaoRepository fiscalizacaoRepository;

    public BairroService(BairroRepository bairroRepository, PessoaRepository pessoaRepository,
                         ProblemaRepository problemaRepository, SolicitacaoRepository solicitacaoRepository,
                         com.projeto.problemasurbanos.repository.EquipamentoRepository equipamentoRepository,
                         com.projeto.problemasurbanos.repository.ObraRepository obraRepository,
                         com.projeto.problemasurbanos.repository.InfraestruturaRepository infraestruturaRepository,
                         com.projeto.problemasurbanos.repository.AvisoRepository avisoRepository,
                         com.projeto.problemasurbanos.repository.AtividadeProgramadaRepository atividadeRepository,
                         com.projeto.problemasurbanos.repository.FiscalizacaoRepository fiscalizacaoRepository) {
        this.fiscalizacaoRepository = fiscalizacaoRepository;
        this.atividadeRepository = atividadeRepository;
        this.avisoRepository = avisoRepository;
        this.infraestruturaRepository = infraestruturaRepository;
        this.equipamentoRepository = equipamentoRepository;
        this.obraRepository = obraRepository;
        this.bairroRepository = bairroRepository;
        this.pessoaRepository = pessoaRepository;
        this.problemaRepository = problemaRepository;
        this.solicitacaoRepository = solicitacaoRepository;
    }

    // Cidadaos veem so os ativos; a administracao pode ver todos
    @Transactional(readOnly = true)
    public List<BairroResponseDTO> listar(boolean incluirInativos) {
        List<Bairro> lista = incluirInativos ? bairroRepository.findAllByOrderByNomeAsc() : bairroRepository.findByAtivoTrueOrderByNomeAsc();
        return lista.stream().map(this::resposta).toList();
    }

    @Transactional(readOnly = true)
    public BairroResponseDTO buscar(Long id, boolean admin) {
        Bairro b = obter(id);
        if (!b.isAtivo() && !admin) {
            throw new ResourceNotFoundException("Bairro nao encontrado com id: " + id);
        }
        return resposta(b);
    }

    @Transactional
    public BairroResponseDTO criar(BairroRequestDTO dto) {
        if (localizar(dto.getNome()).isPresent()) {
            throw new BusinessException("Ja existe um bairro com este nome.");
        }
        Bairro b = new Bairro();
        aplicar(b, dto);
        return resposta(bairroRepository.save(b));
    }

    @Transactional
    public BairroResponseDTO atualizar(Long id, BairroRequestDTO dto) {
        Bairro b = obter(id);
        if (localizar(dto.getNome()).filter(o -> !o.getId().equals(id)).isPresent()) {
            throw new BusinessException("Ja existe outro bairro com este nome.");
        }
        aplicar(b, dto);
        return resposta(bairroRepository.save(b));
    }

    @Transactional
    public BairroResponseDTO alterarSituacao(Long id, boolean ativo) {
        Bairro b = obter(id);
        b.setAtivo(ativo);
        return resposta(bairroRepository.save(b));
    }

    // Bairro usado por cidadaos ou ocorrencias nao e excluido (so desativado): o historico continua valido
    @Transactional
    public void excluir(Long id) {
        Bairro b = obter(id);
        if (pessoaRepository.countByBairroId(id) > 0 || problemaRepository.countByBairroOficialId(id) > 0
                || equipamentoRepository.countByBairroId(id) > 0 || obraRepository.countByBairroId(id) > 0
                || infraestruturaRepository.countByBairroId(id) > 0 || avisoRepository.countByBairrosId(id) > 0
                || atividadeRepository.countByBairroId(id) > 0 || fiscalizacaoRepository.countByBairroId(id) > 0) {
            throw new BusinessException("Este bairro esta em uso por moradores, ocorrencias, equipamentos, obras, infraestruturas, avisos, atividades programadas ou fiscalizacoes: desative em vez de excluir.");
        }
        bairroRepository.delete(b);
    }

    /** Procura pelo nome ignorando maiusculas e acentos ("Móoca" = "mooca"). */
    @Transactional(readOnly = true)
    public Optional<Bairro> localizar(String nome) {
        if (nome == null || nome.isBlank()) {
            return Optional.empty();
        }
        Optional<Bairro> exato = bairroRepository.findByNomeIgnoreCase(nome.trim());
        if (exato.isPresent()) {
            return exato;
        }
        String alvo = normalizar(nome);
        return bairroRepository.findAll().stream().filter(b -> normalizar(b.getNome()).equals(alvo)).findFirst();
    }

    Bairro obter(Long id) {
        return bairroRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Bairro nao encontrado com id: " + id));
    }

    private void aplicar(Bairro b, BairroRequestDTO dto) {
        if ((dto.getLatitude() == null) != (dto.getLongitude() == null)) {
            throw new BusinessException("Informe latitude e longitude juntas, ou nenhuma das duas.");
        }
        b.setNome(dto.getNome());
        b.setRegiao(dto.getRegiao());
        b.setDescricao(dto.getDescricao());
        b.setReferencia(dto.getReferencia());
        b.setInformacoes(dto.getInformacoes());
        b.setLatitude(dto.getLatitude());
        b.setLongitude(dto.getLongitude());
    }

    private BairroResponseDTO resposta(Bairro b) {
        return new BairroResponseDTO(b,
                solicitacaoRepository.countByProblemaBairroOficialIdAndStatusIn(b.getId(), EquipeService.EM_ABERTO),
                solicitacaoRepository.countByProblemaBairroOficialId(b.getId()));
    }

    static String normalizar(String texto) {
        return Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase().trim();
    }
}

package com.projeto.problemasurbanos.service;

import com.projeto.problemasurbanos.dto.PreferenciaNotificacaoDTO;
import com.projeto.problemasurbanos.entity.Pessoa;
import com.projeto.problemasurbanos.entity.PreferenciaNotificacao;
import com.projeto.problemasurbanos.exception.BusinessException;
import com.projeto.problemasurbanos.exception.ResourceNotFoundException;
import com.projeto.problemasurbanos.repository.PessoaRepository;
import com.projeto.problemasurbanos.repository.PreferenciaNotificacaoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PreferenciaNotificacaoService {

    private final PreferenciaNotificacaoRepository preferenciaRepository;
    private final PessoaRepository pessoaRepository;

    public PreferenciaNotificacaoService(PreferenciaNotificacaoRepository preferenciaRepository, PessoaRepository pessoaRepository) {
        this.preferenciaRepository = preferenciaRepository;
        this.pessoaRepository = pessoaRepository;
    }

    // Sem registro salvo, devolve os valores padrao (nada e gravado numa consulta)
    @Transactional(readOnly = true)
    public PreferenciaNotificacaoDTO obter(String email) {
        Pessoa pessoa = pessoa(email);
        return preferenciaRepository.findByPessoaId(pessoa.getId())
                .map(PreferenciaNotificacaoDTO::new)
                .orElseGet(PreferenciaNotificacaoDTO::new);
    }

    @Transactional
    public PreferenciaNotificacaoDTO atualizar(String email, PreferenciaNotificacaoDTO dto) {
        if (dto.isOcorrenciaProxima() && (dto.getLatitudeBase() == null || dto.getLongitudeBase() == null)) {
            throw new BusinessException("Para receber avisos de ocorrencias proximas, informe o ponto de referencia (latitude e longitude).");
        }
        Pessoa pessoa = pessoa(email);
        PreferenciaNotificacao p = preferenciaRepository.findByPessoaId(pessoa.getId()).orElseGet(() -> {
            PreferenciaNotificacao nova = new PreferenciaNotificacao();
            nova.setPessoa(pessoa);
            return nova;
        });
        p.setStatusAtualizado(dto.isStatusAtualizado());
        p.setEquipeAtribuida(dto.isEquipeAtribuida());
        p.setObservacaoPublica(dto.isObservacaoPublica());
        p.setConcluida(dto.isConcluida());
        p.setOcorrenciaProxima(dto.isOcorrenciaProxima());
        p.setRaioKm(dto.getRaioKm());
        p.setLatitudeBase(dto.getLatitudeBase());
        p.setLongitudeBase(dto.getLongitudeBase());
        p.setPorEmail(dto.isPorEmail());
        return new PreferenciaNotificacaoDTO(preferenciaRepository.save(p));
    }

    private Pessoa pessoa(String email) {
        return pessoaRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Conta nao encontrada."));
    }
}

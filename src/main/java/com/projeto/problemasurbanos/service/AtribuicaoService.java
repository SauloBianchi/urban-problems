package com.projeto.problemasurbanos.service;

import com.projeto.problemasurbanos.dto.AtribuicaoRequestDTO;
import com.projeto.problemasurbanos.entity.Atualizacao;
import com.projeto.problemasurbanos.entity.Equipe;
import com.projeto.problemasurbanos.entity.Funcionario;
import com.projeto.problemasurbanos.entity.Pessoa;
import com.projeto.problemasurbanos.entity.Solicitacao;
import com.projeto.problemasurbanos.entity.StatusSolicitacao;
import com.projeto.problemasurbanos.entity.TipoAtualizacao;
import com.projeto.problemasurbanos.exception.BusinessException;
import com.projeto.problemasurbanos.exception.ResourceNotFoundException;
import com.projeto.problemasurbanos.repository.AtualizacaoRepository;
import com.projeto.problemasurbanos.repository.EquipeRepository;
import com.projeto.problemasurbanos.repository.FuncionarioRepository;
import com.projeto.problemasurbanos.repository.PessoaRepository;
import com.projeto.problemasurbanos.repository.SolicitacaoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/** Encaminha uma solicitacao para uma equipe (e, se quiser, para um funcionario dela). Nao muda o status. */
@Service
public class AtribuicaoService {

    private static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final SolicitacaoRepository solicitacaoRepository;
    private final EquipeRepository equipeRepository;
    private final FuncionarioRepository funcionarioRepository;
    private final AtualizacaoRepository atualizacaoRepository;
    private final PessoaRepository pessoaRepository;
    private final NotificacaoService notificacoes;

    public AtribuicaoService(SolicitacaoRepository solicitacaoRepository, EquipeRepository equipeRepository,
                             FuncionarioRepository funcionarioRepository, AtualizacaoRepository atualizacaoRepository,
                             PessoaRepository pessoaRepository, NotificacaoService notificacoes) {
        this.solicitacaoRepository = solicitacaoRepository;
        this.equipeRepository = equipeRepository;
        this.funcionarioRepository = funcionarioRepository;
        this.atualizacaoRepository = atualizacaoRepository;
        this.pessoaRepository = pessoaRepository;
        this.notificacoes = notificacoes;
    }

    @Transactional
    public Solicitacao atribuir(Long solicitacaoId, AtribuicaoRequestDTO dto, String emailAutor) {
        Solicitacao solicitacao = solicitacaoRepository.findById(solicitacaoId)
                .orElseThrow(() -> new ResourceNotFoundException("Solicitacao nao encontrada com id: " + solicitacaoId));
        if (solicitacao.getStatus() == StatusSolicitacao.ENCERRADA) {
            throw new BusinessException("Uma solicitacao encerrada nao pode ser encaminhada. Reabra-a antes.");
        }
        Equipe equipe = equipeRepository.findById(dto.getEquipeId())
                .orElseThrow(() -> new ResourceNotFoundException("Equipe nao encontrada com id: " + dto.getEquipeId()));
        if (!equipe.isAtiva()) {
            throw new BusinessException("A equipe esta desativada.");
        }
        if (dto.getPrevisaoAtendimento() != null && dto.getPrevisaoAtendimento().isBefore(LocalDate.now())) {
            throw new BusinessException("A previsao de atendimento nao pode estar no passado.");
        }

        String responsavel = equipe.getNome();
        if (dto.getFuncionarioId() != null) {
            Funcionario f = funcionarioRepository.findById(dto.getFuncionarioId())
                    .orElseThrow(() -> new ResourceNotFoundException("Funcionario nao encontrado com id: " + dto.getFuncionarioId()));
            if (!f.isAtivo() || !f.getEquipe().getId().equals(equipe.getId())) {
                throw new BusinessException("O funcionario precisa estar ativo e pertencer a equipe escolhida.");
            }
            responsavel = f.getPessoa().getNome() + " (" + equipe.getNome() + ")";
        }

        solicitacao.setEquipe(equipe);
        solicitacao.setResponsavel(responsavel);
        solicitacao.setPrevisaoAtendimento(dto.getPrevisaoAtendimento());
        Solicitacao salva = solicitacaoRepository.save(solicitacao);

        StringBuilder texto = new StringBuilder("Encaminhada para " + responsavel);
        if (dto.getPrevisaoAtendimento() != null) {
            texto.append(" · Previsão de atendimento: ").append(dto.getPrevisaoAtendimento().format(DIA));
        }
        if (dto.getObservacao() != null) {
            texto.append(" · ").append(dto.getObservacao());
        }
        Atualizacao linha = new Atualizacao();
        linha.setSolicitacao(salva);
        linha.setTipo(TipoAtualizacao.STATUS);
        linha.setTexto(texto.toString());
        linha.setAutor(pessoaRepository.findByEmail(emailAutor).map(Pessoa::getNome).orElse(emailAutor));
        atualizacaoRepository.save(linha);

        if (!salva.getPessoa().getEmail().equalsIgnoreCase(emailAutor)) {
            notificacoes.notificar(salva.getPessoa(), com.projeto.problemasurbanos.entity.TipoNotificacao.EQUIPE_ATRIBUIDA, "Sua solicitação " + String.format("#URB-%04d", salva.getId())
                    + " foi encaminhada para " + responsavel + ".", salva.getId());
        }
        return salva;
    }
}

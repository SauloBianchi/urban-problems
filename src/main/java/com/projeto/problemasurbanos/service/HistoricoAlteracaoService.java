package com.projeto.problemasurbanos.service;

import com.projeto.problemasurbanos.dto.HistoricoAlteracaoDTO;
import com.projeto.problemasurbanos.entity.HistoricoAlteracao;
import com.projeto.problemasurbanos.entity.Pessoa;
import com.projeto.problemasurbanos.repository.HistoricoAlteracaoRepository;
import com.projeto.problemasurbanos.repository.PessoaRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Historico generico de alteracoes de informacoes importantes (quem, o que, de qual valor para qual). Hoje registra as
 * informacoes complementares da ocorrencia e a ligacao dela com uma infraestrutura; as mudancas de status e os comentarios
 * continuam na linha do tempo da propria ocorrencia, e obras e fiscalizacoes tem o historico delas.
 */
@Service
public class HistoricoAlteracaoService {

    public static final String SOLICITACAO = "SOLICITACAO";
    private static final int LIMITE = 200;

    private final HistoricoAlteracaoRepository repository;
    private final PessoaRepository pessoaRepository;

    public HistoricoAlteracaoService(HistoricoAlteracaoRepository repository, PessoaRepository pessoaRepository) {
        this.repository = repository;
        this.pessoaRepository = pessoaRepository;
    }

    /** Nome de quem fez a mudanca (o e-mail, se a conta nao tiver cadastro de pessoa). */
    public String autorDe(String email) {
        return pessoaRepository.findByEmail(email).map(Pessoa::getNome).orElse(email);
    }

    @Transactional
    public void registrar(String entidade, Long entidadeId, String campo, String anterior, String novo, String autor) {
        repository.save(new HistoricoAlteracao(entidade, entidadeId, campo, corta(anterior), corta(novo), autor));
    }

    @Transactional(readOnly = true)
    public List<HistoricoAlteracaoDTO> listar(String entidade, Long entidadeId) {
        return repository.findByEntidadeAndEntidadeIdOrderByDataDescIdDesc(entidade, entidadeId, PageRequest.of(0, LIMITE)).stream()
                .map(HistoricoAlteracaoDTO::new).toList();
    }

    private static String corta(String s) {
        return s != null && s.length() > 500 ? s.substring(0, 497) + "..." : s;
    }
}

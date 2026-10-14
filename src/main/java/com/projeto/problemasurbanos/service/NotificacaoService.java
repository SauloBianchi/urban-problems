package com.projeto.problemasurbanos.service;

import com.projeto.problemasurbanos.entity.Notificacao;
import com.projeto.problemasurbanos.entity.Pessoa;
import com.projeto.problemasurbanos.repository.NotificacaoRepository;
import com.projeto.problemasurbanos.security.Papeis;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class NotificacaoService {

    private final NotificacaoRepository notificacaoRepository;
    private final Papeis papeis;

    public NotificacaoService(NotificacaoRepository notificacaoRepository, Papeis papeis) {
        this.notificacaoRepository = notificacaoRepository;
        this.papeis = papeis;
    }

    @Transactional
    public void notificar(Pessoa destino, String texto, Long solicitacaoId) {
        Notificacao n = new Notificacao();
        n.setPessoa(destino);
        n.setTexto(texto.length() > 500 ? texto.substring(0, 500) : texto);
        n.setSolicitacaoId(solicitacaoId);
        notificacaoRepository.save(n);
    }

    // Avisa a equipe da prefeitura (menos quem causou o evento)
    @Transactional
    public void notificarAdmins(String texto, Long solicitacaoId, Long ignorarPessoaId) {
        for (Pessoa admin : papeis.administradores()) {
            if (!admin.getId().equals(ignorarPessoaId)) {
                notificar(admin, texto, solicitacaoId);
            }
        }
    }

    @Transactional(readOnly = true)
    public List<Notificacao> recentes(Long pessoaId) {
        return notificacaoRepository.findTop30ByPessoaIdOrderByDataDescIdDesc(pessoaId);
    }

    @Transactional(readOnly = true)
    public long naoLidas(Long pessoaId) {
        return notificacaoRepository.countByPessoaIdAndLidaFalse(pessoaId);
    }

    @Transactional
    public void marcarLida(Long id, Long pessoaId) {
        notificacaoRepository.findById(id).ifPresent(n -> {
            if (n.getPessoa().getId().equals(pessoaId)) {
                n.setLida(true);
                notificacaoRepository.save(n);
            }
        });
    }

    @Transactional
    public void marcarTodasLidas(Long pessoaId) {
        List<Notificacao> pendentes = notificacaoRepository.findByPessoaIdAndLidaFalse(pessoaId);
        pendentes.forEach(n -> n.setLida(true));
        notificacaoRepository.saveAll(pendentes);
    }
}

package com.projeto.problemasurbanos.entity;

public enum TipoAtualizacao {
    ABERTURA,    // solicitacao criada
    STATUS,      // mudanca de status/responsavel/resolucao (inclui o atraso automatico da RN4)
    COMENTARIO,  // mensagem escrita por uma pessoa
    ANEXO        // foto adicionada
}

package com.projeto.problemasurbanos.entity;

// Motivo de uma notificacao. Cada motivo do morador corresponde a uma opcao das preferencias de notificacao;
// GERAL (avisos de servico para a equipe) nao depende de preferencia.
public enum TipoNotificacao {
    STATUS_ATUALIZADO, EQUIPE_ATRIBUIDA, OBSERVACAO_PUBLICA, CONCLUIDA, ATRASO, OCORRENCIA_PROXIMA, GERAL
}

package com.projeto.problemasurbanos.entity;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public enum StatusSolicitacao {
    ABERTA,
    EM_ANDAMENTO,
    ENCERRADA,
    ATRASADA;

    private static final Map<StatusSolicitacao, List<StatusSolicitacao>> TRANSICOES = new EnumMap<>(StatusSolicitacao.class);

    static {
        TRANSICOES.put(ABERTA, List.of(EM_ANDAMENTO, ENCERRADA));
        TRANSICOES.put(EM_ANDAMENTO, List.of(ENCERRADA, ABERTA));
        TRANSICOES.put(ATRASADA, List.of(EM_ANDAMENTO, ENCERRADA));
        TRANSICOES.put(ENCERRADA, List.of(ABERTA));
    }

    public boolean podeIrPara(StatusSolicitacao destino) {
        if (destino == this) {
            return false;
        }
        if (destino == ATRASADA) {
            return false; // ATRASADA só é definida pela RN4 automática
        }
        return TRANSICOES.getOrDefault(this, List.of()).contains(destino);
    }

    public List<StatusSolicitacao> getDestinosPermitidos() {
        return TRANSICOES.getOrDefault(this, List.of());
    }
}

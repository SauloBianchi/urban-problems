package com.projeto.problemasurbanos;

import com.projeto.problemasurbanos.security.CodigoEmailService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CodigoEmailServiceTest {

    private final CodigoEmailService servico = new CodigoEmailService(null, "");

    @Test
    void geraCodigosDeSeisDigitos() {
        for (int i = 0; i < 300; i++) {
            assertTrue(servico.gerarCodigo().matches("\\d{6}"));
        }
    }

    @Test
    void confereSoOCodigoCertoEGuardaApenasOHash() {
        String hash = servico.hash("123456");
        assertNotEquals("123456", hash);
        assertTrue(servico.confere("123456", hash));
        assertFalse(servico.confere("654321", hash));
        assertFalse(servico.confere(null, hash));
        assertFalse(servico.confere("123456", null));
    }
}

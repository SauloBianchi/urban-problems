package com.projeto.problemasurbanos;

import com.projeto.problemasurbanos.dto.ProblemaRequestDTO;
import com.projeto.problemasurbanos.entity.Pessoa;
import com.projeto.problemasurbanos.entity.Prioridade;
import com.projeto.problemasurbanos.entity.Problema;
import com.projeto.problemasurbanos.entity.Solicitacao;
import com.projeto.problemasurbanos.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Campo unico da Entidade Base 1 (Problema): codigo gerado ou informado, sem repeticao. */
class ProblemaCodigoUnicoTest extends TesteBase {

    private ProblemaRequestDTO comCodigo(String local, String codigo) {
        ProblemaRequestDTO d = problema(local, Prioridade.MEDIA);
        d.setCodigo(codigo);
        return d;
    }

    @Test
    void geraCodigoQuandoNaoInformado() {
        Problema a = problemaService.cadastrar(problema("Rua A, 1", Prioridade.ALTA));
        Problema b = problemaService.cadastrar(problema("Rua B, 2", Prioridade.ALTA));
        assertNotNull(a.getCodigo());
        assertTrue(a.getCodigo().startsWith("PRB-"));
        assertNotEquals(a.getCodigo(), b.getCodigo());
    }

    @Test
    void guardaOCodigoInformadoEmMaiusculas() {
        Problema p = problemaService.cadastrar(comCodigo("Rua C, 3", "rua-0001"));
        assertEquals("RUA-0001", p.getCodigo());
    }

    @Test
    void recusaCodigoRepetido() {
        problemaService.cadastrar(comCodigo("Rua D, 4", "DUP-1"));
        assertThrows(BusinessException.class, () -> problemaService.cadastrar(comCodigo("Rua E, 5", "dup-1")));
    }

    @Test
    void apiResponde400ParaCodigoRepetidoE201ParaNovo() throws Exception {
        String corpo = "{\"codigo\":\"API-1\",\"categoria\":\"BURACO\",\"localizacao\":\"Rua F, 6\","
                + "\"descricao\":\"Descricao com mais de dez caracteres\",\"prioridade\":\"MEDIA\"}";
        mvc.perform(post("/problemas").with(admin()).contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigo").value("API-1"));
        mvc.perform(post("/problemas").with(admin()).contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isBadRequest());
    }

    @Test
    void apiRecusaCodigoComCaracteresInvalidos() throws Exception {
        String corpo = "{\"codigo\":\"a b!\",\"categoria\":\"BURACO\",\"localizacao\":\"Rua G, 7\","
                + "\"descricao\":\"Descricao com mais de dez caracteres\",\"prioridade\":\"MEDIA\"}";
        mvc.perform(post("/problemas").with(admin()).contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isBadRequest());
    }

    @Test
    void atualizarNaoPodeTomarOCodigoDeOutroProblema() throws Exception {
        Problema a = problemaService.cadastrar(comCodigo("Rua H, 8", "UM-1"));
        Problema b = problemaService.cadastrar(comCodigo("Rua I, 9", "DOIS-2"));
        String corpo = "{\"codigo\":\"UM-1\",\"categoria\":\"BURACO\",\"localizacao\":\"Rua I, 9\","
                + "\"descricao\":\"Descricao com mais de dez caracteres\",\"prioridade\":\"MEDIA\"}";
        mvc.perform(put("/problemas/{id}", b.getId()).with(admin()).contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isBadRequest());
        // manter o proprio codigo e permitido
        String proprio = corpo.replace("UM-1", "DOIS-2");
        mvc.perform(put("/problemas/{id}", b.getId()).with(admin()).contentType(MediaType.APPLICATION_JSON).content(proprio))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigo").value("DOIS-2"));
        assertEquals("UM-1", problemaRepository.findById(a.getId()).orElseThrow().getCodigo());
    }

    @Test
    void solicitacaoAbertaPelaTelaTambemGanhaCodigo() {
        Pessoa p = novaPessoa("cod");
        Solicitacao s = abrir(p, "Rua J, 10", Prioridade.BAIXA);
        assertNotNull(s.getProblema().getCodigo());
    }
}

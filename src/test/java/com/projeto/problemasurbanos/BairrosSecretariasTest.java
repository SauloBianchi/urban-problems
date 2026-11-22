package com.projeto.problemasurbanos;

import com.projeto.problemasurbanos.entity.Pessoa;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Parte 1 da expansao: bairros e secretarias (cadastro, permissoes, regras e ligacao com moradores e ocorrencias). */
class BairrosSecretariasTest extends TesteBase {

    private static final MediaType JSON = MediaType.APPLICATION_JSON;
    private static final String REGISTRO =
            "{\"categoria\":\"BURACO\",\"localizacao\":\"Rua das Flores, 100\",\"descricao\":\"Buraco grande na calcada\",\"prioridade\":\"ALTA\"%s}";

    private Long criarBairro(String nome) throws Exception {
        String corpo = "{\"nome\":\"" + nome + "\",\"regiao\":\"Regiao Leste\"}";
        mvc.perform(post("/bairros").with(admin()).contentType(JSON).content(corpo)).andExpect(status().isCreated());
        return bairroRepository.findByNomeIgnoreCase(nome).orElseThrow().getId();
    }

    // ---------- bairros ----------

    @Test
    void bairrosSaoCadastradosSoPelaAdministracao() throws Exception {
        Pessoa morador = novaPessoa("mor");
        String corpo = "{\"nome\":\"Centro\",\"regiao\":\"Regiao Central\",\"referencia\":\"Entre a Av. X e o Rio Y\",\"latitude\":-23.55,\"longitude\":-46.63}";
        mvc.perform(post("/bairros").with(como(morador)).contentType(JSON).content(corpo)).andExpect(status().isForbidden());
        mvc.perform(post("/bairros").with(admin()).contentType(JSON).content(corpo))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nome").value("Centro"))
                .andExpect(jsonPath("$.ativo").value(true))
                .andExpect(jsonPath("$.ocorrenciasTotal").value(0));
    }

    @Test
    void nomeRepetidoIgnoraCaixaEAcentos() throws Exception {
        criarBairro("Mooca");
        for (String repetido : new String[]{"mooca", "MOOCA", "Móoca"}) {
            mvc.perform(post("/bairros").with(admin()).contentType(JSON).content("{\"nome\":\"" + repetido + "\"}"))
                    .andExpect(status().isBadRequest());
        }
    }

    @Test
    void coordenadasPrecisamVirJuntas() throws Exception {
        mvc.perform(post("/bairros").with(admin()).contentType(JSON).content("{\"nome\":\"Sem Par\",\"latitude\":-23.5}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/bairros").with(admin()).contentType(JSON).content("{\"nome\":\"Fora\",\"latitude\":120.0,\"longitude\":-46.6}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void moradorVeSoOsBairrosAtivos() throws Exception {
        Pessoa morador = novaPessoa("mor");
        Long ativo = criarBairro("Centro");
        Long inativo = criarBairro("Vila Nova");
        mvc.perform(patch("/bairros/" + inativo + "/situacao").with(admin()).contentType(JSON).content("{\"ativo\":false}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.ativo").value(false));

        mvc.perform(get("/bairros").with(como(morador))).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        // o parametro "todos" so vale para a administracao
        mvc.perform(get("/bairros?todos=true").with(como(morador))).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/bairros?todos=true").with(admin())).andExpect(jsonPath("$.length()").value(2));
        mvc.perform(get("/bairros/" + inativo).with(como(morador))).andExpect(status().isNotFound());
        mvc.perform(get("/bairros/" + ativo).with(como(morador))).andExpect(status().isOk());
    }

    @Test
    void moradorEscolheOProprioBairroSoEntreOsAtivos() throws Exception {
        Pessoa morador = novaPessoa("mor");
        Long centro = criarBairro("Centro");
        Long inativo = criarBairro("Vila Nova");
        mvc.perform(patch("/bairros/" + inativo + "/situacao").with(admin()).contentType(JSON).content("{\"ativo\":false}"));

        mvc.perform(put("/pessoas/me/bairro").with(como(morador)).contentType(JSON).content("{\"bairroId\":" + centro + "}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.bairroNome").value("Centro"));
        mvc.perform(put("/pessoas/me/bairro").with(como(morador)).contentType(JSON).content("{\"bairroId\":" + inativo + "}"))
                .andExpect(status().isBadRequest());
        mvc.perform(put("/pessoas/me/bairro").with(como(morador)).contentType(JSON).content("{\"bairroId\":999999}"))
                .andExpect(status().isNotFound());
        mvc.perform(put("/pessoas/me/bairro").with(como(morador)).contentType(JSON).content("{}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.bairroId").doesNotExist());
    }

    @Test
    void bairroEmUsoNaoEExcluidoMasPodeSerDesativado() throws Exception {
        Pessoa morador = novaPessoa("mor");
        Long emUso = criarBairro("Centro");
        Long livre = criarBairro("Vila Nova");
        mvc.perform(put("/pessoas/me/bairro").with(como(morador)).contentType(JSON).content("{\"bairroId\":" + emUso + "}"));

        mvc.perform(delete("/bairros/" + emUso).with(admin())).andExpect(status().isBadRequest());
        mvc.perform(patch("/bairros/" + emUso + "/situacao").with(admin()).contentType(JSON).content("{\"ativo\":false}"))
                .andExpect(status().isOk());
        mvc.perform(delete("/bairros/" + livre).with(admin())).andExpect(status().isNoContent());
        assertTrue(bairroRepository.findById(livre).isEmpty());
    }

    // ---------- ligacao com as ocorrencias ----------

    @Test
    void bairroInformadoNaOcorrenciaLigaAoCadastroOuFicaComoTexto() throws Exception {
        Pessoa morador = novaPessoa("mor");
        Long mooca = criarBairro("Mooca");

        // "mooca" (minusculo) corresponde ao bairro cadastrado: liga e passa a usar o nome oficial
        mvc.perform(post("/solicitacoes/completo").with(como(morador)).contentType(JSON)
                        .content(REGISTRO.formatted(",\"bairro\":\"mooca\"")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.bairro").value("Mooca"))
                .andExpect(jsonPath("$.bairroId").value(mooca.intValue()));
        assertEquals(1, problemaRepository.countByBairroOficialId(mooca));

        // bairro que nao esta cadastrado: guarda so o texto informado, sem ligar
        Pessoa outro = novaPessoa("out");
        mvc.perform(post("/solicitacoes/completo").with(como(outro)).contentType(JSON)
                        .content(REGISTRO.formatted(",\"bairro\":\"Lugar Nenhum\"")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.bairro").value("Lugar Nenhum"))
                .andExpect(jsonPath("$.bairroId").doesNotExist());
    }

    @Test
    void contagemDeOcorrenciasDoBairroAparecePraAdministracao() throws Exception {
        Pessoa morador = novaPessoa("mor");
        Long mooca = criarBairro("Mooca");
        mvc.perform(post("/solicitacoes/completo").with(como(morador)).contentType(JSON).content(REGISTRO.formatted(",\"bairro\":\"Mooca\"")));
        mvc.perform(get("/bairros/" + mooca).with(admin()))
                .andExpect(jsonPath("$.ocorrenciasAbertas").value(1))
                .andExpect(jsonPath("$.ocorrenciasTotal").value(1));
    }

    // ---------- secretarias ----------

    @Test
    void secretariasSaoCadastradasSoPelaAdministracao() throws Exception {
        Pessoa morador = novaPessoa("mor");
        String corpo = "{\"nome\":\"Secretaria de Obras\",\"sigla\":\"SMO\",\"responsavel\":\"Fulano\",\"email\":\"OBRAS@Exemplo.gov.br\","
                + "\"telefone\":\"(11) 3000-1000\",\"categorias\":[\"BURACO\"]}";
        mvc.perform(post("/secretarias").with(como(morador)).contentType(JSON).content(corpo)).andExpect(status().isForbidden());
        mvc.perform(post("/secretarias").with(admin()).contentType(JSON).content(corpo))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("obras@exemplo.gov.br"))
                .andExpect(jsonPath("$.categorias[0]").value("BURACO"));
        mvc.perform(post("/secretarias").with(admin()).contentType(JSON).content(corpo)).andExpect(status().isBadRequest()); // nome repetido
    }

    @Test
    void secretariaValidaCategoriaEContatos() throws Exception {
        mvc.perform(post("/secretarias").with(admin()).contentType(JSON)
                        .content("{\"nome\":\"Secretaria X\",\"categorias\":[\"NAO_EXISTE\"]}")).andExpect(status().isBadRequest());
        mvc.perform(post("/secretarias").with(admin()).contentType(JSON)
                        .content("{\"nome\":\"Secretaria X\",\"email\":\"isto-nao-e-email\"}")).andExpect(status().isBadRequest());
        mvc.perform(post("/secretarias").with(admin()).contentType(JSON)
                        .content("{\"nome\":\"Secretaria X\",\"telefone\":\"abc\"}")).andExpect(status().isBadRequest());
    }

    @Test
    void moradorVeSoSecretariasAtivasEAdministracaoGerenciaASituacao() throws Exception {
        Pessoa morador = novaPessoa("mor");
        mvc.perform(post("/secretarias").with(admin()).contentType(JSON).content("{\"nome\":\"Secretaria A\"}")).andExpect(status().isCreated());
        mvc.perform(post("/secretarias").with(admin()).contentType(JSON).content("{\"nome\":\"Secretaria B\"}")).andExpect(status().isCreated());
        Long b = secretariaRepository.findAllByOrderByNomeAsc().get(1).getId();

        mvc.perform(patch("/secretarias/" + b + "/situacao").with(admin()).contentType(JSON).content("{\"ativa\":false}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.ativa").value(false));
        mvc.perform(get("/secretarias").with(como(morador))).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/secretarias?todas=true").with(como(morador))).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/secretarias?todas=true").with(admin())).andExpect(jsonPath("$.length()").value(2));
        mvc.perform(get("/secretarias/" + b).with(como(morador))).andExpect(status().isNotFound());

        mvc.perform(delete("/secretarias/" + b).with(como(morador))).andExpect(status().isForbidden());
        mvc.perform(delete("/secretarias/" + b).with(admin())).andExpect(status().isNoContent());
    }
}

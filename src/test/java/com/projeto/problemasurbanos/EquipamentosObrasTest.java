package com.projeto.problemasurbanos;

import com.projeto.problemasurbanos.entity.Arquivo;
import com.projeto.problemasurbanos.entity.Bairro;
import com.projeto.problemasurbanos.entity.Equipe;
import com.projeto.problemasurbanos.entity.Pessoa;
import com.projeto.problemasurbanos.entity.Secretaria;
import com.projeto.problemasurbanos.service.AnexoService;
import com.projeto.problemasurbanos.service.ArquivoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Parte 2a da expansao: arquivos (fotos e documentos), equipamentos publicos e obras. */
class EquipamentosObrasTest extends TesteBase {

    private static final MediaType JSON = MediaType.APPLICATION_JSON;
    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0x10, 'J', 'F', 'I', 'F', 0};
    private static final byte[] PDF = "%PDF-1.4\n1 0 obj\n<<>>\nendobj\n".getBytes(StandardCharsets.US_ASCII);

    @Autowired private ArquivoService arquivoService;
    @Autowired private AnexoService anexoService;
    @Value("${app.uploads}") private String pastaUploads;

    // ---------- fabricas ----------

    private Bairro bairro(String nome, boolean ativo) {
        Bairro b = new Bairro();
        b.setNome(nome);
        b.setAtivo(ativo);
        return bairroRepository.save(b);
    }

    private Secretaria secretaria(String nome) {
        Secretaria s = new Secretaria();
        s.setNome(nome);
        return secretariaRepository.save(s);
    }

    private String equipamentoJson(String nome, String categoria, String extra) {
        return "{\"nome\":\"" + nome + "\",\"categoria\":\"" + categoria + "\"" + extra + "}";
    }

    private Long criarEquipamento(String nome, String categoria, String extra) throws Exception {
        MvcResult r = mvc.perform(post("/equipamentos").with(admin()).contentType(JSON).content(equipamentoJson(nome, categoria, extra)))
                .andExpect(status().isCreated()).andReturn();
        return Long.valueOf(com.jayway.jsonpath.JsonPath.read(r.getResponse().getContentAsString(), "$.id").toString());
    }

    private Long criarObra(String corpo) throws Exception {
        MvcResult r = mvc.perform(post("/obras").with(admin()).contentType(JSON).content(corpo)).andExpect(status().isCreated()).andReturn();
        return Long.valueOf(com.jayway.jsonpath.JsonPath.read(r.getResponse().getContentAsString(), "$.id").toString());
    }

    private void atualizarObra(Long id, String corpo, int esperado) throws Exception {
        mvc.perform(post("/obras/" + id + "/atualizacoes").with(admin()).contentType(JSON).content(corpo))
                .andExpect(status().is(esperado));
    }

    private Long enviar(String url, byte[] bytes, String nome, String tipo, String categoria, String publico, int esperado) throws Exception {
        MvcResult r = mvc.perform(multipart(url).file(new MockMultipartFile("arquivo", nome, tipo, bytes))
                        .param("categoria", categoria).param("publico", publico).with(admin()))
                .andExpect(status().is(esperado)).andReturn();
        return esperado == 201 ? Long.valueOf(com.jayway.jsonpath.JsonPath.read(r.getResponse().getContentAsString(), "$.id").toString()) : null;
    }

    private Path pastaArquivos() {
        return Path.of(pastaUploads).toAbsolutePath().normalize().resolve("arquivos");
    }

    // ---------- equipamentos ----------

    @Test
    void equipamentosSaoCadastradosSoPelaAdministracaoComValidacao() throws Exception {
        Pessoa morador = novaPessoa("mor");
        mvc.perform(post("/equipamentos").with(como(morador)).contentType(JSON).content(equipamentoJson("Praca Central", "PRACA", "")))
                .andExpect(status().isForbidden());
        mvc.perform(post("/equipamentos").with(admin()).contentType(JSON).content(equipamentoJson("Praca Central", "PRACA",
                        ",\"conservacao\":\"BOM\",\"horarioFuncionamento\":\"Todos os dias, 6h as 22h\"")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.categoriaRotulo").value("Praça"))
                .andExpect(jsonPath("$.conservacaoRotulo").value("Bom"))
                .andExpect(jsonPath("$.ativo").value(true));
        mvc.perform(post("/equipamentos").with(admin()).contentType(JSON).content("{\"nome\":\"Sem categoria\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/equipamentos").with(admin()).contentType(JSON).content(equipamentoJson("Coordenada solta", "PARQUE", ",\"latitude\":-23.5")))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/equipamentos").with(admin()).contentType(JSON).content(equipamentoJson("Categoria errada", "NAVE_ESPACIAL", "")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void equipamentoLigaABairroESecretariaAtivos() throws Exception {
        Bairro ativo = bairro("Centro", true);
        Bairro inativo = bairro("Vila Velha", false);
        Secretaria sec = secretaria("Secretaria de Educacao");
        mvc.perform(post("/equipamentos").with(admin()).contentType(JSON)
                        .content(equipamentoJson("Escola A", "ESCOLA", ",\"bairroId\":" + inativo.getId())))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/equipamentos").with(admin()).contentType(JSON)
                        .content(equipamentoJson("Escola A", "ESCOLA", ",\"bairroId\":" + ativo.getId() + ",\"secretariaId\":" + sec.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.bairroNome").value("Centro"))
                .andExpect(jsonPath("$.secretariaNome").value("Secretaria de Educacao"));
    }

    @Test
    void filtrosEPaginacaoDoCatalogo() throws Exception {
        Pessoa morador = novaPessoa("mor");
        Bairro centro = bairro("Centro", true);
        Bairro mooca = bairro("Mooca", true);
        criarEquipamento("Escola Alfa", "ESCOLA", ",\"bairroId\":" + centro.getId() + ",\"conservacao\":\"RUIM\"");
        criarEquipamento("Escola Beta", "ESCOLA", ",\"bairroId\":" + mooca.getId() + ",\"conservacao\":\"BOM\"");
        criarEquipamento("Praca Gama", "PRACA", ",\"bairroId\":" + mooca.getId() + ",\"endereco\":\"Rua das Palmeiras, 10\"");

        mvc.perform(get("/equipamentos").with(como(morador))).andExpect(jsonPath("$.total").value(3));
        mvc.perform(get("/equipamentos?categoria=ESCOLA").with(como(morador))).andExpect(jsonPath("$.total").value(2));
        mvc.perform(get("/equipamentos?bairroId=" + mooca.getId()).with(como(morador))).andExpect(jsonPath("$.total").value(2));
        mvc.perform(get("/equipamentos?conservacao=RUIM").with(como(morador)))
                .andExpect(jsonPath("$.total").value(1)).andExpect(jsonPath("$.itens[0].nome").value("Escola Alfa"));
        mvc.perform(get("/equipamentos?busca=palmeiras").with(como(morador))).andExpect(jsonPath("$.itens[0].nome").value("Praca Gama"));
        mvc.perform(get("/equipamentos?categoria=ESCOLA&bairroId=" + mooca.getId()).with(como(morador)))
                .andExpect(jsonPath("$.total").value(1)).andExpect(jsonPath("$.itens[0].nome").value("Escola Beta"));
        // paginacao: 3 itens, 1 por pagina
        mvc.perform(get("/equipamentos?size=1&page=1").with(como(morador)))
                .andExpect(jsonPath("$.itens.length()").value(1)).andExpect(jsonPath("$.totalPaginas").value(3))
                .andExpect(jsonPath("$.pagina").value(1)).andExpect(jsonPath("$.total").value(3));
    }

    @Test
    void equipamentoDesativadoSoAparecePraAdministracao() throws Exception {
        Pessoa morador = novaPessoa("mor");
        Long id = criarEquipamento("Quadra Velha", "QUADRA_ESPORTIVA", "");
        mvc.perform(patch("/equipamentos/" + id + "/situacao").with(admin()).contentType(JSON).content("{\"ativo\":false}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.ativo").value(false));

        mvc.perform(get("/equipamentos").with(como(morador))).andExpect(jsonPath("$.total").value(0));
        mvc.perform(get("/equipamentos?todos=true").with(como(morador))).andExpect(jsonPath("$.total").value(0)); // "todos" so vale para a equipe
        mvc.perform(get("/equipamentos?todos=true").with(admin())).andExpect(jsonPath("$.total").value(1));
        mvc.perform(get("/equipamentos/" + id).with(como(morador))).andExpect(status().isNotFound());
        mvc.perform(get("/equipamentos/" + id).with(admin())).andExpect(status().isOk());
    }

    // ---------- obras: fluxo de status ----------

    @Test
    void obraSegueSoAsTransicoesPermitidasEGuardaOHistorico() throws Exception {
        Long id = criarObra("{\"titulo\":\"Recapeamento da Av. Central\",\"descricao\":\"Troca do asfalto\"}");
        mvc.perform(get("/obras/" + id).with(admin()))
                .andExpect(jsonPath("$.status").value("PLANEJADA"))
                .andExpect(jsonPath("$.atualizacoes.length()").value(1));

        atualizarObra(id, "{\"texto\":\"Tentando pular etapa\",\"novoStatus\":\"CONCLUIDA\"}", 400); // PLANEJADA nao vai direto a CONCLUIDA
        atualizarObra(id, "{\"texto\":\"Equipe mobilizada, obra iniciada\",\"novoStatus\":\"EM_ANDAMENTO\"}", 201);
        mvc.perform(get("/obras/" + id).with(admin()))
                .andExpect(jsonPath("$.status").value("EM_ANDAMENTO"))
                .andExpect(jsonPath("$.dataInicio").value(LocalDate.now().toString()));
        atualizarObra(id, "{\"texto\":\"Parada por causa da chuva\",\"novoStatus\":\"SUSPENSA\"}", 201);
        atualizarObra(id, "{\"texto\":\"Retomada\",\"novoStatus\":\"EM_ANDAMENTO\"}", 201);
        atualizarObra(id, "{\"texto\":\"Obra entregue\",\"novoStatus\":\"CONCLUIDA\"}", 201);

        mvc.perform(get("/obras/" + id).with(admin()))
                .andExpect(jsonPath("$.status").value("CONCLUIDA"))
                .andExpect(jsonPath("$.dataConclusao").value(LocalDate.now().toString()))
                .andExpect(jsonPath("$.atualizacoes.length()").value(5))
                .andExpect(jsonPath("$.atualizacoes[0].statusNovo").value("CONCLUIDA"))   // mais recente primeiro
                .andExpect(jsonPath("$.atualizacoes[0].statusAnterior").value("EM_ANDAMENTO"));

        // obra concluida e final
        atualizarObra(id, "{\"texto\":\"Reabrindo\",\"novoStatus\":\"EM_ANDAMENTO\"}", 400);
        atualizarObra(id, "{\"texto\":\"Mais uma observacao\"}", 400);
        mvc.perform(put("/obras/" + id).with(admin()).contentType(JSON).content("{\"titulo\":\"Outro nome\"}")).andExpect(status().isBadRequest());
        mvc.perform(delete("/obras/" + id).with(admin())).andExpect(status().isBadRequest());
    }

    @Test
    void obraNovaSoComecaPlanejadaOuEmAndamento() throws Exception {
        mvc.perform(post("/obras").with(admin()).contentType(JSON).content("{\"titulo\":\"Obra X\",\"statusInicial\":\"CONCLUIDA\"}"))
                .andExpect(status().isBadRequest());
        Long id = criarObra("{\"titulo\":\"Obra Y\",\"statusInicial\":\"EM_ANDAMENTO\"}");
        mvc.perform(get("/obras/" + id).with(admin()))
                .andExpect(jsonPath("$.status").value("EM_ANDAMENTO")).andExpect(jsonPath("$.dataInicio").value(LocalDate.now().toString()));
    }

    @Test
    void validacoesDeDatasEDeVinculosDaObra() throws Exception {
        Equipe inativa = new Equipe();
        inativa.setNome("Equipe Parada");
        inativa.setAtiva(false);
        inativa = equipeRepository.save(inativa);
        mvc.perform(post("/obras").with(admin()).contentType(JSON)
                        .content("{\"titulo\":\"Datas erradas\",\"dataInicio\":\"2026-06-10\",\"previsaoConclusao\":\"2026-06-01\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/obras").with(admin()).contentType(JSON).content("{\"titulo\":\"Equipe parada\",\"equipeId\":" + inativa.getId() + "}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/obras").with(admin()).contentType(JSON).content("{\"titulo\":\"Bairro inexistente\",\"bairroId\":999999}"))
                .andExpect(status().isNotFound());
        mvc.perform(post("/obras").with(admin()).contentType(JSON).content("{\"titulo\":\"ab\"}")).andExpect(status().isBadRequest());
    }

    @Test
    void mudarAPrevisaoDeConclusaoFicaNoHistorico() throws Exception {
        Long id = criarObra("{\"titulo\":\"Praca nova\",\"previsaoConclusao\":\"2099-01-10\"}");
        mvc.perform(put("/obras/" + id).with(admin()).contentType(JSON).content("{\"titulo\":\"Praca nova\",\"previsaoConclusao\":\"2099-03-15\"}"))
                .andExpect(status().isOk());
        mvc.perform(get("/obras/" + id).with(admin()))
                .andExpect(jsonPath("$.atualizacoes.length()").value(2))
                .andExpect(jsonPath("$.atualizacoes[0].texto").value(org.hamcrest.Matchers.containsString("10/01/2099")))
                .andExpect(jsonPath("$.atualizacoes[0].texto").value(org.hamcrest.Matchers.containsString("15/03/2099")));
    }

    @Test
    void obraNaoPublicaFicaSoComAAdministracaoEListaPorStatus() throws Exception {
        Pessoa morador = novaPessoa("mor");
        Long publica = criarObra("{\"titulo\":\"Obra publica\"}");
        Long interna = criarObra("{\"titulo\":\"Obra interna\",\"publica\":false}");

        mvc.perform(get("/obras").with(como(morador))).andExpect(jsonPath("$.total").value(1)).andExpect(jsonPath("$.itens[0].id").value(publica));
        mvc.perform(get("/obras?todas=true").with(como(morador))).andExpect(jsonPath("$.total").value(1)); // so a equipe usa "todas"
        mvc.perform(get("/obras?todas=true").with(admin())).andExpect(jsonPath("$.total").value(2));
        mvc.perform(get("/obras/" + interna).with(como(morador))).andExpect(status().isNotFound());
        mvc.perform(get("/obras/" + publica).with(como(morador)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.atualizacoes.length()").value(1));

        atualizarObra(publica, "{\"texto\":\"Iniciada\",\"novoStatus\":\"EM_ANDAMENTO\"}", 201);
        mvc.perform(get("/obras?status=EM_ANDAMENTO").with(como(morador))).andExpect(jsonPath("$.total").value(1));
        mvc.perform(get("/obras?status=PLANEJADA").with(como(morador))).andExpect(jsonPath("$.total").value(0));
        mvc.perform(get("/obras?busca=PUBLICA").with(como(morador))).andExpect(jsonPath("$.total").value(1));
    }

    @Test
    void moradorNaoGerenciaObras() throws Exception {
        Pessoa morador = novaPessoa("mor");
        Long id = criarObra("{\"titulo\":\"Obra Z\"}");
        mvc.perform(post("/obras").with(como(morador)).contentType(JSON).content("{\"titulo\":\"Tentativa\"}")).andExpect(status().isForbidden());
        mvc.perform(post("/obras/" + id + "/atualizacoes").with(como(morador)).contentType(JSON).content("{\"texto\":\"Tentativa\"}")).andExpect(status().isForbidden());
        mvc.perform(delete("/obras/" + id).with(como(morador))).andExpect(status().isForbidden());
    }

    @Test
    void excluirObraPlanejadaRemoveHistoricoEArquivos() throws Exception {
        Long id = criarObra("{\"titulo\":\"Sera excluida\"}");
        Long arq = enviar("/obras/" + id + "/arquivos", JPEG, "foto.jpg", "image/jpeg", "FOTO_ANTES", "true", 201);
        Path emDisco = pastaArquivos().resolve(arquivoRepository.findById(arq).orElseThrow().getArquivo());
        assertTrue(Files.exists(emDisco));

        mvc.perform(delete("/obras/" + id).with(admin())).andExpect(status().isNoContent());
        assertEquals(0, obraAtualizacaoRepository.count());
        assertEquals(0, arquivoRepository.count());
        assertFalse(Files.exists(emDisco));
    }

    // ---------- arquivos (upload seguro) ----------

    @Test
    void uploadConfereOConteudoRealEAsRegrasDeCategoria() throws Exception {
        Long obra = criarObra("{\"titulo\":\"Obra com arquivos\"}");
        String url = "/obras/" + obra + "/arquivos";

        enviar(url, "MZ-isto-nao-e-uma-imagem".getBytes(StandardCharsets.US_ASCII), "foto.jpg", "image/jpeg", "FOTO", "true", 400); // extensao enganosa
        enviar(url, PDF, "laudo.pdf", "application/pdf", "FOTO", "true", 400);                                                       // PDF nao e foto
        enviar(url, "texto qualquer".getBytes(StandardCharsets.US_ASCII), "laudo.pdf", "application/pdf", "LAUDO_TECNICO", "true", 400);
        enviar(url, JPEG, "antes.jpg", "image/jpeg", "FOTO_ANTES", "true", 201);
        enviar(url, PDF, "laudo.pdf", "application/pdf", "LAUDO_TECNICO", "false", 201);
        assertEquals(2, arquivoRepository.countByObraId(obra));

        Arquivo laudo = arquivoRepository.findByObraIdOrderByDataDescIdDesc(obra).get(0);
        assertEquals("application/pdf", laudo.getTipoConteudo());
        assertTrue(laudo.getArquivo().matches("^[0-9a-f-]{36}\\.pdf$")); // nome em disco gerado, nao o enviado
    }

    @Test
    void soAAdministracaoEnviaEApagaArquivos() throws Exception {
        Pessoa morador = novaPessoa("mor");
        Long obra = criarObra("{\"titulo\":\"Obra X\"}");
        mvc.perform(multipart("/obras/" + obra + "/arquivos").file(new MockMultipartFile("arquivo", "f.jpg", "image/jpeg", JPEG)).with(como(morador)))
                .andExpect(status().isForbidden());
        Long arq = enviar("/obras/" + obra + "/arquivos", JPEG, "f.jpg", "image/jpeg", "FOTO", "true", 201);
        mvc.perform(delete("/arquivos/" + arq).with(como(morador))).andExpect(status().isForbidden());
        mvc.perform(delete("/arquivos/" + arq).with(admin())).andExpect(status().isNoContent());
        assertEquals(0, arquivoRepository.count());
    }

    @Test
    void cidadaoBaixaSoArquivosPublicosDeItensVisiveis() throws Exception {
        Pessoa morador = novaPessoa("mor");
        Long obra = criarObra("{\"titulo\":\"Obra com fotos\"}");
        Long publico = enviar("/obras/" + obra + "/arquivos", JPEG, "a.jpg", "image/jpeg", "FOTO", "true", 201);
        Long interno = enviar("/obras/" + obra + "/arquivos", PDF, "b.pdf", "application/pdf", "LAUDO_TECNICO", "false", 201);

        mvc.perform(get("/arquivos/" + publico).with(como(morador)))
                .andExpect(status().isOk()).andExpect(content().contentType("image/jpeg"));
        mvc.perform(get("/arquivos/" + interno).with(como(morador))).andExpect(status().isNotFound());
        mvc.perform(get("/arquivos/" + interno).with(admin())).andExpect(status().isOk()).andExpect(content().contentType("application/pdf"));

        // o cidadao nem ve o arquivo interno na lista da obra; a administracao ve os dois
        mvc.perform(get("/obras/" + obra).with(como(morador))).andExpect(jsonPath("$.arquivos.length()").value(1));
        mvc.perform(get("/obras/" + obra).with(admin())).andExpect(jsonPath("$.arquivos.length()").value(2));

        // obra que deixa de ser publica: ate o arquivo publico some para o cidadao
        mvc.perform(put("/obras/" + obra).with(admin()).contentType(JSON).content("{\"titulo\":\"Obra com fotos\",\"publica\":false}")).andExpect(status().isOk());
        mvc.perform(get("/arquivos/" + publico).with(como(morador))).andExpect(status().isNotFound());
    }

    @Test
    void excluirEquipamentoRemoveSuasFotos() throws Exception {
        Long id = criarEquipamento("Praca com foto", "PRACA", "");
        Long arq = enviar("/equipamentos/" + id + "/arquivos", JPEG, "praca.jpg", "image/jpeg", "FOTO", "true", 201);
        Path emDisco = pastaArquivos().resolve(arquivoRepository.findById(arq).orElseThrow().getArquivo());
        assertTrue(Files.exists(emDisco));

        mvc.perform(get("/equipamentos/" + id).with(admin())).andExpect(jsonPath("$.arquivos.length()").value(1));
        mvc.perform(delete("/equipamentos/" + id).with(admin())).andExpect(status().isNoContent());
        assertEquals(0, arquivoRepository.count());
        assertFalse(Files.exists(emDisco));
    }

    @Test
    void limpezaDeOrfaosDosArquivosEIndependenteDaLimpezaDasFotosDeOcorrencia() throws Exception {
        Long obra = criarObra("{\"titulo\":\"Obra limpeza\"}");
        Long registrado = enviar("/obras/" + obra + "/arquivos", JPEG, "ok.jpg", "image/jpeg", "FOTO", "true", 201);
        Path ok = pastaArquivos().resolve(arquivoRepository.findById(registrado).orElseThrow().getArquivo());
        Files.setLastModifiedTime(ok, FileTime.from(Instant.now().minus(Duration.ofHours(48)))); // antigo, mas REGISTRADO
        Path orfao = pastaArquivos().resolve("orfao-" + java.util.UUID.randomUUID() + ".jpg");
        Files.write(orfao, JPEG);
        Files.setLastModifiedTime(orfao, FileTime.from(Instant.now().minus(Duration.ofHours(48))));
        try {
            anexoService.limparArquivosOrfaos(); // a limpeza das fotos de ocorrencia NAO pode tocar na subpasta destes arquivos
            assertTrue(Files.exists(ok));
            assertTrue(Files.exists(orfao));

            arquivoService.limparArquivosOrfaos();
            assertTrue(Files.exists(ok), "arquivo registrado nunca e removido");
            assertFalse(Files.exists(orfao), "orfao antigo deveria ter sido removido");
        } finally {
            Files.deleteIfExists(orfao);
        }
    }

    // ---------- integracao com bairros e secretarias ----------

    @Test
    void bairroESecretariaEmUsoPorEquipamentoOuObraNaoSaoExcluidos() throws Exception {
        Bairro b = bairro("Centro", true);
        Secretaria s = secretaria("Secretaria de Obras");
        criarEquipamento("Escola do Centro", "ESCOLA", ",\"bairroId\":" + b.getId());
        criarObra("{\"titulo\":\"Obra da Secretaria\",\"secretariaId\":" + s.getId() + "}");

        mvc.perform(delete("/bairros/" + b.getId()).with(admin())).andExpect(status().isBadRequest());
        mvc.perform(delete("/secretarias/" + s.getId()).with(admin())).andExpect(status().isBadRequest());
    }
}

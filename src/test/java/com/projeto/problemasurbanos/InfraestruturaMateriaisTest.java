package com.projeto.problemasurbanos;

import com.projeto.problemasurbanos.entity.Bairro;
import com.projeto.problemasurbanos.entity.Equipe;
import com.projeto.problemasurbanos.entity.Obra;
import com.projeto.problemasurbanos.entity.Pessoa;
import com.projeto.problemasurbanos.entity.Prioridade;
import com.projeto.problemasurbanos.entity.Solicitacao;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.file.Files;
import java.nio.file.Path;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Parte 2b da expansao: infraestrutura urbana, intervencoes (historico de manutencao) e uso de materiais. */
class InfraestruturaMateriaisTest extends TesteBase {

    private static final MediaType JSON = MediaType.APPLICATION_JSON;
    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0x10, 'J', 'F', 'I', 'F', 0};

    @Value("${app.uploads}") private String pastaUploads;

    // ---------- fabricas ----------

    private Bairro bairro(String nome, boolean ativo) {
        Bairro b = new Bairro();
        b.setNome(nome);
        b.setAtivo(ativo);
        return bairroRepository.save(b);
    }

    private Equipe equipe(String nome, boolean ativa) {
        Equipe e = new Equipe();
        e.setNome(nome);
        e.setAtiva(ativa);
        return equipeRepository.save(e);
    }

    private Obra obra(String titulo, Bairro bairro) {
        Obra o = new Obra();
        o.setTitulo(titulo);
        o.setBairro(bairro);
        return obraRepository.save(o);
    }

    private Long infra(String tipo, String extra) throws Exception {
        MvcResult r = mvc.perform(post("/infraestruturas").with(admin()).contentType(JSON).content("{\"tipo\":\"" + tipo + "\"" + extra + "}"))
                .andExpect(status().isCreated()).andReturn();
        return Long.valueOf(com.jayway.jsonpath.JsonPath.read(r.getResponse().getContentAsString(), "$.id").toString());
    }

    private String hoje(int diasAtras) {
        return LocalDate.now().minusDays(diasAtras).toString();
    }

    private String intervencaoJson(String extra) {
        return "{\"data\":\"" + hoje(1) + "\",\"tipo\":\"REPARO\",\"descricao\":\"Troca da lampada queimada\"" + extra + "}";
    }

    private Long intervencao(Long infraId, String extra) throws Exception {
        MvcResult r = mvc.perform(post("/infraestruturas/" + infraId + "/intervencoes").with(admin()).contentType(JSON).content(intervencaoJson(extra)))
                .andExpect(status().isCreated()).andReturn();
        return Long.valueOf(com.jayway.jsonpath.JsonPath.read(r.getResponse().getContentAsString(), "$.id").toString());
    }

    private String materialJson(String material, String qtd, String custo, String data, String vinculo) {
        return "{\"material\":\"" + material + "\",\"quantidade\":" + qtd + ",\"unidade\":\"un\",\"custoUnitario\":" + custo
                + ",\"dataUtilizacao\":\"" + data + "\"" + vinculo + "}";
    }

    private Long material(String material, String qtd, String custo, String data, String vinculo) throws Exception {
        MvcResult r = mvc.perform(post("/materiais").with(admin()).contentType(JSON).content(materialJson(material, qtd, custo, data, vinculo)))
                .andExpect(status().isCreated()).andReturn();
        return Long.valueOf(com.jayway.jsonpath.JsonPath.read(r.getResponse().getContentAsString(), "$.id").toString());
    }

    // ---------- permissoes ----------

    @Test
    void modulosSaoSoDaAdministracao() throws Exception {
        Pessoa morador = novaPessoa("mor");
        Long id = infra("POSTE_ILUMINACAO", "");
        Solicitacao s = abrir(morador, "Rua das Flores, 100", Prioridade.MEDIA);

        mvc.perform(get("/infraestruturas").with(como(morador))).andExpect(status().isForbidden());
        mvc.perform(get("/infraestruturas/" + id).with(como(morador))).andExpect(status().isForbidden());
        mvc.perform(post("/infraestruturas").with(como(morador)).contentType(JSON).content("{\"tipo\":\"BUEIRO\"}")).andExpect(status().isForbidden());
        mvc.perform(post("/infraestruturas/" + id + "/intervencoes").with(como(morador)).contentType(JSON).content(intervencaoJson(""))).andExpect(status().isForbidden());
        mvc.perform(patch("/solicitacoes/" + s.getId() + "/infraestrutura").with(como(morador)).contentType(JSON)
                .content("{\"infraestruturaId\":" + id + "}")).andExpect(status().isForbidden());
        mvc.perform(get("/materiais").with(como(morador))).andExpect(status().isForbidden());
        mvc.perform(post("/materiais").with(como(morador)).contentType(JSON)
                .content(materialJson("Cabo", "1", "1.00", hoje(0), ",\"obraId\":1"))).andExpect(status().isForbidden());

        mvc.perform(get("/infraestruturas").with(admin())).andExpect(status().isOk());
        mvc.perform(get("/materiais").with(admin())).andExpect(status().isOk());
        mvc.perform(get("/infraestruturas")).andExpect(status().isUnauthorized());
    }

    // ---------- infraestrutura: cadastro e codigo ----------

    @Test
    void codigoEGeradoPorTipoEEmSequencia() throws Exception {
        infra("POSTE_ILUMINACAO", "");
        Long segundo = infra("POSTE_ILUMINACAO", ",\"descricao\":\"Poste duplo\"");
        Long via = infra("TRECHO_VIA", "");
        mvc.perform(get("/infraestruturas/" + segundo).with(admin()))
                .andExpect(jsonPath("$.codigo").value("POSTE-0002"))
                .andExpect(jsonPath("$.tipoRotulo").value("Poste de iluminação"))
                .andExpect(jsonPath("$.ativo").value(true));
        mvc.perform(get("/infraestruturas/" + via).with(admin())).andExpect(jsonPath("$.codigo").value("VIA-0001"));
    }

    @Test
    void codigoInformadoVaiEmMaiusculasEPrecisaSerUnico() throws Exception {
        mvc.perform(post("/infraestruturas").with(admin()).contentType(JSON).content("{\"tipo\":\"BUEIRO\",\"codigo\":\"bueiro-a12\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.codigo").value("BUEIRO-A12"));
        mvc.perform(post("/infraestruturas").with(admin()).contentType(JSON).content("{\"tipo\":\"BUEIRO\",\"codigo\":\"Bueiro-A12\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/infraestruturas").with(admin()).contentType(JSON).content("{\"tipo\":\"BUEIRO\",\"codigo\":\"a b\"}"))
                .andExpect(status().isBadRequest());
        // o gerador pula numeros ja usados e ignora codigos que nao terminam em numero
        mvc.perform(post("/infraestruturas").with(admin()).contentType(JSON).content("{\"tipo\":\"BUEIRO\",\"codigo\":\"BUEIRO-0007\"}")).andExpect(status().isCreated());
        mvc.perform(post("/infraestruturas").with(admin()).contentType(JSON).content("{\"tipo\":\"BUEIRO\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.codigo").value("BUEIRO-0008"));
    }

    @Test
    void validacoesDoCadastro() throws Exception {
        Bairro inativo = bairro("Vila Velha", false);
        mvc.perform(post("/infraestruturas").with(admin()).contentType(JSON).content("{\"descricao\":\"sem tipo\"}")).andExpect(status().isBadRequest());
        mvc.perform(post("/infraestruturas").with(admin()).contentType(JSON).content("{\"tipo\":\"NAVE_ESPACIAL\"}")).andExpect(status().isBadRequest());
        mvc.perform(post("/infraestruturas").with(admin()).contentType(JSON).content("{\"tipo\":\"PRACA\",\"latitude\":-23.5}")).andExpect(status().isBadRequest());
        mvc.perform(post("/infraestruturas").with(admin()).contentType(JSON).content("{\"tipo\":\"PRACA\",\"latitude\":-123.5,\"longitude\":-46.6}")).andExpect(status().isBadRequest());
        mvc.perform(post("/infraestruturas").with(admin()).contentType(JSON).content("{\"tipo\":\"PRACA\",\"bairroId\":" + inativo.getId() + "}")).andExpect(status().isBadRequest());
        mvc.perform(post("/infraestruturas").with(admin()).contentType(JSON).content("{\"tipo\":\"PRACA\",\"bairroId\":999999}")).andExpect(status().isNotFound());
        mvc.perform(post("/infraestruturas").with(admin()).contentType(JSON)
                .content("{\"tipo\":\"PRACA\",\"latitude\":-23.55,\"longitude\":-46.63,\"conservacao\":\"RUIM\",\"endereco\":\"Praca da Se\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.conservacaoRotulo").value("Ruim")).andExpect(jsonPath("$.latitude").value(-23.55));
    }

    @Test
    void edicaoMantemCodigoETipo() throws Exception {
        Bairro centro = bairro("Centro", true);
        Long id = infra("POSTE_ILUMINACAO", "");
        mvc.perform(put("/infraestruturas/" + id).with(admin()).contentType(JSON)
                        .content("{\"tipo\":\"POSTE_ILUMINACAO\",\"codigo\":\"OUTRO-9999\",\"endereco\":\"Av. Central, 50\",\"bairroId\":" + centro.getId() + ",\"conservacao\":\"BOM\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigo").value("POSTE-0001"))
                .andExpect(jsonPath("$.endereco").value("Av. Central, 50"))
                .andExpect(jsonPath("$.bairroNome").value("Centro"));
        mvc.perform(put("/infraestruturas/" + id).with(admin()).contentType(JSON).content("{\"tipo\":\"BUEIRO\"}")).andExpect(status().isBadRequest());
    }

    @Test
    void filtrosPaginacaoEDesativacao() throws Exception {
        Bairro centro = bairro("Centro", true);
        Bairro mooca = bairro("Mooca", true);
        infra("POSTE_ILUMINACAO", ",\"bairroId\":" + centro.getId() + ",\"conservacao\":\"RUIM\"");
        infra("POSTE_ILUMINACAO", ",\"bairroId\":" + mooca.getId() + ",\"endereco\":\"Rua das Palmeiras, 10\"");
        Long bueiro = infra("BUEIRO", ",\"bairroId\":" + mooca.getId());

        mvc.perform(get("/infraestruturas").with(admin())).andExpect(jsonPath("$.total").value(3));
        mvc.perform(get("/infraestruturas?tipo=POSTE_ILUMINACAO").with(admin())).andExpect(jsonPath("$.total").value(2));
        mvc.perform(get("/infraestruturas?bairroId=" + mooca.getId()).with(admin())).andExpect(jsonPath("$.total").value(2));
        mvc.perform(get("/infraestruturas?conservacao=RUIM").with(admin())).andExpect(jsonPath("$.total").value(1));
        mvc.perform(get("/infraestruturas?busca=palmeiras").with(admin())).andExpect(jsonPath("$.itens[0].codigo").value("POSTE-0002"));
        mvc.perform(get("/infraestruturas?busca=bueiro-0001").with(admin())).andExpect(jsonPath("$.total").value(1));
        mvc.perform(get("/infraestruturas?size=1&page=2").with(admin()))
                .andExpect(jsonPath("$.itens.length()").value(1)).andExpect(jsonPath("$.totalPaginas").value(3));

        mvc.perform(patch("/infraestruturas/" + bueiro + "/situacao").with(admin()).contentType(JSON).content("{\"ativo\":false}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.ativo").value(false));
        mvc.perform(get("/infraestruturas").with(admin())).andExpect(jsonPath("$.total").value(2));
        mvc.perform(get("/infraestruturas?todas=true").with(admin())).andExpect(jsonPath("$.total").value(3));
    }

    // ---------- intervencoes ----------

    @Test
    void intervencaoFicaNoHistoricoDaFicha() throws Exception {
        Equipe eq = equipe("Equipe Eletrica", true);
        Obra o = obra("Troca de luminarias", null);
        Long id = infra("POSTE_ILUMINACAO", "");
        mvc.perform(post("/infraestruturas/" + id + "/intervencoes").with(admin()).contentType(JSON)
                        .content(intervencaoJson(",\"obraId\":" + o.getId() + ",\"equipeId\":" + eq.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tipoRotulo").value("Reparo"))
                .andExpect(jsonPath("$.infraestruturaCodigo").value("POSTE-0001"))
                .andExpect(jsonPath("$.obraTitulo").value("Troca de luminarias"))
                .andExpect(jsonPath("$.equipeNome").value("Equipe Eletrica"))
                .andExpect(jsonPath("$.autor").value(ADMIN_EMAIL)); // o admin dos testes nao tem cadastro de pessoa: usa o e-mail
        mvc.perform(get("/infraestruturas/" + id).with(admin()))
                .andExpect(jsonPath("$.intervencoes.length()").value(1))
                .andExpect(jsonPath("$.intervencoes[0].descricao").value("Troca da lampada queimada"));
    }

    @Test
    void validacoesDaIntervencao() throws Exception {
        Equipe inativa = equipe("Equipe Parada", false);
        Long id = infra("BUEIRO", "");
        String ok = intervencaoJson("");
        mvc.perform(post("/infraestruturas/" + id + "/intervencoes").with(admin()).contentType(JSON)
                .content("{\"data\":\"" + LocalDate.now().plusDays(3) + "\",\"tipo\":\"REPARO\",\"descricao\":\"Reparo futuro\"}")).andExpect(status().isBadRequest());
        mvc.perform(post("/infraestruturas/" + id + "/intervencoes").with(admin()).contentType(JSON)
                .content("{\"data\":\"" + hoje(1) + "\",\"tipo\":\"REPARO\",\"descricao\":\"  \"}")).andExpect(status().isBadRequest());
        mvc.perform(post("/infraestruturas/" + id + "/intervencoes").with(admin()).contentType(JSON)
                .content("{\"data\":\"" + hoje(1) + "\",\"descricao\":\"Sem tipo\"}")).andExpect(status().isBadRequest());
        mvc.perform(post("/infraestruturas/" + id + "/intervencoes").with(admin()).contentType(JSON)
                .content(intervencaoJson(",\"equipeId\":" + inativa.getId()))).andExpect(status().isBadRequest());
        mvc.perform(post("/infraestruturas/" + id + "/intervencoes").with(admin()).contentType(JSON)
                .content(intervencaoJson(",\"obraId\":999999"))).andExpect(status().isNotFound());
        mvc.perform(post("/infraestruturas/999999/intervencoes").with(admin()).contentType(JSON).content(ok)).andExpect(status().isNotFound());

        // infraestrutura desativada nao recebe intervencao nova
        mvc.perform(patch("/infraestruturas/" + id + "/situacao").with(admin()).contentType(JSON).content("{\"ativo\":false}")).andExpect(status().isOk());
        mvc.perform(post("/infraestruturas/" + id + "/intervencoes").with(admin()).contentType(JSON).content(ok)).andExpect(status().isBadRequest());
    }

    @Test
    void intervencaoPodeSerEditadaEExcluida() throws Exception {
        Long id = infra("CALCADA", "");
        Long iv = intervencao(id, "");
        mvc.perform(put("/intervencoes/" + iv).with(admin()).contentType(JSON)
                        .content("{\"data\":\"" + hoje(2) + "\",\"tipo\":\"INSPECAO\",\"descricao\":\"Vistoria da calcada\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.tipoRotulo").value("Inspeção")).andExpect(jsonPath("$.data").value(hoje(2)));
        mvc.perform(delete("/intervencoes/" + iv).with(admin())).andExpect(status().isNoContent());
        mvc.perform(get("/infraestruturas/" + id).with(admin())).andExpect(jsonPath("$.intervencoes.length()").value(0));
        mvc.perform(delete("/intervencoes/" + iv).with(admin())).andExpect(status().isNotFound());
    }

    // ---------- ocorrencias ligadas ----------

    @Test
    void ocorrenciaLigadaApareceNaFichaSemDadosPessoais() throws Exception {
        Pessoa morador = novaPessoa("mor");
        Solicitacao s = abrir(morador, "Rua das Flores, 100", Prioridade.ALTA);
        Long id = infra("POSTE_ILUMINACAO", "");
        mvc.perform(patch("/solicitacoes/" + s.getId() + "/infraestrutura").with(admin()).contentType(JSON).content("{\"infraestruturaId\":" + id + "}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.infraestruturaCodigo").value("POSTE-0001"));
        mvc.perform(get("/infraestruturas/" + id).with(admin()))
                .andExpect(jsonPath("$.ocorrencias.length()").value(1))
                .andExpect(jsonPath("$.ocorrencias[0].id").value(s.getId()))
                .andExpect(jsonPath("$.ocorrencias[0].localizacao").value("Rua das Flores, 100"))
                .andExpect(jsonPath("$.ocorrencias[0].pessoa").doesNotExist())
                .andExpect(jsonPath("$.ocorrencias[0].pessoaId").doesNotExist());
        assertEquals(id, solicitacaoRepository.findById(s.getId()).orElseThrow().getInfraestrutura().getId());

        // desfaz o vinculo
        mvc.perform(patch("/solicitacoes/" + s.getId() + "/infraestrutura").with(admin()).contentType(JSON).content("{\"infraestruturaId\":null}"))
                .andExpect(status().isOk());
        mvc.perform(get("/infraestruturas/" + id).with(admin())).andExpect(jsonPath("$.ocorrencias.length()").value(0));
    }

    @Test
    void vinculoRecusaInfraestruturaDesativadaEIdsInexistentes() throws Exception {
        Pessoa morador = novaPessoa("mor");
        Solicitacao s = abrir(morador, "Rua das Flores, 100", Prioridade.MEDIA);
        Long id = infra("POSTE_ILUMINACAO", "");
        mvc.perform(patch("/solicitacoes/" + s.getId() + "/infraestrutura").with(admin()).contentType(JSON).content("{\"infraestruturaId\":999999}"))
                .andExpect(status().isNotFound());
        mvc.perform(patch("/solicitacoes/999999/infraestrutura").with(admin()).contentType(JSON).content("{\"infraestruturaId\":" + id + "}"))
                .andExpect(status().isNotFound());
        mvc.perform(patch("/infraestruturas/" + id + "/situacao").with(admin()).contentType(JSON).content("{\"ativo\":false}")).andExpect(status().isOk());
        mvc.perform(patch("/solicitacoes/" + s.getId() + "/infraestrutura").with(admin()).contentType(JSON).content("{\"infraestruturaId\":" + id + "}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void intervencaoRecusaOcorrenciaLigadaAOutraInfraestrutura() throws Exception {
        Pessoa morador = novaPessoa("mor");
        Solicitacao s = abrir(morador, "Rua das Flores, 100", Prioridade.MEDIA);
        Long a = infra("POSTE_ILUMINACAO", "");
        Long b = infra("POSTE_ILUMINACAO", "");
        mvc.perform(patch("/solicitacoes/" + s.getId() + "/infraestrutura").with(admin()).contentType(JSON).content("{\"infraestruturaId\":" + a + "}")).andExpect(status().isOk());
        mvc.perform(post("/infraestruturas/" + b + "/intervencoes").with(admin()).contentType(JSON).content(intervencaoJson(",\"solicitacaoId\":" + s.getId())))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/infraestruturas/" + a + "/intervencoes").with(admin()).contentType(JSON).content(intervencaoJson(",\"solicitacaoId\":" + s.getId())))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.solicitacaoCodigo").value(String.format("#URB-%04d", s.getId())));
    }

    // ---------- exclusao ----------

    @Test
    void infraestruturaComHistoricoSoPodeSerDesativada() throws Exception {
        Pessoa morador = novaPessoa("mor");
        Long comIntervencao = infra("BUEIRO", "");
        intervencao(comIntervencao, "");
        Long comOcorrencia = infra("BUEIRO", "");
        Solicitacao s = abrir(morador, "Rua das Flores, 100", Prioridade.MEDIA);
        mvc.perform(patch("/solicitacoes/" + s.getId() + "/infraestrutura").with(admin()).contentType(JSON).content("{\"infraestruturaId\":" + comOcorrencia + "}")).andExpect(status().isOk());
        Long livre = infra("BUEIRO", "");

        mvc.perform(delete("/infraestruturas/" + comIntervencao).with(admin())).andExpect(status().isBadRequest());
        mvc.perform(delete("/infraestruturas/" + comOcorrencia).with(admin())).andExpect(status().isBadRequest());
        mvc.perform(delete("/infraestruturas/" + livre).with(admin())).andExpect(status().isNoContent());
        mvc.perform(get("/infraestruturas/" + livre).with(admin())).andExpect(status().isNotFound());
        assertTrue(infraestruturaRepository.findById(comIntervencao).isPresent());
    }

    @Test
    void bairroComInfraestruturaNaoEExcluidoSoDesativado() throws Exception {
        Bairro b = bairro("Centro", true);
        infra("PRACA", ",\"bairroId\":" + b.getId());
        mvc.perform(delete("/bairros/" + b.getId()).with(admin())).andExpect(status().isBadRequest());
        assertTrue(bairroRepository.findById(b.getId()).isPresent());
    }

    @Test
    void obraComIntervencaoOuMaterialNaoEExcluida() throws Exception {
        Obra comIntervencao = obra("Obra A", null);
        Obra comMaterial = obra("Obra B", null);
        Obra livre = obra("Obra C", null);
        Long id = infra("POSTE_ILUMINACAO", "");
        intervencao(id, ",\"obraId\":" + comIntervencao.getId());
        material("Cabo", "10", "2.50", hoje(0), ",\"obraId\":" + comMaterial.getId());

        mvc.perform(delete("/obras/" + comIntervencao.getId()).with(admin())).andExpect(status().isBadRequest());
        mvc.perform(delete("/obras/" + comMaterial.getId()).with(admin())).andExpect(status().isBadRequest());
        mvc.perform(delete("/obras/" + livre.getId()).with(admin())).andExpect(status().isNoContent());
    }

    // ---------- arquivos da infraestrutura ----------

    @Test
    void arquivosDaInfraestruturaSaoInternosEApagadosComEla() throws Exception {
        Pessoa morador = novaPessoa("mor");
        Long id = infra("POSTE_ILUMINACAO", "");
        MvcResult r = mvc.perform(multipart("/infraestruturas/" + id + "/arquivos").file(new MockMultipartFile("arquivo", "poste.jpg", "image/jpeg", JPEG))
                        .param("categoria", "FOTO").param("publico", "true").with(admin()))
                .andExpect(status().isCreated()).andReturn();
        Long arq = Long.valueOf(com.jayway.jsonpath.JsonPath.read(r.getResponse().getContentAsString(), "$.id").toString());
        mvc.perform(multipart("/infraestruturas/" + id + "/arquivos").file(new MockMultipartFile("arquivo", "poste.jpg", "image/jpeg", JPEG))
                .param("categoria", "FOTO").with(como(morador))).andExpect(status().isForbidden());

        mvc.perform(get("/infraestruturas/" + id).with(admin())).andExpect(jsonPath("$.arquivos.length()").value(1));
        mvc.perform(get("/arquivos/" + arq).with(admin())).andExpect(status().isOk());
        // mesmo marcado como "publico", o arquivo de infraestrutura nao e servido a cidadaos
        mvc.perform(get("/arquivos/" + arq).with(como(morador))).andExpect(status().isNotFound());

        Path emDisco = Path.of(pastaUploads).toAbsolutePath().normalize().resolve("arquivos").resolve(arquivoRepository.findById(arq).orElseThrow().getArquivo());
        assertTrue(Files.exists(emDisco));
        mvc.perform(delete("/infraestruturas/" + id).with(admin())).andExpect(status().isNoContent());
        assertEquals(0, arquivoRepository.count());
        assertFalse(Files.exists(emDisco));
    }

    // ---------- materiais ----------

    @Test
    void custoTotalECalculadoENaoGravado() throws Exception {
        Obra o = obra("Recapeamento", null);
        mvc.perform(post("/materiais").with(admin()).contentType(JSON)
                        .content(materialJson("Asfalto CBUQ", "2.5", "10.10", hoje(0), ",\"obraId\":" + o.getId() + ",\"observacoes\":\"  lote 3  \"")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.custoTotal").value(25.25))
                .andExpect(jsonPath("$.obraTitulo").value("Recapeamento"))
                .andExpect(jsonPath("$.observacoes").value("lote 3"))
                .andExpect(jsonPath("$.autor").value(ADMIN_EMAIL));
        assertEquals(1, usoMaterialRepository.count());
        // mudar a quantidade muda o total na hora (nao existe coluna de total para ficar desatualizada)
        Long id = usoMaterialRepository.findAll().get(0).getId();
        mvc.perform(put("/materiais/" + id).with(admin()).contentType(JSON)
                        .content(materialJson("Asfalto CBUQ", "4", "10.10", hoje(0), ",\"obraId\":" + o.getId())))
                .andExpect(status().isOk()).andExpect(jsonPath("$.custoTotal").value(40.4));
    }

    @Test
    void validacoesDoLancamentoDeMaterial() throws Exception {
        Obra o = obra("Obra A", null);
        Equipe inativa = equipe("Equipe Parada", false);
        String v = ",\"obraId\":" + o.getId();
        // sem nenhum vinculo
        mvc.perform(post("/materiais").with(admin()).contentType(JSON).content(materialJson("Cabo", "1", "1.00", hoje(0), ""))).andExpect(status().isBadRequest());
        // quantidade zero/negativa, custo negativo, data futura, texto em branco
        mvc.perform(post("/materiais").with(admin()).contentType(JSON).content(materialJson("Cabo", "0", "1.00", hoje(0), v))).andExpect(status().isBadRequest());
        mvc.perform(post("/materiais").with(admin()).contentType(JSON).content(materialJson("Cabo", "-3", "1.00", hoje(0), v))).andExpect(status().isBadRequest());
        mvc.perform(post("/materiais").with(admin()).contentType(JSON).content(materialJson("Cabo", "1", "-1.00", hoje(0), v))).andExpect(status().isBadRequest());
        mvc.perform(post("/materiais").with(admin()).contentType(JSON).content(materialJson("Cabo", "1", "1.005", hoje(0), v))).andExpect(status().isBadRequest());
        mvc.perform(post("/materiais").with(admin()).contentType(JSON).content(materialJson("Cabo", "1", "1.00", LocalDate.now().plusDays(1).toString(), v))).andExpect(status().isBadRequest());
        mvc.perform(post("/materiais").with(admin()).contentType(JSON).content(materialJson("  ", "1", "1.00", hoje(0), v))).andExpect(status().isBadRequest());
        // referencias que nao existem / equipe desativada
        mvc.perform(post("/materiais").with(admin()).contentType(JSON).content(materialJson("Cabo", "1", "1.00", hoje(0), ",\"obraId\":999999"))).andExpect(status().isNotFound());
        mvc.perform(post("/materiais").with(admin()).contentType(JSON).content(materialJson("Cabo", "1", "1.00", hoje(0), ",\"intervencaoId\":999999"))).andExpect(status().isNotFound());
        mvc.perform(post("/materiais").with(admin()).contentType(JSON).content(materialJson("Cabo", "1", "1.00", hoje(0), v + ",\"equipeId\":" + inativa.getId()))).andExpect(status().isBadRequest());
        // custo zero e valido (material doado)
        mvc.perform(post("/materiais").with(admin()).contentType(JSON).content(materialJson("Brita doada", "5", "0", hoje(0), v)))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.custoTotal").value(0.0));
        assertEquals(1, usoMaterialRepository.count());
    }

    @Test
    void intervencaoDeOutraObraEhRecusadaEASemObraEhHerdada() throws Exception {
        Obra a = obra("Obra A", null);
        Obra b = obra("Obra B", null);
        Long infraId = infra("POSTE_ILUMINACAO", "");
        Long iv = intervencao(infraId, ",\"obraId\":" + a.getId());
        mvc.perform(post("/materiais").with(admin()).contentType(JSON)
                .content(materialJson("Lampada", "1", "30.00", hoje(0), ",\"obraId\":" + b.getId() + ",\"intervencaoId\":" + iv))).andExpect(status().isBadRequest());
        // so a intervencao: a obra dela e herdada, entao o filtro por obra enxerga o lancamento
        mvc.perform(post("/materiais").with(admin()).contentType(JSON).content(materialJson("Lampada", "2", "30.00", hoje(0), ",\"intervencaoId\":" + iv)))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.obraId").value(a.getId()))
                .andExpect(jsonPath("$.infraestruturaCodigo").value("POSTE-0001"));
        mvc.perform(get("/materiais?obraId=" + a.getId()).with(admin())).andExpect(jsonPath("$.lancamentos").value(1));
        // intervencao com materiais lancados nao pode ser excluida nem trocar de obra
        mvc.perform(delete("/intervencoes/" + iv).with(admin())).andExpect(status().isBadRequest());
        mvc.perform(put("/intervencoes/" + iv).with(admin()).contentType(JSON).content(intervencaoJson(",\"obraId\":" + b.getId()))).andExpect(status().isBadRequest());
        mvc.perform(put("/intervencoes/" + iv).with(admin()).contentType(JSON).content(intervencaoJson(",\"obraId\":" + a.getId()))).andExpect(status().isOk());
    }

    @Test
    void materialSemObraFicaSoComAIntervencao() throws Exception {
        Long infraId = infra("BUEIRO", "");
        Long iv = intervencao(infraId, "");
        mvc.perform(post("/materiais").with(admin()).contentType(JSON).content(materialJson("Grade de ferro", "1", "180.00", hoje(0), ",\"intervencaoId\":" + iv)))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.obraId").doesNotExist()).andExpect(jsonPath("$.intervencaoResumo").exists());
    }

    @Test
    void consultaFiltraPorObraBairroEquipePeriodoEBusca() throws Exception {
        Bairro centro = bairro("Centro", true);
        Bairro mooca = bairro("Mooca", true);
        Equipe e1 = equipe("Equipe 1", true);
        Equipe e2 = equipe("Equipe 2", true);
        Obra obraCentro = obra("Obra no Centro", centro);
        Obra obraSemBairro = obra("Obra sem bairro", null);
        Long infraMooca = infra("POSTE_ILUMINACAO", ",\"bairroId\":" + mooca.getId());
        Long ivMooca = intervencao(infraMooca, "");

        material("Cimento", "10", "5.00", hoje(10), ",\"obraId\":" + obraCentro.getId() + ",\"equipeId\":" + e1.getId());   // 50,00 (centro)
        material("Areia", "4", "20.00", hoje(5), ",\"obraId\":" + obraCentro.getId() + ",\"equipeId\":" + e2.getId());      // 80,00 (centro)
        material("Lampada LED", "3", "30.00", hoje(2), ",\"intervencaoId\":" + ivMooca + ",\"equipeId\":" + e1.getId());   // 90,00 (mooca, via infraestrutura)
        material("Tinta", "1", "12.34", hoje(1), ",\"obraId\":" + obraSemBairro.getId());                                  // 12,34 (sem bairro)

        mvc.perform(get("/materiais").with(admin())).andExpect(jsonPath("$.lancamentos").value(4)).andExpect(jsonPath("$.custoTotal").value(232.34));
        mvc.perform(get("/materiais?obraId=" + obraCentro.getId()).with(admin())).andExpect(jsonPath("$.lancamentos").value(2)).andExpect(jsonPath("$.custoTotal").value(130.0));
        mvc.perform(get("/materiais?bairroId=" + centro.getId()).with(admin())).andExpect(jsonPath("$.lancamentos").value(2));
        // bairro via infraestrutura da intervencao
        mvc.perform(get("/materiais?bairroId=" + mooca.getId()).with(admin()))
                .andExpect(jsonPath("$.lancamentos").value(1)).andExpect(jsonPath("$.custoTotal").value(90.0))
                .andExpect(jsonPath("$.pagina.itens[0].material").value("Lampada LED")).andExpect(jsonPath("$.pagina.itens[0].bairroNome").value("Mooca"));
        mvc.perform(get("/materiais?equipeId=" + e1.getId()).with(admin())).andExpect(jsonPath("$.lancamentos").value(2)).andExpect(jsonPath("$.custoTotal").value(140.0));
        mvc.perform(get("/materiais?de=" + hoje(6) + "&ate=" + hoje(2)).with(admin())).andExpect(jsonPath("$.lancamentos").value(2)).andExpect(jsonPath("$.custoTotal").value(170.0));
        mvc.perform(get("/materiais?de=" + hoje(2)).with(admin())).andExpect(jsonPath("$.lancamentos").value(2));
        mvc.perform(get("/materiais?ate=" + hoje(10)).with(admin())).andExpect(jsonPath("$.lancamentos").value(1));
        mvc.perform(get("/materiais?busca=led").with(admin())).andExpect(jsonPath("$.lancamentos").value(1));
        // filtros combinados
        mvc.perform(get("/materiais?obraId=" + obraCentro.getId() + "&equipeId=" + e2.getId()).with(admin()))
                .andExpect(jsonPath("$.lancamentos").value(1)).andExpect(jsonPath("$.custoTotal").value(80.0));
        mvc.perform(get("/materiais?obraId=999999").with(admin())).andExpect(jsonPath("$.lancamentos").value(0)).andExpect(jsonPath("$.custoTotal").value(0));
        // periodo invertido
        mvc.perform(get("/materiais?de=" + hoje(1) + "&ate=" + hoje(5)).with(admin())).andExpect(status().isBadRequest());
    }

    @Test
    void totaisCobremTodasAsPaginasEOArredondamentoEPorLinha() throws Exception {
        Obra o = obra("Obra A", null);
        // 0,5 x 0,01 = 0,005 -> cada linha mostra 0,01 (meio para cima); a soma das linhas e 0,03 (nao 0,02)
        for (int i = 0; i < 3; i++) {
            material("Parafuso " + i, "0.5", "0.01", hoje(0), ",\"obraId\":" + o.getId());
        }
        mvc.perform(get("/materiais?size=1&page=0").with(admin()))
                .andExpect(jsonPath("$.pagina.itens.length()").value(1))
                .andExpect(jsonPath("$.pagina.total").value(3))
                .andExpect(jsonPath("$.pagina.totalPaginas").value(3))
                .andExpect(jsonPath("$.pagina.itens[0].custoTotal").value(0.01))
                .andExpect(jsonPath("$.lancamentos").value(3))
                .andExpect(jsonPath("$.custoTotal").value(0.03));
    }

    @Test
    void lancamentoPodeSerExcluido() throws Exception {
        Obra o = obra("Obra A", null);
        Long id = material("Cabo", "1", "1.00", hoje(0), ",\"obraId\":" + o.getId());
        mvc.perform(delete("/materiais/" + id).with(admin())).andExpect(status().isNoContent());
        mvc.perform(get("/materiais/" + id).with(admin())).andExpect(status().isNotFound());
        mvc.perform(delete("/materiais/" + id).with(admin())).andExpect(status().isNotFound());
    }
}

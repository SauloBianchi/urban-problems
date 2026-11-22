package com.projeto.problemasurbanos;

import com.projeto.problemasurbanos.entity.Bairro;
import com.projeto.problemasurbanos.entity.Obra;
import com.projeto.problemasurbanos.entity.Pessoa;
import com.projeto.problemasurbanos.entity.Secretaria;
import com.projeto.problemasurbanos.service.ServicoPublicoSeeder;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Parte 3a da expansao: avisos e interdicoes + catalogo de servicos publicos. */
class AvisosServicosTest extends TesteBase {

    private static final MediaType JSON = MediaType.APPLICATION_JSON;

    @Autowired private ServicoPublicoSeeder seeder;

    // ---------- fabricas ----------

    private Bairro bairro(String nome, boolean ativo) {
        Bairro b = new Bairro();
        b.setNome(nome);
        b.setAtivo(ativo);
        return bairroRepository.save(b);
    }

    private Secretaria secretaria(String nome, boolean ativa) {
        Secretaria s = new Secretaria();
        s.setNome(nome);
        s.setAtiva(ativa);
        return secretariaRepository.save(s);
    }

    private Obra obra(String titulo, boolean publica) {
        Obra o = new Obra();
        o.setTitulo(titulo);
        o.setPublica(publica);
        return obraRepository.save(o);
    }

    private String dia(int deslocamento) {
        return LocalDate.now().plusDays(deslocamento).toString();
    }

    private String avisoJson(String titulo, int inicio, Integer fim, boolean publicado, String extra) {
        return "{\"titulo\":\"" + titulo + "\",\"descricao\":\"Descricao do aviso " + titulo + "\",\"categoria\":\"OBRAS\",\"inicio\":\"" + dia(inicio) + "\""
                + (fim != null ? ",\"fim\":\"" + dia(fim) + "\"" : "") + ",\"publicado\":" + publicado + extra + "}";
    }

    private Long aviso(String titulo, int inicio, Integer fim, boolean publicado, String extra) throws Exception {
        MvcResult r = mvc.perform(post("/avisos").with(admin()).contentType(JSON).content(avisoJson(titulo, inicio, fim, publicado, extra)))
                .andExpect(status().isCreated()).andReturn();
        return Long.valueOf(com.jayway.jsonpath.JsonPath.read(r.getResponse().getContentAsString(), "$.id").toString());
    }

    private Long servico(String nome, String extra) throws Exception {
        MvcResult r = mvc.perform(post("/servicos-publicos").with(admin()).contentType(JSON).content("{\"nome\":\"" + nome + "\"" + extra + "}"))
                .andExpect(status().isCreated()).andReturn();
        return Long.valueOf(com.jayway.jsonpath.JsonPath.read(r.getResponse().getContentAsString(), "$.id").toString());
    }

    // ---------- avisos: permissoes e validacoes ----------

    @Test
    void moradorLeAvisosMasNaoGerencia() throws Exception {
        Pessoa morador = novaPessoa("mor");
        Long id = aviso("Obra na Rua A", -1, 5, true, "");
        mvc.perform(get("/avisos").with(como(morador))).andExpect(status().isOk());
        mvc.perform(get("/avisos/" + id).with(como(morador))).andExpect(status().isOk());
        mvc.perform(post("/avisos").with(como(morador)).contentType(JSON).content(avisoJson("X aviso", 0, null, true, ""))).andExpect(status().isForbidden());
        mvc.perform(put("/avisos/" + id).with(como(morador)).contentType(JSON).content(avisoJson("Y aviso", 0, null, true, ""))).andExpect(status().isForbidden());
        mvc.perform(patch("/avisos/" + id + "/publicacao").with(como(morador)).contentType(JSON).content("{\"ativo\":false}")).andExpect(status().isForbidden());
        mvc.perform(delete("/avisos/" + id).with(como(morador))).andExpect(status().isForbidden());
        mvc.perform(get("/avisos")).andExpect(status().isUnauthorized());
    }

    @Test
    void validacoesDoAviso() throws Exception {
        Bairro inativo = bairro("Vila Velha", false);
        Secretaria secInativa = secretaria("Secretaria Parada", false);
        String ok = avisoJson("Aviso valido", 0, null, true, "");
        mvc.perform(post("/avisos").with(admin()).contentType(JSON).content("{\"descricao\":\"sem titulo\",\"categoria\":\"GERAL\"}")).andExpect(status().isBadRequest());
        mvc.perform(post("/avisos").with(admin()).contentType(JSON).content("{\"titulo\":\"Sem descricao\",\"categoria\":\"GERAL\"}")).andExpect(status().isBadRequest());
        mvc.perform(post("/avisos").with(admin()).contentType(JSON).content("{\"titulo\":\"Sem categoria\",\"descricao\":\"texto do aviso\"}")).andExpect(status().isBadRequest());
        mvc.perform(post("/avisos").with(admin()).contentType(JSON).content(ok.replace("OBRAS", "INEXISTENTE"))).andExpect(status().isBadRequest());
        mvc.perform(post("/avisos").with(admin()).contentType(JSON).content(avisoJson("Fim antes do inicio", 3, 1, true, ""))).andExpect(status().isBadRequest());
        mvc.perform(post("/avisos").with(admin()).contentType(JSON).content(avisoJson("Bairro inativo", 0, null, true, ",\"bairroIds\":[" + inativo.getId() + "]"))).andExpect(status().isBadRequest());
        mvc.perform(post("/avisos").with(admin()).contentType(JSON).content(avisoJson("Bairro inexistente", 0, null, true, ",\"bairroIds\":[999999]"))).andExpect(status().isNotFound());
        mvc.perform(post("/avisos").with(admin()).contentType(JSON).content(avisoJson("Secretaria inativa", 0, null, true, ",\"secretariaId\":" + secInativa.getId()))).andExpect(status().isBadRequest());
        mvc.perform(post("/avisos").with(admin()).contentType(JSON).content(avisoJson("Obra inexistente", 0, null, true, ",\"obraId\":999999"))).andExpect(status().isNotFound());
        mvc.perform(post("/avisos").with(admin()).contentType(JSON).content(avisoJson("Servico inexistente", 0, null, true, ",\"servicoId\":999999"))).andExpect(status().isNotFound());
        assertEquals(0, avisoRepository.count());
        // sem inicio = hoje; ids de bairro repetidos valem uma vez
        Bairro b = bairro("Centro", true);
        mvc.perform(post("/avisos").with(admin()).contentType(JSON)
                        .content("{\"titulo\":\"Sem inicio\",\"descricao\":\"texto do aviso\",\"categoria\":\"GERAL\",\"publicado\":true,\"bairroIds\":[" + b.getId() + "," + b.getId() + "]}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.inicio").value(dia(0))).andExpect(jsonPath("$.bairros.length()").value(1))
                .andExpect(jsonPath("$.situacao").value("VIGENTE")).andExpect(jsonPath("$.autor").value(ADMIN_EMAIL));
    }

    // ---------- avisos: visibilidade ----------

    @Test
    void moradorVeSoAvisosPublicadosEVigentes() throws Exception {
        Pessoa morador = novaPessoa("mor");
        Long vigente = aviso("Vigente", -2, 3, true, "");
        Long semFim = aviso("Vigente sem data final", -2, null, true, "");
        Long rascunho = aviso("Rascunho", -2, 3, false, "");
        Long agendado = aviso("Agendado", 2, 5, true, "");
        Long encerrado = aviso("Encerrado", -9, -1, true, "");
        Long venceHoje = aviso("Vence hoje", -3, 0, true, "");

        mvc.perform(get("/avisos").with(como(morador))).andExpect(jsonPath("$.total").value(3));
        mvc.perform(get("/avisos?todos=true").with(como(morador))).andExpect(jsonPath("$.total").value(3)); // "todos" so vale para a equipe
        mvc.perform(get("/avisos?todos=true").with(admin())).andExpect(jsonPath("$.total").value(6));
        mvc.perform(get("/avisos").with(admin())).andExpect(jsonPath("$.total").value(3));
        mvc.perform(get("/avisos/" + vigente).with(como(morador))).andExpect(status().isOk());
        mvc.perform(get("/avisos/" + semFim).with(como(morador))).andExpect(status().isOk());
        mvc.perform(get("/avisos/" + venceHoje).with(como(morador))).andExpect(status().isOk());
        for (Long oculto : new Long[]{rascunho, agendado, encerrado}) {
            mvc.perform(get("/avisos/" + oculto).with(como(morador))).andExpect(status().isNotFound());
            mvc.perform(get("/avisos/" + oculto).with(admin())).andExpect(status().isOk());
        }
        // situacao derivada
        mvc.perform(get("/avisos/" + rascunho).with(admin())).andExpect(jsonPath("$.situacao").value("RASCUNHO")).andExpect(jsonPath("$.situacaoRotulo").value("Rascunho"));
        mvc.perform(get("/avisos/" + agendado).with(admin())).andExpect(jsonPath("$.situacao").value("AGENDADO"));
        mvc.perform(get("/avisos/" + encerrado).with(admin())).andExpect(jsonPath("$.situacao").value("ENCERRADO"));
        mvc.perform(get("/avisos/" + vigente).with(admin())).andExpect(jsonPath("$.situacao").value("VIGENTE"));
    }

    @Test
    void publicarEDespublicarMudaOQueOMoradorVe() throws Exception {
        Pessoa morador = novaPessoa("mor");
        Long id = aviso("Aviso de teste", -1, null, false, "");
        mvc.perform(get("/avisos/" + id).with(como(morador))).andExpect(status().isNotFound());
        mvc.perform(patch("/avisos/" + id + "/publicacao").with(admin()).contentType(JSON).content("{\"ativo\":true}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.publicado").value(true)).andExpect(jsonPath("$.situacao").value("VIGENTE"));
        mvc.perform(get("/avisos/" + id).with(como(morador))).andExpect(status().isOk());
        mvc.perform(patch("/avisos/" + id + "/publicacao").with(admin()).contentType(JSON).content("{\"ativo\":false}")).andExpect(status().isOk());
        mvc.perform(get("/avisos/" + id).with(como(morador))).andExpect(status().isNotFound());
        mvc.perform(patch("/avisos/999999/publicacao").with(admin()).contentType(JSON).content("{\"ativo\":true}")).andExpect(status().isNotFound());
    }

    @Test
    void filtroPorBairroIncluiAvisosDaCidadeToda() throws Exception {
        Pessoa morador = novaPessoa("mor");
        Bairro a = bairro("Bairro A", true);
        Bairro b = bairro("Bairro B", true);
        aviso("So do A", -1, null, true, ",\"bairroIds\":[" + a.getId() + "]");
        aviso("A e B", -1, null, true, ",\"bairroIds\":[" + a.getId() + "," + b.getId() + "]");
        aviso("Cidade toda", -1, null, true, "");
        mvc.perform(get("/avisos").with(como(morador))).andExpect(jsonPath("$.total").value(3));
        mvc.perform(get("/avisos?bairroId=" + a.getId()).with(como(morador))).andExpect(jsonPath("$.total").value(3));
        mvc.perform(get("/avisos?bairroId=" + b.getId()).with(como(morador))).andExpect(jsonPath("$.total").value(2));
        mvc.perform(get("/avisos?bairroId=999999").with(como(morador))).andExpect(jsonPath("$.total").value(1)).andExpect(jsonPath("$.itens[0].todaCidade").value(true));
    }

    @Test
    void filtrosDeCategoriaBuscaEPaginacao() throws Exception {
        for (int i = 1; i <= 3; i++) {
            aviso("Obra numero " + i, -1, null, true, "");
        }
        mvc.perform(post("/avisos").with(admin()).contentType(JSON)
                .content("{\"titulo\":\"Coleta especial\",\"descricao\":\"texto do aviso\",\"categoria\":\"LIMPEZA_PROGRAMADA\",\"publicado\":true,\"inicio\":\"" + dia(-1) + "\"}")).andExpect(status().isCreated());
        mvc.perform(get("/avisos?categoria=LIMPEZA_PROGRAMADA").with(admin())).andExpect(jsonPath("$.total").value(1)).andExpect(jsonPath("$.itens[0].categoriaRotulo").value("Limpeza programada"));
        mvc.perform(get("/avisos?categoria=OBRAS").with(admin())).andExpect(jsonPath("$.total").value(3));
        mvc.perform(get("/avisos?busca=numero 2").with(admin())).andExpect(jsonPath("$.total").value(1));
        mvc.perform(get("/avisos?size=2&page=1").with(admin())).andExpect(jsonPath("$.itens.length()").value(2)).andExpect(jsonPath("$.totalPaginas").value(2));
    }

    @Test
    void moradorNaoVeAutorNemObraNaoPublica() throws Exception {
        Pessoa morador = novaPessoa("mor");
        Obra privada = obra("Obra interna", false);
        Obra publica = obra("Obra aberta", true);
        Long a1 = aviso("Aviso da obra interna", -1, null, true, ",\"obraId\":" + privada.getId());
        Long a2 = aviso("Aviso da obra aberta", -1, null, true, ",\"obraId\":" + publica.getId());
        mvc.perform(get("/avisos/" + a1).with(como(morador))).andExpect(jsonPath("$.obraId").doesNotExist()).andExpect(jsonPath("$.autor").doesNotExist());
        mvc.perform(get("/avisos/" + a2).with(como(morador))).andExpect(jsonPath("$.obraTitulo").value("Obra aberta")).andExpect(jsonPath("$.autor").doesNotExist());
        mvc.perform(get("/avisos/" + a1).with(admin())).andExpect(jsonPath("$.obraTitulo").value("Obra interna")).andExpect(jsonPath("$.autor").value(ADMIN_EMAIL));
    }

    @Test
    void edicaoTrocaBairrosEExclusao() throws Exception {
        Bairro a = bairro("Bairro A", true);
        Bairro b = bairro("Bairro B", true);
        Long id = aviso("Aviso editavel", -1, null, true, ",\"bairroIds\":[" + a.getId() + "]");
        mvc.perform(put("/avisos/" + id).with(admin()).contentType(JSON).content(avisoJson("Aviso editado", -1, 4, true, ",\"bairroIds\":[" + b.getId() + "]")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.titulo").value("Aviso editado")).andExpect(jsonPath("$.bairros.length()").value(1))
                .andExpect(jsonPath("$.bairros[0].nome").value("Bairro B")).andExpect(jsonPath("$.fim").value(dia(4)));
        // sem bairros = cidade toda
        mvc.perform(put("/avisos/" + id).with(admin()).contentType(JSON).content(avisoJson("Aviso editado", -1, 4, true, ""))).andExpect(jsonPath("$.todaCidade").value(true));
        mvc.perform(delete("/avisos/" + id).with(admin())).andExpect(status().isNoContent());
        mvc.perform(get("/avisos/" + id).with(admin())).andExpect(status().isNotFound());
        mvc.perform(delete("/avisos/" + id).with(admin())).andExpect(status().isNotFound());
    }

    // ---------- avisos protegem o que referenciam ----------

    @Test
    void bairroObraSecretariaEServicoEmAvisosNaoSaoExcluidos() throws Exception {
        Bairro b = bairro("Centro", true);
        Obra o = obra("Obra citada", true);
        Secretaria s = secretaria("Secretaria de Obras", true);
        Long srv = servico("Servico citado", "");
        Long av = aviso("Aviso completo", -1, null, true,
                ",\"bairroIds\":[" + b.getId() + "],\"obraId\":" + o.getId() + ",\"secretariaId\":" + s.getId() + ",\"servicoId\":" + srv);
        mvc.perform(delete("/bairros/" + b.getId()).with(admin())).andExpect(status().isBadRequest());
        mvc.perform(delete("/obras/" + o.getId()).with(admin())).andExpect(status().isBadRequest());
        mvc.perform(delete("/secretarias/" + s.getId()).with(admin())).andExpect(status().isBadRequest());
        mvc.perform(delete("/servicos-publicos/" + srv).with(admin())).andExpect(status().isBadRequest());
        // sem o aviso, tudo pode ser excluido
        mvc.perform(delete("/avisos/" + av).with(admin())).andExpect(status().isNoContent());
        mvc.perform(delete("/servicos-publicos/" + srv).with(admin())).andExpect(status().isNoContent());
        mvc.perform(delete("/obras/" + o.getId()).with(admin())).andExpect(status().isNoContent());
        mvc.perform(delete("/secretarias/" + s.getId()).with(admin())).andExpect(status().isNoContent());
        mvc.perform(delete("/bairros/" + b.getId()).with(admin())).andExpect(status().isNoContent());
    }

    // ---------- servicos publicos ----------

    @Test
    void catalogoInicialTem9ServicosEEIdempotente() throws Exception {
        assertEquals(9, seeder.aplicarCatalogo());
        assertEquals(0, seeder.aplicarCatalogo());
        assertEquals(9, servicoPublicoRepository.count());
        Pessoa morador = novaPessoa("mor");
        mvc.perform(get("/servicos-publicos").with(como(morador))).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(9));
        // nos testes so existem as 6 categorias originais: Iluminacao liga a categoria ILUMINACAO; os demais so ao grupo
        MvcResult r = mvc.perform(get("/servicos-publicos").with(como(morador))).andReturn();
        String json = r.getResponse().getContentAsString();
        assertTrue(json.contains("\"categoriaCodigo\":\"ILUMINACAO\""));
        assertTrue(json.contains("\"grupoCategoria\":\"Limpeza urbana\""));
        // o que a equipe editou nao e sobrescrito pelo seeder
        Long id = servicoPublicoRepository.findAll().get(0).getId();
        mvc.perform(patch("/servicos-publicos/" + id + "/situacao").with(admin()).contentType(JSON).content("{\"ativo\":false}")).andExpect(status().isOk());
        assertEquals(0, seeder.aplicarCatalogo());
        assertEquals(9, servicoPublicoRepository.count());
    }

    @Test
    void moradorVeSoServicosAtivosENaoGerencia() throws Exception {
        Pessoa morador = novaPessoa("mor");
        Long ativo = servico("Servico ativo", ",\"descricao\":\"Descricao\"");
        Long inativo = servico("Servico parado", "");
        mvc.perform(patch("/servicos-publicos/" + inativo + "/situacao").with(admin()).contentType(JSON).content("{\"ativo\":false}")).andExpect(status().isOk());
        mvc.perform(get("/servicos-publicos").with(como(morador))).andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].nome").value("Servico ativo"));
        mvc.perform(get("/servicos-publicos?todos=true").with(como(morador))).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/servicos-publicos?todos=true").with(admin())).andExpect(jsonPath("$.length()").value(2));
        mvc.perform(get("/servicos-publicos/" + ativo).with(como(morador))).andExpect(status().isOk());
        mvc.perform(get("/servicos-publicos/" + inativo).with(como(morador))).andExpect(status().isNotFound());
        mvc.perform(get("/servicos-publicos/" + inativo).with(admin())).andExpect(status().isOk());
        mvc.perform(post("/servicos-publicos").with(como(morador)).contentType(JSON).content("{\"nome\":\"Novo servico\"}")).andExpect(status().isForbidden());
        mvc.perform(put("/servicos-publicos/" + ativo).with(como(morador)).contentType(JSON).content("{\"nome\":\"Outro nome\"}")).andExpect(status().isForbidden());
        mvc.perform(patch("/servicos-publicos/" + ativo + "/situacao").with(como(morador)).contentType(JSON).content("{\"ativo\":false}")).andExpect(status().isForbidden());
        mvc.perform(delete("/servicos-publicos/" + ativo).with(como(morador))).andExpect(status().isForbidden());
        mvc.perform(get("/servicos-publicos")).andExpect(status().isUnauthorized());
    }

    @Test
    void validacoesDoServico() throws Exception {
        Secretaria inativa = secretaria("Secretaria Parada", false);
        servico("Coleta especial", "");
        mvc.perform(post("/servicos-publicos").with(admin()).contentType(JSON).content("{\"descricao\":\"sem nome\"}")).andExpect(status().isBadRequest());
        mvc.perform(post("/servicos-publicos").with(admin()).contentType(JSON).content("{\"nome\":\"ab\"}")).andExpect(status().isBadRequest());
        mvc.perform(post("/servicos-publicos").with(admin()).contentType(JSON).content("{\"nome\":\"coleta ESPECIAL\"}")).andExpect(status().isBadRequest());
        mvc.perform(post("/servicos-publicos").with(admin()).contentType(JSON).content("{\"nome\":\"Servico X\",\"categoriaCodigo\":\"NAO_EXISTE\"}")).andExpect(status().isBadRequest());
        mvc.perform(post("/servicos-publicos").with(admin()).contentType(JSON).content("{\"nome\":\"Servico Y\",\"secretariaId\":" + inativa.getId() + "}")).andExpect(status().isBadRequest());
        mvc.perform(post("/servicos-publicos").with(admin()).contentType(JSON).content("{\"nome\":\"Servico Z\",\"secretariaId\":999999}")).andExpect(status().isNotFound());
        mvc.perform(post("/servicos-publicos").with(admin()).contentType(JSON)
                        .content("{\"nome\":\"  Iluminacao de praca  \",\"categoriaCodigo\":\"ILUMINACAO\",\"grupoCategoria\":\"Iluminação\",\"descricao\":\"   \"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.nome").value("Iluminacao de praca")).andExpect(jsonPath("$.categoriaCodigo").value("ILUMINACAO"))
                .andExpect(jsonPath("$.categoriaNome").exists()).andExpect(jsonPath("$.descricao").doesNotExist()).andExpect(jsonPath("$.ativo").value(true));
        assertEquals(2, servicoPublicoRepository.count());
    }

    @Test
    void servicoPodeSerEditadoDesativadoEExcluido() throws Exception {
        Secretaria sec = secretaria("Secretaria de Servicos", true);
        Long a = servico("Servico A", "");
        Long b = servico("Servico B", "");
        mvc.perform(put("/servicos-publicos/" + a).with(admin()).contentType(JSON)
                        .content("{\"nome\":\"Servico A editado\",\"requisitos\":\"Ter o endereco\",\"orientacoes\":\"Aguarde\",\"secretariaId\":" + sec.getId() + "}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.requisitos").value("Ter o endereco")).andExpect(jsonPath("$.secretariaNome").value("Secretaria de Servicos"));
        mvc.perform(put("/servicos-publicos/" + a).with(admin()).contentType(JSON).content("{\"nome\":\"Servico B\"}")).andExpect(status().isBadRequest()); // nome de outro
        mvc.perform(put("/servicos-publicos/" + a).with(admin()).contentType(JSON).content("{\"nome\":\"Servico A editado\"}")).andExpect(status().isOk()); // o proprio nome
        mvc.perform(put("/servicos-publicos/999999").with(admin()).contentType(JSON).content("{\"nome\":\"Qualquer nome\"}")).andExpect(status().isNotFound());
        mvc.perform(delete("/servicos-publicos/" + b).with(admin())).andExpect(status().isNoContent());
        mvc.perform(delete("/servicos-publicos/" + b).with(admin())).andExpect(status().isNotFound());
    }
}

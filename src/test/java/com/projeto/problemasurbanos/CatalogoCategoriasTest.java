package com.projeto.problemasurbanos;

import com.projeto.problemasurbanos.entity.Categoria;
import com.projeto.problemasurbanos.service.CatalogoCategoriasSeeder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Catalogo ampliado de categorias com grupos (aplicado explicitamente aqui; nos demais testes ele fica desligado). */
class CatalogoCategoriasTest extends TesteBase {

    private static final MediaType JSON = MediaType.APPLICATION_JSON;
    private static final Set<String> ORIGINAIS =
            Set.of("BURACO", "ILUMINACAO", "SEMAFORO", "DESCARTE_IRREGULAR", "QUEDA_ARVORE", "ALAGAMENTO");

    @Autowired private CatalogoCategoriasSeeder seeder;

    // Devolve o banco de testes ao estado inicial (so as 6 originais, sem grupo): outros testes dependem disso
    @AfterEach
    void restaurarCategorias() {
        categoriaRepository.findAll().stream()
                .filter(c -> !ORIGINAIS.contains(c.getCodigo()))
                .forEach(c -> categoriaRepository.delete(c));
        categoriaRepository.findAll().forEach(c -> {
            c.setGrupo(null);
            c.setAtiva(true);
            categoriaRepository.save(c);
        });
    }

    private Categoria porCodigo(String codigo) {
        return categoriaRepository.findByCodigo(codigo).orElseThrow();
    }

    @Test
    void catalogoCriaAsCategoriasNovasEAgrupaAsOriginais() {
        long antes = categoriaRepository.count();
        int criadas = seeder.aplicarCatalogo();

        assertEquals(CatalogoCategoriasSeeder.CATALOGO.length, criadas);
        assertEquals(antes + criadas, categoriaRepository.count());
        assertEquals("Vias públicas", porCodigo("BURACO").getGrupo());
        assertEquals("Drenagem", porCodigo("ALAGAMENTO").getGrupo());

        for (String[] item : CatalogoCategoriasSeeder.CATALOGO) {
            Categoria c = categoriaRepository.findByNomeIgnoreCase(item[1]).orElseThrow();
            assertEquals(item[0], c.getGrupo(), item[1]);
            assertEquals(item[2], c.getIcone(), item[1]);
            assertTrue(c.isAtiva(), item[1]);
            assertTrue(c.getCodigo().length() <= 40, c.getCodigo());
            assertTrue(c.getIcone().matches("^[a-z0-9_]{2,40}$"), c.getIcone());
        }
        long grupos = categoriaRepository.findAll().stream().map(Categoria::getGrupo).distinct().count();
        assertEquals(12, grupos);
    }

    @Test
    void aplicarDeNovoNaoDuplicaNada() {
        seeder.aplicarCatalogo();
        long total = categoriaRepository.count();
        assertEquals(0, seeder.aplicarCatalogo());
        assertEquals(total, categoriaRepository.count());
    }

    @Test
    void naoSobrescreveAquiloQueAEquipeJaEditou() {
        seeder.aplicarCatalogo();
        Categoria poste = categoriaRepository.findByNomeIgnoreCase("Poste apagado").orElseThrow();
        poste.setAtiva(false);
        poste.setGrupo("Meu grupo");
        categoriaRepository.save(poste);

        seeder.aplicarCatalogo();

        Categoria depois = categoriaRepository.findByNomeIgnoreCase("Poste apagado").orElseThrow();
        assertFalse(depois.isAtiva());
        assertEquals("Meu grupo", depois.getGrupo());
    }

    @Test
    void apiExpoeOGrupoEEditarSemInformaloNaoOApaga() throws Exception {
        seeder.aplicarCatalogo();
        Categoria buraco = porCodigo("BURACO");
        String grupo = buraco.getGrupo();
        String url = "/categorias/" + buraco.getId();

        mvc.perform(get("/categorias").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.codigo=='BURACO')].grupo").value(grupo));

        // outras telas (ativar/desativar) enviam so nome, icone e situacao: o grupo continua
        mvc.perform(put(url).with(admin()).contentType(JSON).content("{\"nome\":\"Asfalto / Buraco\",\"icone\":\"construction\",\"ativa\":true}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.grupo").value(grupo));
        assertEquals(grupo, porCodigo("BURACO").getGrupo());

        // grupo novo e texto vazio (remove)
        mvc.perform(put(url).with(admin()).contentType(JSON).content("{\"nome\":\"Asfalto / Buraco\",\"icone\":\"construction\",\"grupo\":\"Obras\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.grupo").value("Obras"));
        mvc.perform(put(url).with(admin()).contentType(JSON).content("{\"nome\":\"Asfalto / Buraco\",\"icone\":\"construction\",\"grupo\":\"\"}"))
                .andExpect(status().isOk());
        assertNull(porCodigo("BURACO").getGrupo());
    }

    @Test
    void categoriaNovaPodeSerEspecialidadeDeUmaEquipe() throws Exception {
        seeder.aplicarCatalogo();
        String codigo = categoriaRepository.findByNomeIgnoreCase("Poste apagado").orElseThrow().getCodigo();
        mvc.perform(post("/equipes").with(admin()).contentType(JSON)
                        .content("{\"nome\":\"Iluminacao\",\"especialidades\":[\"" + codigo + "\"]}"))
                .andExpect(status().isCreated());
    }
}

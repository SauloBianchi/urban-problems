package com.projeto.problemasurbanos;

import com.projeto.problemasurbanos.dto.CategoriaRequestDTO;
import com.projeto.problemasurbanos.entity.Pessoa;
import com.projeto.problemasurbanos.entity.Prioridade;
import com.projeto.problemasurbanos.entity.Problema;
import com.projeto.problemasurbanos.entity.Solicitacao;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Camada HTTP: validacoes dos formularios, quem pode acessar o que e os endpoints novos. */
class ApiPermissoesTest extends TesteBase {

    private static final String JSON_REGISTRO = """
            {"categoria":"BURACO","localizacao":"Rua das Flores, 100","descricao":"Buraco grande na calcada","prioridade":"ALTA"}""";

    private String cadastroJson(String email, String cpf, String senha) {
        return """
                {"nome":"Maria Souza","email":"%s","cpf":"%s","telefone":"(11) 98412-7634","senha":"%s"}""".formatted(email, cpf, senha);
    }

    // ---------- cadastro e validacoes ----------

    @Test
    void semLoginAsRotasProtegidasRecebem401() throws Exception {
        mvc.perform(get("/solicitacoes/pessoa/1")).andExpect(status().isUnauthorized());
        mvc.perform(get("/notificacoes")).andExpect(status().isUnauthorized());
        mvc.perform(post("/solicitacoes/completo").contentType(MediaType.APPLICATION_JSON).content(JSON_REGISTRO))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void cadastroEPublicoGuardaEmailEmMinusculasENuncaDevolveASenha() throws Exception {
        mvc.perform(post("/pessoas").contentType(MediaType.APPLICATION_JSON)
                        .content(cadastroJson("MARIA.Souza@Teste.com", "384.912.408-11", SENHA)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("maria.souza@teste.com"))
                .andExpect(jsonPath("$.cpf").value("38491240811"))
                .andExpect(jsonPath("$.doisFatoresAtivo").value(true))
                .andExpect(jsonPath("$.senha").doesNotExist())
                .andExpect(jsonPath("$.senhaHash").doesNotExist());
    }

    @Test
    void cadastroRejeitaDadosInvalidosEDuplicados() throws Exception {
        String ok = cadastroJson("ok@teste.com", "11122233344", SENHA);
        mvc.perform(post("/pessoas").contentType(MediaType.APPLICATION_JSON).content(ok)).andExpect(status().isCreated());

        // e-mail repetido e CPF repetido
        mvc.perform(post("/pessoas").contentType(MediaType.APPLICATION_JSON)
                .content(cadastroJson("ok@teste.com", "55566677788", SENHA))).andExpect(status().isBadRequest());
        mvc.perform(post("/pessoas").contentType(MediaType.APPLICATION_JSON)
                .content(cadastroJson("outro@teste.com", "111.222.333-44", SENHA))).andExpect(status().isBadRequest());
        // CPF curto, e-mail invalido, senha curta e senha ausente
        mvc.perform(post("/pessoas").contentType(MediaType.APPLICATION_JSON)
                .content(cadastroJson("a@teste.com", "123", SENHA))).andExpect(status().isBadRequest());
        mvc.perform(post("/pessoas").contentType(MediaType.APPLICATION_JSON)
                .content(cadastroJson("sem-arroba", "22233344455", SENHA))).andExpect(status().isBadRequest());
        mvc.perform(post("/pessoas").contentType(MediaType.APPLICATION_JSON)
                .content(cadastroJson("b@teste.com", "33344455566", "1234567"))).andExpect(status().isBadRequest());
        mvc.perform(post("/pessoas").contentType(MediaType.APPLICATION_JSON)
                .content(cadastroJson("c@teste.com", "44455566677", ""))).andExpect(status().isBadRequest());
    }

    @Test
    void disponibilidadeDeEmailECpf() throws Exception {
        Pessoa p = novaPessoa("disp");
        mvc.perform(get("/auth/disponibilidade").param("campo", "email").param("valor", p.getEmail().toUpperCase()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.disponivel").value(false));
        mvc.perform(get("/auth/disponibilidade").param("campo", "cpf").param("valor", p.getCpf()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.disponivel").value(false));
        mvc.perform(get("/auth/disponibilidade").param("campo", "email").param("valor", "livre@teste.com"))
                .andExpect(jsonPath("$.disponivel").value(true));
        mvc.perform(get("/auth/disponibilidade").param("campo", "cpf").param("valor", "000.000.000-00"))
                .andExpect(jsonPath("$.disponivel").value(true));
        mvc.perform(get("/auth/disponibilidade").param("campo", "telefone").param("valor", "x"))
                .andExpect(status().isBadRequest());
    }

    // ---------- permissoes ----------

    @Test
    void municipeSoAcessaAsPropriasSolicitacoes() throws Exception {
        Pessoa a = novaPessoa("a");
        Pessoa b = novaPessoa("b");
        Solicitacao s = abrir(a, "Rua da A, 1", Prioridade.MEDIA);

        mvc.perform(get("/solicitacoes/{id}", s.getId()).with(como(a))).andExpect(status().isOk());
        mvc.perform(get("/solicitacoes/{id}", s.getId()).with(como(b))).andExpect(status().isForbidden());
        mvc.perform(get("/solicitacoes/{id}", s.getId()).with(admin())).andExpect(status().isOk());

        mvc.perform(get("/solicitacoes/{id}/atualizacoes", s.getId()).with(como(b))).andExpect(status().isForbidden());
        mvc.perform(get("/solicitacoes/pessoa/{id}", a.getId()).with(como(b))).andExpect(status().isForbidden());
        mvc.perform(get("/solicitacoes/pessoa/{id}", a.getId()).with(como(a))).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void soAdminListaTudoEAtualizaStatus() throws Exception {
        Pessoa a = novaPessoa("a2");
        Solicitacao s = abrir(a, "Rua Admin, 2", Prioridade.ALTA);
        String corpo = "{\"status\":\"EM_ANDAMENTO\",\"responsavel\":\"Equipe Norte\"}";

        mvc.perform(get("/solicitacoes").with(como(a))).andExpect(status().isForbidden());
        mvc.perform(get("/solicitacoes").with(admin())).andExpect(status().isOk());
        mvc.perform(patch("/solicitacoes/{id}/status", s.getId()).with(como(a)).contentType(MediaType.APPLICATION_JSON)
                .content(corpo)).andExpect(status().isForbidden());
        mvc.perform(patch("/solicitacoes/{id}/status", s.getId()).with(admin()).contentType(MediaType.APPLICATION_JSON)
                .content(corpo)).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("EM_ANDAMENTO"))
                .andExpect(jsonPath("$.responsavel").value("Equipe Norte"));
    }

    @Test
    void municipeNaoGerenciaPessoasNemCriaProblemaSolto() throws Exception {
        Pessoa a = novaPessoa("a3");
        Pessoa b = novaPessoa("b3");
        mvc.perform(get("/pessoas").with(como(a))).andExpect(status().isForbidden());
        mvc.perform(get("/pessoas").with(admin())).andExpect(status().isOk());
        mvc.perform(get("/pessoas/{id}", b.getId()).with(como(a))).andExpect(status().isForbidden());
        mvc.perform(get("/pessoas/{id}", a.getId()).with(como(a))).andExpect(status().isOk());
        mvc.perform(patch("/pessoas/{id}/bloqueio", b.getId()).with(como(a)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"dias\":7}")).andExpect(status().isForbidden());
        mvc.perform(patch("/pessoas/{id}/bloqueio", b.getId()).with(admin()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"dias\":7}")).andExpect(status().isOk()).andExpect(jsonPath("$.bloqueadaAte").exists());
        mvc.perform(post("/problemas").with(como(a)).contentType(MediaType.APPLICATION_JSON).content(JSON_REGISTRO))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/pessoas/{id}", b.getId()).with(como(a))).andExpect(status().isForbidden());
    }

    @Test
    void naoAbreSolicitacaoEmNomeDeOutraPessoa() throws Exception {
        Pessoa a = novaPessoa("a4");
        Pessoa b = novaPessoa("b4");
        Problema pr = problemaService.cadastrar(problema("Rua Falsa, 4", Prioridade.BAIXA));
        mvc.perform(post("/solicitacoes").with(como(a)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"problemaId\":" + pr.getId() + ",\"pessoaId\":" + b.getId() + "}"))
                .andExpect(status().isForbidden());
    }

    // ---------- registro completo ----------

    @Test
    void registroCompletoCriaProblemaESolicitacaoDeUmaVez() throws Exception {
        Pessoa a = novaPessoa("a5");
        mvc.perform(post("/solicitacoes/completo").with(como(a)).contentType(MediaType.APPLICATION_JSON).content(JSON_REGISTRO))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ABERTA"))
                .andExpect(jsonPath("$.problemaCategoria").value("BURACO"))
                .andExpect(jsonPath("$.problemaLocalizacao").value("Rua das Flores, 100"))
                .andExpect(jsonPath("$.pessoaNome").value(a.getNome()));
        org.junit.jupiter.api.Assertions.assertEquals(1, problemaRepository.count());
        org.junit.jupiter.api.Assertions.assertEquals(1, solicitacaoRepository.count());
    }

    @Test
    void registroCompletoValidaOsCampos() throws Exception {
        Pessoa a = novaPessoa("a6");
        String curta = JSON_REGISTRO.replace("Buraco grande na calcada", "curta");
        String semCategoria = JSON_REGISTRO.replace("\"BURACO\"", "\"\"");
        String inexistente = JSON_REGISTRO.replace("BURACO", "NAO_EXISTE");
        for (String corpo : new String[]{curta, semCategoria, inexistente}) {
            mvc.perform(post("/solicitacoes/completo").with(como(a)).contentType(MediaType.APPLICATION_JSON).content(corpo))
                    .andExpect(status().isBadRequest());
        }
        org.junit.jupiter.api.Assertions.assertEquals(0, problemaRepository.count());
    }

    // ---------- categorias ----------

    @Test
    void categoriasSaoPublicasParaLerESoAdminEdita() throws Exception {
        mvc.perform(get("/categorias")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(greaterThanOrEqualTo(6)))
                .andExpect(jsonPath("$[?(@.codigo=='BURACO')]").exists());

        String nova = "{\"nome\":\"Poluição Sonora\",\"icone\":\"volume_up\"}";
        mvc.perform(post("/categorias").contentType(MediaType.APPLICATION_JSON).content(nova)).andExpect(status().isUnauthorized());
        mvc.perform(post("/categorias").with(como(novaPessoa("cat"))).contentType(MediaType.APPLICATION_JSON).content(nova))
                .andExpect(status().isForbidden());
        mvc.perform(post("/categorias").with(admin()).contentType(MediaType.APPLICATION_JSON).content(nova))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigo").value(startsWith("POLUICAO_SONORA")))
                .andExpect(jsonPath("$.ativa").value(true));
        // icone invalido (nao e nome de icone)
        mvc.perform(post("/categorias").with(admin()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\":\"Teste\",\"icone\":\"<script>\"}")).andExpect(status().isBadRequest());
    }

    @Test
    void categoriaDesativadaSaiDoRegistroEEmUsoNaoPodeSerExcluida() throws Exception {
        CategoriaRequestDTO dto = new CategoriaRequestDTO();
        dto.setNome("Categoria Desligada " + System.nanoTime());
        dto.setIcone("category");
        dto.setAtiva(false);
        String codigo = categoriaService.criar(dto).codigo();

        Pessoa a = novaPessoa("a7");
        mvc.perform(post("/solicitacoes/completo").with(como(a)).contentType(MediaType.APPLICATION_JSON)
                .content(JSON_REGISTRO.replace("BURACO", codigo))).andExpect(status().isBadRequest());

        // BURACO esta em uso por uma ocorrencia: nao pode excluir
        abrir(a, "Rua Em Uso, 7", Prioridade.MEDIA);
        Long idBuraco = categoriaRepository.findByCodigo("BURACO").orElseThrow().getId();
        mvc.perform(delete("/categorias/{id}", idBuraco).with(admin())).andExpect(status().isBadRequest());
        // sem uso, exclui
        Long idLivre = categoriaRepository.findByCodigo(codigo).orElseThrow().getId();
        mvc.perform(delete("/categorias/{id}", idLivre).with(admin())).andExpect(status().isNoContent());
    }

    // ---------- comentarios, fotos, notificacoes e comunidade ----------

    @Test
    void comentariosFicamNaLinhaDoTempoESoOsInteressadosVeem() throws Exception {
        Pessoa a = novaPessoa("a8");
        Pessoa b = novaPessoa("b8");
        Solicitacao s = abrir(a, "Rua Comentario, 8", Prioridade.MEDIA);
        String corpo = "{\"texto\":\"Ja faz uma semana que esta assim\"}";

        mvc.perform(post("/solicitacoes/{id}/atualizacoes", s.getId()).with(como(b)).contentType(MediaType.APPLICATION_JSON)
                .content(corpo)).andExpect(status().isForbidden());
        mvc.perform(post("/solicitacoes/{id}/atualizacoes", s.getId()).with(como(a)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"texto\":\"   \"}")).andExpect(status().isBadRequest());
        mvc.perform(post("/solicitacoes/{id}/atualizacoes", s.getId()).with(como(a)).contentType(MediaType.APPLICATION_JSON)
                .content(corpo)).andExpect(status().isCreated()).andExpect(jsonPath("$.tipo").value("COMENTARIO"));
        mvc.perform(get("/solicitacoes/{id}/atualizacoes", s.getId()).with(admin())).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[1].texto").value("Ja faz uma semana que esta assim"))
                .andExpect(jsonPath("$[1].autor").value(a.getNome()));
    }

    @Test
    void fotosSoImagensVerdadeirasESoParaODonoOuEquipe() throws Exception {
        Pessoa a = novaPessoa("a9");
        Pessoa b = novaPessoa("b9");
        Solicitacao s = abrir(a, "Rua Foto, 9", Prioridade.MEDIA);
        byte[] png = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0, 0, 0, 0, 0};
        MockMultipartFile imagem = new MockMultipartFile("arquivo", "foto.png", "image/png", png);
        MockMultipartFile falsa = new MockMultipartFile("arquivo", "foto.png", "image/png", "isto nao e uma imagem".getBytes());

        mvc.perform(multipart("/solicitacoes/{id}/anexos", s.getId()).file(imagem).with(como(b))).andExpect(status().isForbidden());
        mvc.perform(multipart("/solicitacoes/{id}/anexos", s.getId()).file(falsa).with(como(a))).andExpect(status().isBadRequest());
        mvc.perform(multipart("/solicitacoes/{id}/anexos", s.getId()).file(imagem).with(como(a))).andExpect(status().isCreated());

        Long idAnexo = anexoRepository.findBySolicitacaoIdOrderByIdAsc(s.getId()).get(0).getId();
        mvc.perform(get("/anexos/{id}", idAnexo).with(como(a))).andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"));
        mvc.perform(get("/anexos/{id}", idAnexo).with(como(b))).andExpect(status().isForbidden());
        mvc.perform(get("/anexos/{id}", idAnexo).with(admin())).andExpect(status().isOk());
    }

    @Test
    void notificacoesSaoSoDaPropriaPessoaEPodemSerMarcadasComoLidas() throws Exception {
        Pessoa a = novaPessoa("a10");
        Pessoa b = novaPessoa("b10");
        Solicitacao s = abrir(a, "Rua Aviso, 10", Prioridade.MEDIA);
        mvc.perform(patch("/solicitacoes/{id}/status", s.getId()).with(admin()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"EM_ANDAMENTO\"}")).andExpect(status().isOk());

        mvc.perform(get("/notificacoes").with(como(a))).andExpect(status().isOk())
                .andExpect(jsonPath("$.naoLidas").value(1))
                .andExpect(jsonPath("$.itens[0].solicitacaoId").value(s.getId()));
        mvc.perform(get("/notificacoes").with(como(b))).andExpect(jsonPath("$.naoLidas").value(0))
                .andExpect(jsonPath("$.itens.length()").value(0));

        mvc.perform(post("/notificacoes/lidas").with(como(a))).andExpect(status().isOk());
        mvc.perform(get("/notificacoes").with(como(a))).andExpect(jsonPath("$.naoLidas").value(0));
    }

    @Test
    void comunidadeMostraOcorrenciasSemDadosDeQuemRegistrou() throws Exception {
        Pessoa a = novaPessoa("a11");
        Pessoa b = novaPessoa("b11");
        Solicitacao s = abrir(a, "Rua Publica, 11", Prioridade.MEDIA);

        mvc.perform(get("/comunidade").with(como(b))).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].localizacao").value("Rua Publica, 11"))
                .andExpect(jsonPath("$[0].minha").value(false))
                .andExpect(content().string(not(containsString(a.getEmail()))))
                .andExpect(content().string(not(containsString(a.getNome()))))
                .andExpect(content().string(not(containsString(a.getCpf()))));
        mvc.perform(get("/comunidade").with(como(a))).andExpect(jsonPath("$[0].minha").value(true));

        mvc.perform(post("/solicitacoes/{id}/apoio", s.getId()).with(como(a))).andExpect(status().isBadRequest());
        mvc.perform(post("/solicitacoes/{id}/apoio", s.getId()).with(como(b))).andExpect(status().isOk())
                .andExpect(jsonPath("$.apoiou").value(true)).andExpect(jsonPath("$.apoios").value(1));
    }

    @Test
    void portalPublicoMostraEstatisticasSemLogin() throws Exception {
        Pessoa a = novaPessoa("a12");
        abrir(a, "Rua Stat, 12", Prioridade.ALTA);
        mvc.perform(get("/publico/estatisticas")).andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.ABERTA").value(1))
                .andExpect(jsonPath("$.porCategoria.BURACO").value(1))
                .andExpect(jsonPath("$.percentualResolvido").value(0));
    }

    @Test
    void console_h2_e_rotas_inexistentes_nao_vazam_erro_interno() throws Exception {
        mvc.perform(get("/rota-que-nao-existe").with(como(novaPessoa("a13")))).andExpect(status().isNotFound());
        mvc.perform(get("/h2-console/").with(como(novaPessoa("b13")))).andExpect(status().isForbidden());
    }
}

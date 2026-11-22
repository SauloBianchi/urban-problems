package com.projeto.problemasurbanos;

import com.projeto.problemasurbanos.dto.PessoaRequestDTO;
import com.projeto.problemasurbanos.entity.Pessoa;
import com.projeto.problemasurbanos.entity.Prioridade;
import com.projeto.problemasurbanos.entity.Solicitacao;
import com.projeto.problemasurbanos.entity.StatusSolicitacao;
import com.projeto.problemasurbanos.security.OAuth2LoginSuccessHandler;
import com.projeto.problemasurbanos.security.Papeis;
import com.projeto.problemasurbanos.service.AnexoService;
import com.projeto.problemasurbanos.validation.CpfValidador;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Regressoes das correcoes da auditoria tecnica: inicializacao sem login social, quem vira administrador,
 * protecao de origem (CSRF), troca de senha de terceiros e RN4 sem duplicidade.
 */
class CorrecoesAuditoriaTest extends TesteBase {

    @Autowired private OAuth2LoginSuccessHandler handlerOAuth;
    @Autowired private AnexoService anexoService;
    @org.springframework.beans.factory.annotation.Value("${app.uploads}") private String pastaUploads;

    // ---------- inicializacao ----------

    // O contexto inteiro sobe aqui SEM credenciais de OAuth (ver TesteBase). Antes da correcao, o handler exigia o
    // OAuth2AuthorizedClientService, que so existe com credenciais, e a aplicacao nem iniciava.
    @Test
    void aplicacaoSobeSemCredenciaisDeLoginSocial() throws Exception {
        assertNotNull(handlerOAuth);
        mvc.perform(get("/auth/config"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.google").value(false))
                .andExpect(jsonPath("$.github").value(false));
    }

    // ---------- administradores ----------

    @Test
    void semListaDeAdminsNinguemViraAdministradorPorPadrao() {
        Pessoa primeira = novaPessoa("primeira");
        Papeis padrao = new Papeis(pessoaRepository, "", false);
        assertFalse(padrao.ehAdmin(primeira.getEmail()));
        assertTrue(padrao.administradores().isEmpty());
    }

    @Test
    void primeiroCadastroSoViraAdminSeLigadoDeProposito() {
        Pessoa primeira = novaPessoa("demo");
        Pessoa segunda = novaPessoa("outra");
        Papeis demo = new Papeis(pessoaRepository, "", true);
        assertTrue(demo.ehAdmin(primeira.getEmail()));
        assertFalse(demo.ehAdmin(segunda.getEmail()));
    }

    @Test
    void listaExplicitaDeAdminsIgnoraMaiusculasEEspacos() {
        Papeis lista = new Papeis(pessoaRepository, " Admin@Teste.com , equipe@teste.com ", false);
        assertTrue(lista.ehAdmin("ADMIN@teste.com"));
        assertTrue(lista.ehAdmin("equipe@teste.com"));
        assertFalse(lista.ehAdmin("qualquer@teste.com"));
    }

    // ---------- CSRF: escrita so do proprio site ----------

    @Test
    void escritaVindaDeOutroSiteERecusada() throws Exception {
        mvc.perform(post("/auth/logout").header("Host", "localhost:8080").header("Origin", "http://site-malicioso.example"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/auth/logout").header("Sec-Fetch-Site", "cross-site"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/auth/logout").header("Origin", "null"))
                .andExpect(status().isForbidden());
    }

    @Test
    void escritaDoProprioSiteEClientesSemNavegadorContinuamFuncionando() throws Exception {
        mvc.perform(post("/auth/logout").header("Host", "localhost:8080").header("Origin", "http://localhost:8080"))
                .andExpect(status().isOk());
        mvc.perform(post("/auth/logout").header("Sec-Fetch-Site", "same-origin"))
                .andExpect(status().isOk());
        mvc.perform(post("/auth/logout")).andExpect(status().isOk()); // sem Origin (Postman, testes)
    }

    @Test
    void leituraNaoEBloqueadaPeloFiltroDeOrigem() throws Exception {
        mvc.perform(get("/auth/config").header("Origin", "http://site-malicioso.example"))
                .andExpect(status().isOk());
    }

    // ---------- troca de senha ----------

    @Test
    void equipeNaoDefineASenhaDeOutraPessoa() throws Exception {
        PessoaRequestDTO dto = new PessoaRequestDTO();
        dto.setNome("Alvo da Troca");
        dto.setEmail("alvo.troca@teste.com");
        dto.setCpf("52998224725");
        dto.setTelefone("(11) 98412-7634");
        dto.setSenha(SENHA);
        Pessoa alvo = pessoaService.cadastrar(dto);

        String corpo = """
                {"nome":"Alvo da Troca","email":"alvo.troca@teste.com","cpf":"52998224725","telefone":"(11) 98412-7634","senha":"Outra#Senha123"}""";
        mvc.perform(put("/pessoas/" + alvo.getId()).with(admin()).contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isForbidden());
    }

    // ---------- RN4 sem duplicidade ----------

    @Test
    void rn4_rodarDuasVezesGeraUmUnicoHistoricoEUmUnicoAviso() {
        Pessoa p = novaPessoa("dup");
        Solicitacao s = abrir(p, "Rua Duplicada, 7", Prioridade.ALTA);
        Solicitacao vencida = solicitacaoRepository.findById(s.getId()).orElseThrow();
        vencida.setPrazo(LocalDate.now().minusDays(1));
        solicitacaoRepository.save(vencida);

        solicitacaoService.atualizarSolicitacoesAtrasadas();
        solicitacaoService.atualizarSolicitacoesAtrasadas(); // segunda execucao (ex.: consulta logo depois do agendador)

        assertEquals(StatusSolicitacao.ATRASADA, solicitacaoRepository.findById(s.getId()).orElseThrow().getStatus());
        // abertura + UMA mudanca para ATRASADA
        assertEquals(2, atualizacaoRepository.findBySolicitacaoIdOrderByDataAscIdAsc(s.getId()).size());
        assertEquals(1, notificacaoRepository.countByPessoaIdAndLidaFalse(p.getId()));
    }

    // ---------- CPF com digitos verificadores ----------

    @Test
    void cpfValidaOsDigitosVerificadores() {
        assertTrue(CpfValidador.valido("52998224725"));
        assertTrue(CpfValidador.valido("111.444.777-35"));
        assertFalse(CpfValidador.valido("11122233344"));   // formato certo, digitos errados
        assertFalse(CpfValidador.valido("111.111.111-11")); // sequencia repetida
        assertFalse(CpfValidador.valido("123"));
        assertFalse(CpfValidador.valido(null));
    }

    @Test
    void cadastroPelaApiRecusaCpfInvalidoEAceitaCpfValido() throws Exception {
        String corpo = """
                {"nome":"Maria Souza","email":"%s","cpf":"%s","telefone":"(11) 98412-7634","senha":"%s"}""";
        mvc.perform(post("/pessoas").contentType(MediaType.APPLICATION_JSON)
                        .content(corpo.formatted("cpf.ruim@teste.com", "11122233344", SENHA)))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/pessoas").contentType(MediaType.APPLICATION_JSON)
                        .content(corpo.formatted("cpf.bom@teste.com", "111.444.777-35", SENHA)))
                .andExpect(status().isCreated());
    }

    // ---------- senha atual para trocar a senha ----------

    private Pessoa pessoaComSenha() {
        PessoaRequestDTO dto = new PessoaRequestDTO();
        dto.setNome("Maria da Troca");
        dto.setEmail("troca.senha@teste.com");
        dto.setCpf("52998224725");
        dto.setTelefone("(11) 98412-7634");
        dto.setSenha(SENHA);
        return pessoaService.cadastrar(dto);
    }

    private String corpoPerfil(Pessoa p, String extra) {
        return """
                {"nome":"%s","email":"%s","cpf":"52998224725","telefone":"(11) 98412-7634","senha":"Outra#Senha123"%s}"""
                .formatted(p.getNome(), p.getEmail(), extra);
    }

    @Test
    void trocarASenhaExigeASenhaAtualCorreta() throws Exception {
        Pessoa p = pessoaComSenha();
        // sem a senha atual e com a senha atual errada: recusado
        mvc.perform(put("/pessoas/" + p.getId()).with(como(p)).contentType(MediaType.APPLICATION_JSON).content(corpoPerfil(p, "")))
                .andExpect(status().isBadRequest());
        mvc.perform(put("/pessoas/" + p.getId()).with(como(p)).contentType(MediaType.APPLICATION_JSON)
                        .content(corpoPerfil(p, ",\"senhaAtual\":\"Errada#123456\"")))
                .andExpect(status().isBadRequest());
        // com a senha atual correta: troca
        mvc.perform(put("/pessoas/" + p.getId()).with(como(p)).contentType(MediaType.APPLICATION_JSON)
                        .content(corpoPerfil(p, ",\"senhaAtual\":\"" + SENHA + "\"")))
                .andExpect(status().isOk());
    }

    // ---------- concorrencia otimista ----------

    @Test
    void duasEdicoesSimultaneasNaoSeSobrescrevemEmSilencio() {
        Pessoa p = novaPessoa("conc");
        Solicitacao s = abrir(p, "Rua Concorrente, 1", Prioridade.MEDIA);
        Solicitacao a = solicitacaoRepository.findById(s.getId()).orElseThrow();
        Solicitacao b = solicitacaoRepository.findById(s.getId()).orElseThrow();

        a.setResponsavel("Equipe A");
        solicitacaoRepository.save(a);

        b.setResponsavel("Equipe B"); // b foi lido antes da gravacao de a: esta desatualizado
        org.junit.jupiter.api.Assertions.assertThrows(org.springframework.dao.OptimisticLockingFailureException.class,
                () -> solicitacaoRepository.save(b));
        assertEquals("Equipe A", solicitacaoRepository.findById(s.getId()).orElseThrow().getResponsavel());
    }

    // ---------- arquivos orfaos ----------

    @Test
    void limpezaRemoveSoArquivosSemRegistroEComMaisDeUmDia() throws Exception {
        java.nio.file.Path pasta = java.nio.file.Path.of(pastaUploads).toAbsolutePath().normalize();
        java.nio.file.Files.createDirectories(pasta);
        java.nio.file.Path velho = pasta.resolve("orfao-velho-" + java.util.UUID.randomUUID() + ".jpg");
        java.nio.file.Path recente = pasta.resolve("orfao-recente-" + java.util.UUID.randomUUID() + ".jpg");
        java.nio.file.Files.writeString(velho, "x");
        java.nio.file.Files.writeString(recente, "x");
        java.nio.file.Files.setLastModifiedTime(velho,
                java.nio.file.attribute.FileTime.from(java.time.Instant.now().minus(java.time.Duration.ofHours(30))));
        try {
            anexoService.limparArquivosOrfaos();
            assertFalse(java.nio.file.Files.exists(velho), "orfao antigo deveria ter sido removido");
            assertTrue(java.nio.file.Files.exists(recente), "orfao recente nao pode ser removido (pode estar sendo concluido)");
        } finally {
            java.nio.file.Files.deleteIfExists(velho);
            java.nio.file.Files.deleteIfExists(recente);
        }
    }
}

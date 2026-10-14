package com.projeto.problemasurbanos;

import com.projeto.problemasurbanos.entity.Pessoa;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Login por senha, verificacao em duas etapas por e-mail, bloqueio por tentativas e gerenciamento do 2FA. */
class AutenticacaoTest extends TesteBase {

    private ResultActions login(MockHttpSession sessao, String email, String senha) throws Exception {
        return mvc.perform(post("/auth/login").session(sessao).contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"senha\":\"" + senha + "\"}"));
    }

    private ResultActions verificar(MockHttpSession sessao, String codigo) throws Exception {
        return mvc.perform(post("/auth/2fa/verify").session(sessao).contentType(MediaType.APPLICATION_JSON)
                .content("{\"codigo\":\"" + codigo + "\"}"));
    }

    private String codigoErrado() {
        return "000000".equals(captura.ultimoCodigo) ? "111111" : "000000";
    }

    @Test
    void contaNovaNasceComDoisFatoresLigado() {
        assertTrue(novaPessoa("padrao").isDoisFatoresAtivo());
    }

    @Test
    void senhaErradaOuEmailInexistenteRecebemAMesmaResposta401() throws Exception {
        Pessoa p = novaPessoa("erro");
        login(new MockHttpSession(), p.getEmail(), "senha-errada").andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensagem").value("E-mail ou senha invalidos."));
        login(new MockHttpSession(), "naoexiste@teste.com", "qualquer-senha").andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensagem").value("E-mail ou senha invalidos."));
    }

    @Test
    void loginComDoisFatoresExigeOCodigoRecebidoPorEmail() throws Exception {
        Pessoa p = novaPessoa("fluxo2fa");
        MockHttpSession sessao = new MockHttpSession();

        login(sessao, p.getEmail().toUpperCase(), SENHA) // e-mail em maiusculas tambem entra
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.requer2fa").value(true))
                .andExpect(jsonPath("$.emailMascarado").value(containsString("***@")));
        assertNotNull(captura.ultimoCodigo);
        assertTrue(captura.ultimoCodigo.matches("\\d{6}"));

        // so a senha nao basta
        mvc.perform(get("/auth/me").session(sessao)).andExpect(status().isUnauthorized());
        verificar(sessao, codigoErrado()).andExpect(status().isUnauthorized());

        verificar(sessao, captura.ultimoCodigo).andExpect(status().isOk())
                .andExpect(jsonPath("$.pessoa.email").value(p.getEmail()))
                .andExpect(jsonPath("$.pessoa.admin").value(false));
        mvc.perform(get("/auth/me").session(sessao)).andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(p.getEmail()));
    }

    @Test
    void codigoVaiAoEmailSoUmaVezEnaoServeDeNovo() throws Exception {
        Pessoa p = novaPessoa("usounico");
        MockHttpSession primeira = new MockHttpSession();
        login(primeira, p.getEmail(), SENHA).andExpect(status().isOk());
        String codigo = captura.ultimoCodigo;
        verificar(primeira, codigo).andExpect(status().isOk());

        // reutilizar o mesmo codigo na mesma sessao ja nao funciona (o desafio foi consumido)
        verificar(primeira, codigo).andExpect(status().isUnauthorized());
    }

    @Test
    void verificarSemTerFeitoLoginRecebe401() throws Exception {
        verificar(new MockHttpSession(), "123456").andExpect(status().isUnauthorized());
    }

    @Test
    void cincoSenhasErradasBloqueiamAteComASenhaCerta() throws Exception {
        Pessoa p = novaPessoa("bloqueada");
        for (int i = 0; i < 5; i++) {
            login(new MockHttpSession(), p.getEmail(), "errada-" + i).andExpect(status().isUnauthorized());
        }
        login(new MockHttpSession(), p.getEmail(), SENHA).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensagem").value(containsString("Muitas tentativas")));
    }

    @Test
    void desativarOsDoisFatoresExigeASenhaEDepoisOLoginEntraDireto() throws Exception {
        Pessoa p = novaPessoa("desativa");

        mvc.perform(post("/auth/2fa/desativar").with(como(p)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"senha\":\"senha-errada\"}")).andExpect(status().isBadRequest());
        mvc.perform(post("/auth/2fa/desativar").with(como(p)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"senha\":\"" + SENHA + "\"}")).andExpect(status().isOk())
                .andExpect(jsonPath("$.doisFatoresAtivo").value(false));

        MockHttpSession sessao = new MockHttpSession();
        login(sessao, p.getEmail(), SENHA).andExpect(status().isOk())
                .andExpect(jsonPath("$.requer2fa").value(false));
        mvc.perform(get("/auth/me").session(sessao)).andExpect(status().isOk());
    }

    @Test
    void reativarOsDoisFatoresPedeUmCodigoEnviadoPorEmail() throws Exception {
        Pessoa p = novaPessoa("reativa");
        mvc.perform(post("/auth/2fa/desativar").with(como(p)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"senha\":\"" + SENHA + "\"}")).andExpect(status().isOk());

        MockHttpSession sessao = new MockHttpSession(); // o codigo pendente fica guardado na sessao
        mvc.perform(post("/auth/2fa/ativar/enviar").session(sessao).with(como(p))).andExpect(status().isOk())
                .andExpect(jsonPath("$.emailEnviado").value(true));
        String codigo = captura.ultimoCodigo;

        mvc.perform(post("/auth/2fa/ativar").session(sessao).with(como(p)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"codigo\":\"" + codigoErrado() + "\"}")).andExpect(status().isBadRequest());
        mvc.perform(post("/auth/2fa/ativar").session(sessao).with(como(p)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"codigo\":\"" + codigo + "\"}")).andExpect(status().isOk())
                .andExpect(jsonPath("$.doisFatoresAtivo").value(true));
        assertTrue(pessoaRepository.findById(p.getId()).orElseThrow().isDoisFatoresAtivo());
    }

    @Test
    void logoutEncerraASessao() throws Exception {
        Pessoa p = novaPessoa("logout");
        MockHttpSession sessao = new MockHttpSession();
        mvc.perform(post("/auth/2fa/desativar").with(como(p)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"senha\":\"" + SENHA + "\"}")).andExpect(status().isOk());
        login(sessao, p.getEmail(), SENHA).andExpect(status().isOk());
        mvc.perform(get("/auth/me").session(sessao)).andExpect(status().isOk());

        mvc.perform(post("/auth/logout").session(sessao)).andExpect(status().isOk());
        assertTrue(sessao.isInvalid());
    }
}

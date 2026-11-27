package com.projeto.problemasurbanos;

import com.projeto.problemasurbanos.entity.Pessoa;
import com.projeto.problemasurbanos.entity.Prioridade;
import com.projeto.problemasurbanos.entity.Solicitacao;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Rotas "da entidade base para a central" (como GET /usuarios/{id}/emprestimos do enunciado) e as regras de
 * atualizacao de Pessoa, que ficam no Service (nao no controller).
 */
class RotasAninhadasTest extends TesteBase {

    @Test
    void solicitacoesDaPessoa_donoVe_outroNaoVe_equipeVe() throws Exception {
        Pessoa a = novaPessoa("aninhada-a");
        Pessoa b = novaPessoa("aninhada-b");
        abrir(a, "Rua Aninhada A, 1", Prioridade.MEDIA);

        mvc.perform(get("/pessoas/{id}/solicitacoes", a.getId()).with(como(a)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/pessoas/{id}/solicitacoes", a.getId()).with(admin())).andExpect(status().isOk());
        mvc.perform(get("/pessoas/{id}/solicitacoes", a.getId()).with(como(b))).andExpect(status().isForbidden());
        mvc.perform(get("/pessoas/{id}/solicitacoes", a.getId())).andExpect(status().isUnauthorized());
        mvc.perform(get("/pessoas/{id}/solicitacoes", 999999).with(admin())).andExpect(status().isNotFound());
    }

    @Test
    void solicitacoesDoProblema_soEquipe_e404SeNaoExiste() throws Exception {
        Pessoa a = novaPessoa("aninhada-c");
        Solicitacao s = abrir(a, "Rua Aninhada C, 2", Prioridade.ALTA);
        Long problemaId = s.getProblema().getId();

        mvc.perform(get("/problemas/{id}/solicitacoes", problemaId).with(admin()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/problemas/{id}/solicitacoes", problemaId).with(como(a))).andExpect(status().isForbidden());
        mvc.perform(get("/problemas/{id}/solicitacoes", problemaId)).andExpect(status().isUnauthorized());
        mvc.perform(get("/problemas/{id}/solicitacoes", 999999).with(admin())).andExpect(status().isNotFound());
    }

    @Test
    void atualizarPessoa_emailNaoMuda_eSenhaSoPelaPropria() throws Exception {
        Pessoa a = novaPessoa("aninhada-d");
        // O DTO exige nome, cpf (com digitos verificadores validos) e telefone. O CPF do novaPessoa() e ficticio e seria
        // recusado pela validacao (400) antes de a regra do Service rodar; por isso o teste envia um CPF valido.
        String dados = "\"nome\":\"Nome Novo\",\"cpf\":\"52998224725\",\"telefone\":\"" + a.getTelefone() + "\"";

        // trocar o e-mail da conta: regra do Service, 400 com a mensagem da regra
        String trocaEmail = "{" + dados + ",\"email\":\"outro-email@exemplo.com\"}";
        mvc.perform(put("/pessoas/{id}", a.getId()).with(como(a)).contentType(MediaType.APPLICATION_JSON).content(trocaEmail))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value(containsString("e-mail")));

        // a equipe nao pode trocar a senha de outra pessoa: 403
        String trocaSenha = "{" + dados + ",\"email\":\"" + a.getEmail() + "\",\"senha\":\"Senha#12345\"}";
        mvc.perform(put("/pessoas/{id}", a.getId()).with(admin()).contentType(MediaType.APPLICATION_JSON).content(trocaSenha))
                .andExpect(status().isForbidden());
    }
}

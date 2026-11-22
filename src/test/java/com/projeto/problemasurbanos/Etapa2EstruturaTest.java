package com.projeto.problemasurbanos;

import com.projeto.problemasurbanos.dto.AtribuicaoRequestDTO;
import com.projeto.problemasurbanos.dto.EquipeRequestDTO;
import com.projeto.problemasurbanos.dto.FuncionarioAtualizacaoDTO;
import com.projeto.problemasurbanos.dto.FuncionarioRequestDTO;
import com.projeto.problemasurbanos.dto.PessoaRequestDTO;
import com.projeto.problemasurbanos.dto.PreferenciaNotificacaoDTO;
import com.projeto.problemasurbanos.entity.Equipe;
import com.projeto.problemasurbanos.entity.Funcionario;
import com.projeto.problemasurbanos.entity.Pessoa;
import com.projeto.problemasurbanos.entity.Prioridade;
import com.projeto.problemasurbanos.entity.Solicitacao;
import com.projeto.problemasurbanos.entity.StatusSolicitacao;
import com.projeto.problemasurbanos.exception.BusinessException;
import com.projeto.problemasurbanos.security.Papeis;
import com.projeto.problemasurbanos.service.AtribuicaoService;
import com.projeto.problemasurbanos.service.EquipeService;
import com.projeto.problemasurbanos.service.FuncionarioService;
import com.projeto.problemasurbanos.service.PreferenciaNotificacaoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Etapa 2: equipes, funcionarios, encaminhamento, avaliacoes e preferencias de notificacao (estrutura, permissoes e regras). */
class Etapa2EstruturaTest extends TesteBase {

    private static final MediaType JSON = MediaType.APPLICATION_JSON;

    @Autowired private EquipeService equipeService;
    @Autowired private FuncionarioService funcionarioService;
    @Autowired private AtribuicaoService atribuicaoService;
    @Autowired private PreferenciaNotificacaoService preferenciaService;
    @Autowired private Papeis papeis;

    // ---------- fabricas ----------

    private Equipe novaEquipe(String nome) {
        EquipeRequestDTO dto = new EquipeRequestDTO();
        dto.setNome(nome);
        dto.setEspecialidades(new LinkedHashSet<>(List.of("BURACO")));
        return equipeRepository.findById(equipeService.criar(dto).getId()).orElseThrow();
    }

    private Funcionario vincular(Pessoa pessoa, Equipe equipe) {
        FuncionarioRequestDTO dto = new FuncionarioRequestDTO();
        dto.setEmailPessoa(pessoa.getEmail());
        dto.setEquipeId(equipe.getId());
        dto.setCargo("Tecnico");
        return funcionarioRepository.findById(funcionarioService.vincular(dto).getId()).orElseThrow();
    }

    private AtribuicaoRequestDTO atribuicao(Equipe equipe) {
        AtribuicaoRequestDTO dto = new AtribuicaoRequestDTO();
        dto.setEquipeId(equipe.getId());
        return dto;
    }

    private RequestPostProcessor comoFuncionario(String email) {
        return SecurityMockMvcRequestPostProcessors.user(email).roles("USER", "FUNCIONARIO");
    }

    private void encerrar(Solicitacao s) {
        Solicitacao atual = solicitacaoRepository.findById(s.getId()).orElseThrow();
        atual.setStatus(StatusSolicitacao.ENCERRADA);
        solicitacaoRepository.save(atual);
    }

    private boolean temPapel(String email, String papel) {
        return papeis.autoridadesDe(email).stream().map(GrantedAuthority::getAuthority).anyMatch(papel::equals);
    }

    // ---------- equipes ----------

    @Test
    void equipesSaoSoDaAdministracao() throws Exception {
        String corpo = "{\"nome\":\"Iluminacao Publica\",\"descricao\":\"Postes e lampadas\",\"especialidades\":[\"BURACO\"]}";
        mvc.perform(post("/equipes").with(admin()).contentType(JSON).content(corpo))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nome").value("Iluminacao Publica"))
                .andExpect(jsonPath("$.ativa").value(true));
        mvc.perform(post("/equipes").with(admin()).contentType(JSON).content(corpo)) // nome repetido
                .andExpect(status().isBadRequest());

        Pessoa cidadao = novaPessoa("cid");
        mvc.perform(post("/equipes").with(como(cidadao)).contentType(JSON).content(corpo)).andExpect(status().isForbidden());
        mvc.perform(get("/equipes").with(como(cidadao))).andExpect(status().isForbidden());
        mvc.perform(get("/equipes").with(admin())).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void especialidadeDeveSerUmaCategoriaExistente() throws Exception {
        String corpo = "{\"nome\":\"Equipe X\",\"especialidades\":[\"NAO_EXISTE\"]}";
        mvc.perform(post("/equipes").with(admin()).contentType(JSON).content(corpo)).andExpect(status().isBadRequest());
    }

    @Test
    void naoDesativaEquipeComSolicitacaoEmAberto() {
        Pessoa cidadao = novaPessoa("cid");
        Equipe equipe = novaEquipe("Pavimentacao");
        Solicitacao s = abrir(cidadao, "Rua B, 2", Prioridade.MEDIA);
        atribuicaoService.atribuir(s.getId(), atribuicao(equipe), "admin@teste.com");

        assertThrows(BusinessException.class, () -> equipeService.alterarSituacao(equipe.getId(), false));

        encerrar(s);
        assertFalse(equipeService.alterarSituacao(equipe.getId(), false).isAtiva());
    }

    // ---------- funcionarios e permissoes ----------

    @Test
    void vinculoConcedeSoOPapelFuncionarioEPodeSerDesativado() throws Exception {
        Pessoa pessoa = novaPessoa("func");
        Equipe equipe = novaEquipe("Limpeza Urbana");
        assertFalse(temPapel(pessoa.getEmail(), "ROLE_FUNCIONARIO"));

        String corpo = "{\"emailPessoa\":\"" + pessoa.getEmail() + "\",\"equipeId\":" + equipe.getId() + ",\"cargo\":\"Tecnico\"}";
        mvc.perform(post("/funcionarios").with(admin()).contentType(JSON).content(corpo))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.equipeNome").value("Limpeza Urbana"));
        mvc.perform(post("/funcionarios").with(admin()).contentType(JSON).content(corpo)) // ja vinculado
                .andExpect(status().isBadRequest());
        mvc.perform(post("/funcionarios").with(como(pessoa)).contentType(JSON).content(corpo)).andExpect(status().isForbidden());

        assertTrue(temPapel(pessoa.getEmail(), "ROLE_FUNCIONARIO"));
        assertFalse(temPapel(pessoa.getEmail(), "ROLE_ADMIN")); // funcionario nao e administrador

        Funcionario f = funcionarioRepository.findByPessoaId(pessoa.getId()).orElseThrow();
        FuncionarioAtualizacaoDTO desativar = new FuncionarioAtualizacaoDTO();
        desativar.setAtivo(false);
        funcionarioService.atualizar(f.getId(), desativar);
        assertFalse(temPapel(pessoa.getEmail(), "ROLE_FUNCIONARIO"));
    }

    @Test
    void administradorNaoPrecisaSerVinculadoAUmaEquipe() {
        PessoaRequestDTO dto = new PessoaRequestDTO();
        dto.setNome("Admin Teste");
        dto.setEmail(ADMIN_EMAIL);
        dto.setCpf("52998224725");
        dto.setTelefone("(11) 98412-7634");
        dto.setSenha(SENHA);
        Pessoa admin = pessoaService.cadastrar(dto);
        Equipe equipe = novaEquipe("Arborizacao");
        assertThrows(BusinessException.class, () -> vincular(admin, equipe));
    }

    @Test
    void funcionarioVeSoAsSolicitacoesDaPropriaEquipe() throws Exception {
        Pessoa cidadao = novaPessoa("cid");
        Pessoa funcionario = novaPessoa("func");
        Pessoa semVinculo = novaPessoa("sem");
        Equipe equipe = novaEquipe("Saneamento");
        vincular(funcionario, equipe);
        Solicitacao daEquipe = abrir(cidadao, "Rua C, 3", Prioridade.ALTA);
        abrir(cidadao, "Rua D, 4", Prioridade.BAIXA); // sem equipe
        atribuicaoService.atribuir(daEquipe.getId(), atribuicao(equipe), "admin@teste.com");

        mvc.perform(get("/equipes/minha/solicitacoes").with(comoFuncionario(funcionario.getEmail())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(daEquipe.getId()));
        // papel de funcionario na sessao, mas sem vinculo ativo no banco: recusado
        mvc.perform(get("/equipes/minha/solicitacoes").with(comoFuncionario(semVinculo.getEmail())))
                .andExpect(status().isForbidden());
        mvc.perform(get("/equipes/minha/solicitacoes").with(como(cidadao))).andExpect(status().isForbidden());
        // funcionario nao acessa a administracao de equipes
        mvc.perform(get("/equipes").with(comoFuncionario(funcionario.getEmail()))).andExpect(status().isForbidden());
    }

    // ---------- encaminhamento ----------

    @Test
    void encaminharRegistraHistoricoEAvisaOCidadaoSemMudarOStatus() throws Exception {
        Pessoa cidadao = novaPessoa("cid");
        Solicitacao s = abrir(cidadao, "Rua A, 1", Prioridade.MEDIA);
        Equipe equipe = novaEquipe("Saneamento");
        long avisosAntes = notificacaoRepository.countByPessoaIdAndLidaFalse(cidadao.getId());
        String previsao = LocalDate.now().plusDays(3).toString();
        String corpo = "{\"equipeId\":" + equipe.getId() + ",\"previsaoAtendimento\":\"" + previsao + "\",\"observacao\":\"Vistoria agendada\"}";

        mvc.perform(patch("/solicitacoes/" + s.getId() + "/equipe").with(como(cidadao)).contentType(JSON).content(corpo))
                .andExpect(status().isForbidden());
        mvc.perform(patch("/solicitacoes/" + s.getId() + "/equipe").with(admin()).contentType(JSON).content(corpo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.equipeNome").value("Saneamento"))
                .andExpect(jsonPath("$.status").value("ABERTA"))
                .andExpect(jsonPath("$.previsaoAtendimento").value(previsao));

        assertEquals(avisosAntes + 1, notificacaoRepository.countByPessoaIdAndLidaFalse(cidadao.getId()));
        assertTrue(atualizacaoRepository.findBySolicitacaoIdOrderByDataAscIdAsc(s.getId()).stream()
                .anyMatch(a -> a.getTexto().contains("Encaminhada para Saneamento")));
    }

    @Test
    void regrasDoEncaminhamento() {
        Pessoa cidadao = novaPessoa("cid");
        Pessoa funcionario = novaPessoa("func");
        Equipe equipe = novaEquipe("Pavimentacao");
        Equipe outra = novaEquipe("Arborizacao");
        Funcionario deOutra = vincular(funcionario, outra);
        Solicitacao s = abrir(cidadao, "Rua E, 5", Prioridade.MEDIA);

        // funcionario precisa ser da equipe escolhida
        AtribuicaoRequestDTO comFuncionario = atribuicao(equipe);
        comFuncionario.setFuncionarioId(deOutra.getId());
        assertThrows(BusinessException.class, () -> atribuicaoService.atribuir(s.getId(), comFuncionario, "admin@teste.com"));

        // previsao nao pode estar no passado
        AtribuicaoRequestDTO passada = atribuicao(equipe);
        passada.setPrevisaoAtendimento(LocalDate.now().minusDays(1));
        assertThrows(BusinessException.class, () -> atribuicaoService.atribuir(s.getId(), passada, "admin@teste.com"));

        // equipe desativada
        equipeService.alterarSituacao(equipe.getId(), false);
        assertThrows(BusinessException.class, () -> atribuicaoService.atribuir(s.getId(), atribuicao(equipe), "admin@teste.com"));

        // solicitacao encerrada
        encerrar(s);
        assertThrows(BusinessException.class, () -> atribuicaoService.atribuir(s.getId(), atribuicao(outra), "admin@teste.com"));
    }

    // ---------- avaliacao ----------

    @Test
    void avaliacaoSoDoDonoSoDepoisDeEncerradaEUmaVez() throws Exception {
        Pessoa dono = novaPessoa("dono");
        Pessoa outro = novaPessoa("outro");
        Solicitacao s = abrir(dono, "Rua F, 6", Prioridade.MEDIA);
        String url = "/solicitacoes/" + s.getId() + "/avaliacao";
        String nota5 = "{\"nota\":5,\"comentario\":\"Atendimento rapido\"}";

        mvc.perform(post(url).with(como(dono)).contentType(JSON).content(nota5)).andExpect(status().isBadRequest()); // ainda nao encerrada
        encerrar(s);

        mvc.perform(get(url).with(como(dono))).andExpect(status().isNoContent()); // ainda sem avaliacao
        mvc.perform(post(url).with(como(outro)).contentType(JSON).content(nota5)).andExpect(status().isForbidden());
        mvc.perform(post(url).with(como(dono)).contentType(JSON).content("{\"nota\":6}")).andExpect(status().isBadRequest());
        mvc.perform(post(url).with(como(dono)).contentType(JSON).content("{\"nota\":0}")).andExpect(status().isBadRequest());
        mvc.perform(post(url).with(como(dono)).contentType(JSON).content(nota5))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.nota").value(5));
        mvc.perform(post(url).with(como(dono)).contentType(JSON).content(nota5)).andExpect(status().isBadRequest()); // duplicada

        mvc.perform(get(url).with(como(dono))).andExpect(status().isOk()).andExpect(jsonPath("$.nota").value(5));
        mvc.perform(get(url).with(como(outro))).andExpect(status().isForbidden());

        mvc.perform(get("/avaliacoes/resumo").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.media").value(5.0))
                .andExpect(jsonPath("$.porNota['5']").value(1))
                .andExpect(jsonPath("$.porNota['1']").value(0));
        mvc.perform(get("/avaliacoes/resumo").with(como(dono))).andExpect(status().isForbidden());
    }

    // ---------- preferencias de notificacao ----------

    @Test
    void preferenciasTemPadraoEExigemPontoParaAvisoDeProximidade() throws Exception {
        Pessoa p = novaPessoa("pref");
        mvc.perform(get("/notificacoes/preferencias").with(como(p)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusAtualizado").value(true))
                .andExpect(jsonPath("$.ocorrenciaProxima").value(false));
        assertEquals(0, preferenciaRepository.count()); // consultar nao grava nada

        String semPonto = "{\"statusAtualizado\":true,\"equipeAtribuida\":true,\"observacaoPublica\":true,\"concluida\":true,"
                + "\"ocorrenciaProxima\":true,\"raioKm\":2.0,\"porEmail\":false}";
        mvc.perform(put("/notificacoes/preferencias").with(como(p)).contentType(JSON).content(semPonto)).andExpect(status().isBadRequest());

        String completo = "{\"statusAtualizado\":false,\"equipeAtribuida\":true,\"observacaoPublica\":true,\"concluida\":true,"
                + "\"ocorrenciaProxima\":true,\"raioKm\":2.5,\"latitudeBase\":-23.55,\"longitudeBase\":-46.63,\"porEmail\":false}";
        mvc.perform(put("/notificacoes/preferencias").with(como(p)).contentType(JSON).content(completo)).andExpect(status().isOk());
        mvc.perform(get("/notificacoes/preferencias").with(como(p)))
                .andExpect(jsonPath("$.statusAtualizado").value(false))
                .andExpect(jsonPath("$.raioKm").value(2.5));
    }

    @Test
    void excluirPessoaTambemRemoveVinculoEPreferencias() {
        Pessoa p = novaPessoa("saida");
        vincular(p, novaEquipe("Manutencao"));
        preferenciaService.atualizar(p.getEmail(), new PreferenciaNotificacaoDTO());
        assertEquals(1, funcionarioRepository.count());
        assertEquals(1, preferenciaRepository.count());

        pessoaService.excluir(p.getId());

        assertEquals(0, funcionarioRepository.count());
        assertEquals(0, preferenciaRepository.count());
    }
}

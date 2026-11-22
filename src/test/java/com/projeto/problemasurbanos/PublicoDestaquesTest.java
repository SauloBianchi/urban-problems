package com.projeto.problemasurbanos;

import com.projeto.problemasurbanos.entity.Bairro;
import com.projeto.problemasurbanos.entity.Obra;
import com.projeto.problemasurbanos.entity.Pessoa;
import com.projeto.problemasurbanos.entity.Prioridade;
import com.projeto.problemasurbanos.entity.Problema;
import com.projeto.problemasurbanos.entity.Solicitacao;
import com.projeto.problemasurbanos.entity.StatusObra;
import com.projeto.problemasurbanos.entity.StatusSolicitacao;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Pagina inicial publica: indicadores e destaques anonimos, abertos a qualquer visitante. */
class PublicoDestaquesTest extends TesteBase {

    private static final MediaType JSON = MediaType.APPLICATION_JSON;

    private Bairro bairro(String nome) {
        Bairro b = new Bairro();
        b.setNome(nome);
        return bairroRepository.save(b);
    }

    private Solicitacao ocorrencia(Pessoa p, String local, Bairro b) {
        Solicitacao s = abrir(p, local, Prioridade.MEDIA);
        if (b != null) {
            Problema pr = s.getProblema();
            pr.setBairroOficial(b);
            problemaRepository.save(pr);
        }
        return s;
    }

    private void encerrar(Solicitacao s, LocalDateTime abertura, LocalDateTime conclusao) {
        Solicitacao x = solicitacaoRepository.findById(s.getId()).orElseThrow();
        x.setDataAbertura(abertura);
        x.setStatus(StatusSolicitacao.ENCERRADA);
        x.setConcluidoEm(conclusao);
        solicitacaoRepository.save(x);
    }

    private void apoiar(Solicitacao s, Pessoa quem) throws Exception {
        mvc.perform(post("/solicitacoes/" + s.getId() + "/apoio").with(como(quem))).andExpect(status().isOk());
    }

    @Test
    void qualquerVisitanteVeOsDestaques() throws Exception {
        mvc.perform(get("/publico/destaques")).andExpect(status().isOk())
                .andExpect(jsonPath("$.indicadores.abertas").value(0)).andExpect(jsonPath("$.indicadores.resolvidasRecentes").value(0))
                .andExpect(jsonPath("$.indicadores.diasRecentes").value(30)).andExpect(jsonPath("$.indicadores.tempoMedioResolucaoDias").doesNotExist())
                .andExpect(jsonPath("$.indicadores.obrasEmAndamento").value(0)).andExpect(jsonPath("$.indicadores.avisosVigentes").value(0))
                .andExpect(jsonPath("$.recentes.length()").value(0)).andExpect(jsonPath("$.maisApoiadas.length()").value(0));
    }

    @Test
    void indicadoresContamAbertasResolvidasETempoMedio() throws Exception {
        Pessoa p = novaPessoa("p");
        ocorrencia(p, "Rua A, 10", null);
        ocorrencia(p, "Rua B, 20", null);
        Solicitacao r1 = ocorrencia(p, "Rua C, 30", null);
        Solicitacao r2 = ocorrencia(p, "Rua D, 40", null);
        LocalDateTime base = LocalDateTime.now();
        encerrar(r1, base.minusDays(13), base.minusDays(3));    // 10 dias; dentro dos ultimos 30 dias
        encerrar(r2, base.minusDays(50), base.minusDays(45));   // 5 dias; fora da janela de 30, dentro do ano
        mvc.perform(get("/publico/destaques")).andExpect(status().isOk())
                .andExpect(jsonPath("$.indicadores.abertas").value(2))
                .andExpect(jsonPath("$.indicadores.resolvidasRecentes").value(1))
                .andExpect(jsonPath("$.indicadores.tempoMedioResolucaoDias").value(7.5));
    }

    @Test
    void obrasEAvisosContamSoOQueEPublicoEVigente() throws Exception {
        Obra publica = new Obra(); publica.setTitulo("Obra aberta"); publica.setStatus(StatusObra.EM_ANDAMENTO); publica.setPublica(true); obraRepository.save(publica);
        Obra interna = new Obra(); interna.setTitulo("Obra interna"); interna.setStatus(StatusObra.EM_ANDAMENTO); interna.setPublica(false); obraRepository.save(interna);
        Obra planejada = new Obra(); planejada.setTitulo("Obra planejada"); planejada.setStatus(StatusObra.PLANEJADA); planejada.setPublica(true); obraRepository.save(planejada);
        String aviso = "{\"titulo\":\"%s\",\"descricao\":\"texto do aviso\",\"categoria\":\"GERAL\",\"inicio\":\"%s\",\"publicado\":%s}";
        mvc.perform(post("/avisos").with(admin()).contentType(JSON).content(String.format(aviso, "Vigente", LocalDate.now().minusDays(1), "true"))).andExpect(status().isCreated());
        mvc.perform(post("/avisos").with(admin()).contentType(JSON).content(String.format(aviso, "Rascunho", LocalDate.now().minusDays(1), "false"))).andExpect(status().isCreated());
        mvc.perform(post("/avisos").with(admin()).contentType(JSON).content(String.format(aviso, "Agendado", LocalDate.now().plusDays(3), "true"))).andExpect(status().isCreated());
        mvc.perform(get("/publico/destaques")).andExpect(jsonPath("$.indicadores.obrasEmAndamento").value(1)).andExpect(jsonPath("$.indicadores.avisosVigentes").value(1));
    }

    @Test
    void recentesMostramSoOAnonimo() throws Exception {
        Bairro centro = bairro("Centro");
        Pessoa autor = novaPessoa("aut");
        Solicitacao antiga = ocorrencia(autor, "Rua Secreta Numero 123", centro);
        Solicitacao nova = ocorrencia(autor, "Avenida Privada 456", null);
        Solicitacao encerrada = ocorrencia(autor, "Travessa Fechada 789", centro);
        LocalDateTime base = LocalDateTime.now();
        Solicitacao x = solicitacaoRepository.findById(antiga.getId()).orElseThrow(); x.setDataAbertura(base.minusDays(5)); solicitacaoRepository.save(x);
        encerrar(encerrada, base.minusDays(2), base.minusDays(1));
        MvcResult r = mvc.perform(get("/publico/destaques")).andExpect(status().isOk())
                .andExpect(jsonPath("$.recentes.length()").value(2))               // a encerrada nao entra
                .andExpect(jsonPath("$.recentes[0].id").value(nova.getId()))       // mais recente primeiro
                .andExpect(jsonPath("$.recentes[0].codigo").value(String.format("#URB-%04d", nova.getId())))
                .andExpect(jsonPath("$.recentes[0].bairro").doesNotExist())        // sem bairro oficial
                .andExpect(jsonPath("$.recentes[1].id").value(antiga.getId())).andExpect(jsonPath("$.recentes[1].bairro").value("Centro"))
                .andExpect(jsonPath("$.recentes[1].status").exists()).andReturn();
        // nada que identifique o local exato, a descricao ou quem abriu
        String json = r.getResponse().getContentAsString().toLowerCase();
        for (String proibido : new String[]{"rua secreta", "avenida privada", "travessa fechada", autor.getEmail(), autor.getNome(), "localizacao", "descricao", "latitude", "email", "cpf"}) {
            assertFalse(json.contains(proibido.toLowerCase()), "vazou: " + proibido);
        }
    }

    @Test
    void limitaACincoItens() throws Exception {
        Pessoa p = novaPessoa("p");
        for (int i = 0; i < 7; i++) {
            ocorrencia(p, "Rua " + i + ", 10", null);
        }
        mvc.perform(get("/publico/destaques")).andExpect(jsonPath("$.indicadores.abertas").value(7)).andExpect(jsonPath("$.recentes.length()").value(5));
    }

    @Test
    void maisApoiadasOrdenaPorApoioEIgnoraEncerradasESemApoio() throws Exception {
        Bairro centro = bairro("Centro");
        Pessoa autor = novaPessoa("aut");
        Pessoa a1 = novaPessoa("a1");
        Pessoa a2 = novaPessoa("a2");
        Pessoa a3 = novaPessoa("a3");
        Solicitacao pouco = ocorrencia(autor, "Rua A, 10", centro);
        Solicitacao muito = ocorrencia(autor, "Rua B, 20", null);
        Solicitacao semApoio = ocorrencia(autor, "Rua C, 30", null);
        Solicitacao fechada = ocorrencia(autor, "Rua D, 40", null);
        apoiar(pouco, a1);
        apoiar(muito, a1); apoiar(muito, a2); apoiar(muito, a3);
        apoiar(fechada, a1); apoiar(fechada, a2);
        LocalDateTime base = LocalDateTime.now();
        encerrar(fechada, base.minusDays(5), base.minusDays(1));
        mvc.perform(get("/publico/destaques")).andExpect(status().isOk())
                .andExpect(jsonPath("$.maisApoiadas.length()").value(2))
                .andExpect(jsonPath("$.maisApoiadas[0].id").value(muito.getId())).andExpect(jsonPath("$.maisApoiadas[0].apoios").value(3))
                .andExpect(jsonPath("$.maisApoiadas[1].id").value(pouco.getId())).andExpect(jsonPath("$.maisApoiadas[1].apoios").value(1))
                .andExpect(jsonPath("$.maisApoiadas[1].bairro").value("Centro"));
        // as recentes tambem mostram quantos apoios cada uma tem
        mvc.perform(get("/publico/destaques")).andExpect(jsonPath("$.recentes[?(@.id==" + semApoio.getId() + ")].apoios").value(0));
    }
}

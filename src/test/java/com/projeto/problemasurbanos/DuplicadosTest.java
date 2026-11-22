package com.projeto.problemasurbanos;

import com.projeto.problemasurbanos.dto.ProblemaRequestDTO;
import com.projeto.problemasurbanos.entity.Pessoa;
import com.projeto.problemasurbanos.entity.Prioridade;
import com.projeto.problemasurbanos.entity.Solicitacao;
import com.projeto.problemasurbanos.entity.StatusSolicitacao;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Deteccao de ocorrencias parecidas: so informa (nunca bloqueia) e deixa apoiar a que ja existe. */
class DuplicadosTest extends TesteBase {

    private static final MediaType JSON = MediaType.APPLICATION_JSON;
    private static final double LAT = -23.5505, LON = -46.6333;

    private Solicitacao abrirEm(Pessoa p, String local, String descricao, Double lat, Double lon) {
        ProblemaRequestDTO d = problema(local, Prioridade.MEDIA);
        if (descricao != null) {
            d.setDescricao(descricao);
        }
        d.setLatitude(lat);
        d.setLongitude(lon);
        return solicitacaoService.registrarCompleto(d, p.getEmail());
    }

    private String consulta(String categoria, Double lat, Double lon, String local, String descricao) {
        StringBuilder b = new StringBuilder("{\"categoria\":\"" + categoria + "\"");
        if (lat != null) b.append(",\"latitude\":").append(lat).append(",\"longitude\":").append(lon);
        if (local != null) b.append(",\"localizacao\":\"").append(local).append("\"");
        if (descricao != null) b.append(",\"descricao\":\"").append(descricao).append("\"");
        return b.append("}").toString();
    }

    private org.springframework.test.web.servlet.ResultActions buscar(Pessoa quem, String corpo) throws Exception {
        return mvc.perform(post("/solicitacoes/duplicados").with(como(quem)).contentType(JSON).content(corpo));
    }

    @Test
    void exigeLoginECategoriaECoordenadasValidas() throws Exception {
        Pessoa p = novaPessoa("p");
        mvc.perform(post("/solicitacoes/duplicados").contentType(JSON).content(consulta("BURACO", LAT, LON, null, null))).andExpect(status().isUnauthorized());
        buscar(p, "{}").andExpect(status().isBadRequest());
        buscar(p, "{\"categoria\":\"  \"}").andExpect(status().isBadRequest());
        buscar(p, consulta("BURACO", 95.0, LON, null, null)).andExpect(status().isBadRequest());
        buscar(p, consulta("BURACO", LAT, 190.0, null, null)).andExpect(status().isBadRequest());
        buscar(p, consulta("BURACO", LAT, LON, null, null)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void achaAOcorrenciaAbertaDaMesmaCategoriaAte150Metros() throws Exception {
        Pessoa autor = novaPessoa("autor");
        Pessoa outro = novaPessoa("outro");
        Solicitacao s = abrirEm(autor, "Rua das Flores, 100", null, LAT, LON);
        // ~55 m ao norte: achada
        buscar(outro, consulta("BURACO", LAT + 0.0005, LON, null, null)).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].id").value(s.getId()))
                .andExpect(jsonPath("$[0].codigo").value(String.format("#URB-%04d", s.getId()))).andExpect(jsonPath("$[0].categoria").value("BURACO"))
                .andExpect(jsonPath("$[0].localizacao").value("Rua das Flores, 100")).andExpect(jsonPath("$[0].apoios").value(0))
                .andExpect(jsonPath("$[0].jaApoiou").value(false)).andExpect(jsonPath("$[0].propria").value(false))
                .andExpect(jsonPath("$[0].distanciaMetros").value(org.hamcrest.Matchers.allOf(org.hamcrest.Matchers.greaterThan(40), org.hamcrest.Matchers.lessThan(70))));
        // ~220 m: longe demais; outra categoria: nao conta
        buscar(outro, consulta("BURACO", LAT + 0.002, LON, null, null)).andExpect(jsonPath("$.length()").value(0));
        buscar(outro, consulta("ILUMINACAO", LAT, LON, null, null)).andExpect(jsonPath("$.length()").value(0));
        // a propria pessoa tambem ve a sua (marcada como propria)
        buscar(autor, consulta("BURACO", LAT, LON, null, null)).andExpect(jsonPath("$[0].propria").value(true)).andExpect(jsonPath("$[0].distanciaMetros").value(0));
    }

    @Test
    void ocorrenciaEncerradaNaoContaComoDuplicada() throws Exception {
        Pessoa autor = novaPessoa("autor");
        Pessoa outro = novaPessoa("outro");
        Solicitacao s = abrirEm(autor, "Rua das Flores, 100", null, LAT, LON);
        var encerrar = dtoStatus(StatusSolicitacao.ENCERRADA);
        encerrar.setResolucao("Buraco tapado");
        solicitacaoService.atualizarStatus(s.getId(), encerrar, ADMIN_EMAIL);
        buscar(outro, consulta("BURACO", LAT, LON, null, null)).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void semCoordenadasComparaPeloEnderecoSemAcentoNemCaixa() throws Exception {
        Pessoa autor = novaPessoa("autor");
        Pessoa outro = novaPessoa("outro");
        Solicitacao s = abrirEm(autor, "Rua das Flôres, 100", null, null, null);
        buscar(outro, consulta("BURACO", null, null, "RUA DAS FLORES 100", null)).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(s.getId())).andExpect(jsonPath("$[0].distanciaMetros").doesNotExist());
        buscar(outro, consulta("BURACO", null, null, "Rua das Flores", null)).andExpect(jsonPath("$.length()").value(1)); // um contido no outro
        buscar(outro, consulta("BURACO", null, null, "Avenida Paulista, 1000", null)).andExpect(jsonPath("$.length()").value(0));
        buscar(outro, consulta("ILUMINACAO", null, null, "Rua das Flores, 100", null)).andExpect(jsonPath("$.length()").value(0));
        // sem coordenadas e sem endereco util nao ha como comparar: lista vazia (e nao um erro)
        buscar(outro, consulta("BURACO", null, null, null, null)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        buscar(outro, consulta("BURACO", null, null, "Rua", null)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void descricaoParecidaAumentaASimilaridade() throws Exception {
        Pessoa autor = novaPessoa("autor");
        Pessoa outro = novaPessoa("outro");
        abrirEm(autor, "Rua das Flores, 100", "Buraco grande na pista, perigoso para motos", LAT, LON);
        buscar(outro, consulta("BURACO", LAT, LON, null, "Buraco grande na pista, perigoso para motos")).andExpect(jsonPath("$[0].similaridade").value(100));
        buscar(outro, consulta("BURACO", LAT, LON, null, "Buraco enorme na pista")).andExpect(jsonPath("$[0].similaridade")
                .value(org.hamcrest.Matchers.allOf(org.hamcrest.Matchers.greaterThanOrEqualTo(30), org.hamcrest.Matchers.lessThan(100))));
        buscar(outro, consulta("BURACO", LAT, LON, null, "Poste apagado ha tres noites")).andExpect(jsonPath("$[0].similaridade").value(0));
        // sem descricao informada: similaridade zero, e ainda assim aparece (perto e mesma categoria)
        buscar(outro, consulta("BURACO", LAT, LON, null, null)).andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].similaridade").value(0));
    }

    @Test
    void mostraSeAPessoaJaApoiouEQuantosApoiam() throws Exception {
        Pessoa autor = novaPessoa("autor");
        Pessoa apoiadora = novaPessoa("apoiadora");
        Pessoa terceira = novaPessoa("terceira");
        Solicitacao s = abrirEm(autor, "Rua das Flores, 100", null, LAT, LON);
        mvc.perform(post("/solicitacoes/" + s.getId() + "/apoio").with(como(apoiadora))).andExpect(status().isOk());
        buscar(apoiadora, consulta("BURACO", LAT, LON, null, null)).andExpect(jsonPath("$[0].apoios").value(1)).andExpect(jsonPath("$[0].jaApoiou").value(true));
        buscar(terceira, consulta("BURACO", LAT, LON, null, null)).andExpect(jsonPath("$[0].apoios").value(1)).andExpect(jsonPath("$[0].jaApoiou").value(false));
    }

    @Test
    void ordenaPorDistanciaELimitaACinco() throws Exception {
        Pessoa autor = novaPessoa("autor");
        Pessoa outro = novaPessoa("outro");
        // 7 ocorrencias de ~11 m em ~77 m ao norte do ponto consultado (todas dentro dos 150 m)
        Long maisPerto = null;
        for (int i = 1; i <= 7; i++) {
            Solicitacao s = abrirEm(autor, "Rua " + i + ", 10", null, LAT + i * 0.0001, LON);
            if (i == 1) maisPerto = s.getId();
        }
        buscar(outro, consulta("BURACO", LAT, LON, null, null)).andExpect(jsonPath("$.length()").value(5)).andExpect(jsonPath("$[0].id").value(maisPerto));
        buscar(outro, consulta("BURACO", LAT, LON, null, null)).andExpect(jsonPath("$[0].distanciaMetros")
                .value(org.hamcrest.Matchers.lessThan(20)));
    }

    @Test
    void aBuscaNuncaImpedeORegistroDeOutraOcorrencia() throws Exception {
        Pessoa autor = novaPessoa("autor");
        Pessoa outro = novaPessoa("outro");
        abrirEm(autor, "Rua das Flores, 100", null, LAT, LON);
        buscar(outro, consulta("BURACO", LAT, LON, null, null)).andExpect(jsonPath("$.length()").value(1));
        // a pessoa decide registrar mesmo assim: o cadastro funciona normalmente
        Solicitacao nova = abrirEm(outro, "Rua das Flores, 102", null, LAT + 0.00005, LON);
        assertEquals(StatusSolicitacao.ABERTA, solicitacaoRepository.findById(nova.getId()).orElseThrow().getStatus());
        assertEquals(2, solicitacaoRepository.count());
    }
}

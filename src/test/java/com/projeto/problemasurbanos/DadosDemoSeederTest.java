package com.projeto.problemasurbanos;

import com.projeto.problemasurbanos.entity.Solicitacao;
import com.projeto.problemasurbanos.entity.StatusSolicitacao;
import com.projeto.problemasurbanos.service.DadosDemoSeeder;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** O seed de demonstracao roda sem erro, respeita as regras e nao duplica dados. */
class DadosDemoSeederTest extends TesteBase {

    @Autowired JdbcTemplate jdbc;

    private DadosDemoSeeder seeder() {
        return new DadosDemoSeeder(pessoaService, pessoaRepository, solicitacaoService, solicitacaoRepository,
                problemaRepository, atualizacaoRepository, comunidadeService, bairroRepository, equipeRepository, atribuicaoService,
                jdbc, "", "Demo@1234", -23.5505, -46.6333);
    }

    @Test
    void criaPessoasEOcorrenciasEmEstadosVariados() {
        seeder().popular();

        assertEquals(5, pessoaRepository.count());
        List<Solicitacao> todas = solicitacaoRepository.findAll();
        assertEquals(10, todas.size());

        Map<StatusSolicitacao, Long> porStatus = todas.stream()
                .collect(Collectors.groupingBy(Solicitacao::getStatus, Collectors.counting()));
        assertTrue(porStatus.getOrDefault(StatusSolicitacao.ABERTA, 0L) >= 1, "deve haver abertas");
        assertTrue(porStatus.getOrDefault(StatusSolicitacao.EM_ANDAMENTO, 0L) >= 1, "deve haver em andamento");
        assertTrue(porStatus.getOrDefault(StatusSolicitacao.ATRASADA, 0L) >= 2, "a RN4 deve ter marcado as vencidas");
        assertEquals(3L, porStatus.getOrDefault(StatusSolicitacao.ENCERRADA, 0L));
        // toda ocorrencia do seed tem prazo e o problema ganhou codigo unico
        assertTrue(todas.stream().allMatch(s -> s.getPrazo() != null && s.getProblema().getCodigo() != null));
    }

    @Test
    void asDatasDeAberturaForamDeslocadasParaOPassado() {
        seeder().popular();
        List<Solicitacao> todas = solicitacaoRepository.findAll();
        long antigas = todas.stream().filter(s -> s.getDataAbertura().isBefore(java.time.LocalDateTime.now().minusDays(1))).count();
        assertTrue(antigas >= 5, "varias ocorrencias devem ter sido abertas ha mais de um dia");
        assertTrue(pessoaRepository.findByEmail("carlos@exemplo.com").orElseThrow().getDataCadastro()
                .isBefore(java.time.LocalDate.now().minusDays(30)));
    }

    @Test
    void contasDeDemonstracaoEntramSoComSenhaEHaUmaBloqueada() throws Exception {
        seeder().popular();

        assertFalse(pessoaRepository.findByEmail("maria@exemplo.com").orElseThrow().isDoisFatoresAtivo());
        assertTrue(pessoaRepository.findByEmail("carlos@exemplo.com").orElseThrow().getBloqueadaAte() != null);
        mvc.perform(post("/auth/login").contentType("application/json")
                        .content("{\"email\":\"maria@exemplo.com\",\"senha\":\"Demo@1234\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void naoDuplicaQuandoJaHaDados() throws Exception {
        seeder().run(null);
        long pessoas = pessoaRepository.count();
        long solicitacoes = solicitacaoRepository.count();
        seeder().run(null);
        assertEquals(pessoas, pessoaRepository.count());
        assertEquals(solicitacoes, solicitacaoRepository.count());
    }
}

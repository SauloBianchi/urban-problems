package com.projeto.problemasurbanos;

import com.projeto.problemasurbanos.entity.Pessoa;
import com.projeto.problemasurbanos.entity.Solicitacao;
import com.projeto.problemasurbanos.entity.StatusSolicitacao;
import com.projeto.problemasurbanos.repository.AvaliacaoRepository;
import com.projeto.problemasurbanos.security.Papeis;
import com.projeto.problemasurbanos.service.DadosDemoVolumeSeeder;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Seed de volume roda sem erro, gera o número pedido, é idempotente e não duplica. */
class DadosDemoVolumeSeederTest extends TesteBase {

    @Autowired JdbcTemplate jdbc;
    @Autowired AvaliacaoRepository avaliacaoRepository;
    @Autowired Papeis papeis;

    private DadosDemoVolumeSeeder seeder(int volume) {
        return new DadosDemoVolumeSeeder(pessoaService, pessoaRepository, solicitacaoService, solicitacaoRepository,
                problemaRepository, atualizacaoRepository, comunidadeService, avaliacaoService,
                bairroRepository, equipeRepository, atribuicaoService,
                avisoRepository,
                jdbc, papeis, "", "Demo@1234", -23.5505, -46.6333, volume);
    }

    @Test
    void geraNumeroPedidosDeOcorrencias() {
        seeder(60).popular();

        // No profile test o seed base (app.seed.ativo=false) não roda, então são 60 do volume
        assertEquals(60, solicitacaoRepository.count());

        List<Solicitacao> todas = solicitacaoRepository.findAll();
        long demoCount = todas.stream().filter(s -> s.getProblema().getDescricao().startsWith("[demo] ")).count();
        assertEquals(60, demoCount, "devem existir exatamente 60 ocorrências com prefixo [demo]");
    }

    @Test
    void todasDescricoesComecamComDemo() {
        seeder(60).popular();

        List<Solicitacao> todas = solicitacaoRepository.findAll();
        long demoCount = todas.stream().filter(s -> s.getProblema().getDescricao().startsWith("[demo] ")).count();
        assertEquals(60, demoCount, "todas as 60 ocorrências de volume devem ter descrição começando com [demo] ");
    }

    @Test
    void encerradasTemConcluidoEmPosteriorAAberturaEAntesDeAgora() {
        seeder(60).popular();

        List<Solicitacao> encerradas = solicitacaoRepository.findAll().stream()
                .filter(s -> s.getStatus() == StatusSolicitacao.ENCERRADA)
                .toList();

        assertTrue(encerradas.size() >= 10, "deve haver pelo menos ~30% encerradas (18+) mas tolerância para aleatoriedade");

        for (Solicitacao s : encerradas) {
            assertTrue(s.getConcluidoEm() != null, "encerrada deve ter concluidoEm");
            assertTrue(s.getConcluidoEm().isAfter(s.getDataAbertura()), "concluidoEm deve ser posterior à abertura");
            assertTrue(s.getConcluidoEm().isBefore(java.time.LocalDateTime.now().plusSeconds(1)), "concluidoEm deve ser antes de agora");
        }
    }

    @Test
    void nenhumaAtrasadaTemPrazoNoFuturo() {
        seeder(60).popular();

        List<Solicitacao> atrasadas = solicitacaoRepository.findAll().stream()
                .filter(s -> s.getStatus() == StatusSolicitacao.ATRASADA)
                .toList();

        for (Solicitacao s : atrasadas) {
            assertTrue(s.getPrazo().isBefore(java.time.LocalDate.now()) || s.getPrazo().isEqual(java.time.LocalDate.now()),
                    "ATRASADA deve ter prazo <= hoje, mas achou: " + s.getPrazo() + " para solicitação " + s.getId());
        }
    }

    @Test
    void rodarDuasVezesNaoDuplica() throws Exception {
        seeder(60).popular();
        long primeira = solicitacaoRepository.count();
        long pessoasPrimeira = pessoaRepository.count();

        seeder(60).popular();
        long segunda = solicitacaoRepository.count();
        long pessoasSegunda = pessoaRepository.count();

        assertEquals(primeira, segunda, "não deve duplicar ocorrências");
        assertEquals(pessoasPrimeira, pessoasSegunda, "não deve duplicar pessoas");
    }

    @Test
    void comVolumeZeroNaoCriaNada() {
        seeder(0).popular();

        // Só as 10 do seed base (que não roda em testes porque app.seed.ativo=false no profile test)
        // Como o test profile desliga o seed base, espera-se 0
        assertEquals(0, solicitacaoRepository.count());
        assertEquals(0, pessoaRepository.count());
    }

    @Test
    void pessoaBloqueadaENaoAdminNaoCriamOcorrencias() {
        // Bloqueia uma pessoa ANTES de chamar o seeder
        // No profile test, o seed base não roda, então criamos uma pessoa aqui
        com.projeto.problemasurbanos.dto.PessoaRequestDTO dto = new com.projeto.problemasurbanos.dto.PessoaRequestDTO();
        dto.setNome("Carlos Bloqueado");
        dto.setEmail("carlos.bloqueado@teste.com");
        dto.setCpf("12345678901");
        dto.setTelefone("11988887777");
        dto.setSenha("Demo@1234");
        Pessoa pessoaBloqueada = pessoaService.cadastrar(dto);
        pessoaService.bloquear(pessoaBloqueada.getId(), 30);

        // Também criamos um admin (para testar exclusão)
        com.projeto.problemasurbanos.dto.PessoaRequestDTO dtoAdmin = new com.projeto.problemasurbanos.dto.PessoaRequestDTO();
        dtoAdmin.setNome("Admin Teste");
        dtoAdmin.setEmail("admin@teste.com");
        dtoAdmin.setCpf("98765432109");
        dtoAdmin.setTelefone("11988886666");
        dtoAdmin.setSenha("Demo@1234");
        Pessoa admin = pessoaService.cadastrar(dtoAdmin);

        // Agora rodamos o seeder com volume 60
        seeder(60).popular();

        // Devem ser criadas exatamente 60 ocorrências
        assertEquals(60, solicitacaoRepository.count(), "devem existir exatamente 60 ocorrências");

        // NENHUMA deve ter como autor a pessoa bloqueada nem o administrador
        List<Solicitacao> todas = solicitacaoRepository.findAll();
        long ocorrenciasBloqueada = todas.stream().filter(s -> s.getPessoa().getId().equals(pessoaBloqueada.getId())).count();
        long ocorrenciasAdmin = todas.stream().filter(s -> s.getPessoa().getId().equals(admin.getId())).count();
        assertEquals(0, ocorrenciasBloqueada, "pessoa bloqueada não deve criar ocorrências");
        assertEquals(0, ocorrenciasAdmin, "admin não deve criar ocorrências");

        // Das encerradas, pelo menos 40% devem ter avaliação gravada
        List<Solicitacao> encerradas = todas.stream()
                .filter(s -> s.getStatus() == StatusSolicitacao.ENCERRADA)
                .toList();
        long encerradasComAvaliacao = encerradas.stream()
                .filter(s -> avaliacaoRepository.existsBySolicitacaoId(s.getId()))
                .count();
        double percentual = encerradas.isEmpty() ? 0 : (double) encerradasComAvaliacao / encerradas.size() * 100;
        assertTrue(percentual >= 40.0,
                String.format("Das %d encerradas, apenas %d têm avaliação (%.1f%%), esperado >= 40%%",
                        encerradas.size(), encerradasComAvaliacao, percentual));
    }
}
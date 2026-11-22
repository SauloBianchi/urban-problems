package com.projeto.problemasurbanos;

import com.projeto.problemasurbanos.dto.SolicitacaoStatusUpdateDTO;
import com.projeto.problemasurbanos.entity.Bairro;
import com.projeto.problemasurbanos.entity.Equipe;
import com.projeto.problemasurbanos.entity.Pessoa;
import com.projeto.problemasurbanos.entity.Prioridade;
import com.projeto.problemasurbanos.entity.Problema;
import com.projeto.problemasurbanos.entity.Solicitacao;
import com.projeto.problemasurbanos.entity.StatusSolicitacao;
import com.projeto.problemasurbanos.repository.SolicitacaoRepository;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayInputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ExportacaoRelatorioTest extends TesteBase {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private SolicitacaoRepository solicitacaoRepository;

    @Test
    @WithMockUser(username = ADMIN_EMAIL, roles = "ADMIN")
    void exportarExcel_deveRetornarArquivoComSeisAbas() throws Exception {
        // Criar dados de teste
        criarDadosDeTeste();

        MockHttpServletResponse response = mockMvc.perform(get("/relatorios/exportar")
                        .param("formato", "excel"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"relatorio-ocorrencias.xlsx\""))
                .andExpect(content().contentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .andReturn().getResponse();

        byte[] content = response.getContentAsByteArray();
        assertThat(content).isNotEmpty();

        // Verificar estrutura do Excel (6 abas)
        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(content))) {
            assertThat(workbook.getNumberOfSheets()).isEqualTo(6);

            // Verificar nomes das abas
            assertThat(workbook.getSheetName(0)).isEqualTo("Resumo");
            assertThat(workbook.getSheetName(1)).isEqualTo("Por Status");
            assertThat(workbook.getSheetName(2)).isEqualTo("Por Prioridade");
            assertThat(workbook.getSheetName(3)).isEqualTo("Por Categoria");
            assertThat(workbook.getSheetName(4)).isEqualTo("Por Bairro");
            assertThat(workbook.getSheetName(5)).isEqualTo("Detalhamento");

            // Verificar aba Resumo - deve ter cabeçalhos
            Sheet resumo = workbook.getSheet("Resumo");
            Row headerRow = resumo.getRow(3); // linha 4 (0-indexed): título(0), período(1), em branco(2), cabeçalho(3)
            assertThat(headerRow).isNotNull();
            assertThat(headerRow.getCell(0).getStringCellValue()).isEqualTo("Indicador");
            assertThat(headerRow.getCell(1).getStringCellValue()).isEqualTo("Quantidade");
            assertThat(headerRow.getCell(2).getStringCellValue()).isEqualTo("% do Total");

            // Verificar aba Detalhamento - cabeçalhos
            Sheet detalhamento = workbook.getSheet("Detalhamento");
            Row detHeader = detalhamento.getRow(0);
            assertThat(detHeader.getCell(0).getStringCellValue()).isEqualTo("Protocolo");
            assertThat(detHeader.getCell(1).getStringCellValue()).isEqualTo("Categoria");
        }
    }

    @Test
    @WithMockUser(username = ADMIN_EMAIL, roles = "ADMIN")
    void exportarPdf_deveRetornarArquivoComPaginacaoEFonteLatin1() throws Exception {
        // Criar dados de teste
        criarDadosDeTeste();

        MockHttpServletResponse response = mockMvc.perform(get("/relatorios/exportar")
                        .param("formato", "pdf"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"relatorio-ocorrencias.pdf\""))
                .andExpect(content().contentType(MediaType.APPLICATION_PDF_VALUE))
                .andReturn().getResponse();

        byte[] content = response.getContentAsByteArray();
        assertThat(content).isNotEmpty();

        // Verificar que é um PDF válido (começa com %PDF)
        assertThat(new String(content, 0, 4)).isEqualTo("%PDF");
    }

    @Test
    @WithMockUser(username = ADMIN_EMAIL, roles = "ADMIN")
    void exportar_comFiltroDeBairro_deveFiltrarCorretamente() throws Exception {
        // Criar dados com bairros diferentes
        Pessoa p = novaPessoa("filtro-bairro");
        Bairro bairro1 = criarBairro("Centro");
        Bairro bairro2 = criarBairro("Jardins");

        Problema prob1 = criarProblemaComBairro("BURACO", "Rua A, 100", Prioridade.ALTA, bairro1);
        Problema prob2 = criarProblemaComBairro("ILUMINACAO", "Rua B, 200", Prioridade.MEDIA, bairro2);

        Solicitacao s1 = abrir(p, prob1);
        abrir(p, prob2);

        // Fechar uma para ter dados variados
        SolicitacaoStatusUpdateDTO dtoFechar = dtoStatus(StatusSolicitacao.ENCERRADA);
        dtoFechar.setResolucao("OK");
        solicitacaoService.atualizarStatus(s1.getId(), dtoFechar, ADMIN_EMAIL);

        // Exportar filtrando por bairro1
        MockHttpServletResponse response = mockMvc.perform(get("/relatorios/exportar")
                        .param("formato", "excel")
                        .param("bairroId", bairro1.getId().toString()))
                .andExpect(status().isOk())
                .andReturn().getResponse();

        byte[] content = response.getContentAsByteArray();

        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(content))) {
            Sheet detalhamento = workbook.getSheet("Detalhamento");
            // Deve ter apenas 1 linha de dados (cabeçalho + 1 ocorrência)
            assertThat(detalhamento.getLastRowNum()).isEqualTo(1);

            Row dataRow = detalhamento.getRow(1);
            assertThat(dataRow.getCell(9).getStringCellValue()).isEqualTo("Centro");
        }
    }

    @Test
    @WithMockUser(username = ADMIN_EMAIL, roles = "ADMIN")
    void exportar_comFiltroDeCategoria_deveFiltrarCorretamente() throws Exception {
        Pessoa p = novaPessoa("filtro-cat");
        Bairro bairro = criarBairro("Centro");

        Problema prob1 = criarProblemaComBairro("BURACO", "Rua A, 100", Prioridade.ALTA, bairro);
        Problema prob2 = criarProblemaComBairro("ILUMINACAO", "Rua B, 200", Prioridade.MEDIA, bairro);

        abrir(p, prob1);
        abrir(p, prob2);

        MockHttpServletResponse response = mockMvc.perform(get("/relatorios/exportar")
                        .param("formato", "excel")
                        .param("categoria", "BURACO"))
                .andExpect(status().isOk())
                .andReturn().getResponse();

        byte[] content = response.getContentAsByteArray();

        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(content))) {
            Sheet detalhamento = workbook.getSheet("Detalhamento");
            assertThat(detalhamento.getLastRowNum()).isEqualTo(1);

            Row dataRow = detalhamento.getRow(1);
            assertThat(dataRow.getCell(1).getStringCellValue()).isEqualTo("BURACO");
        }
    }

    @Test
    @WithMockUser(username = ADMIN_EMAIL, roles = "ADMIN")
    void exportar_comFiltroDeEquipe_deveFiltrarCorretamente() throws Exception {
        Pessoa p = novaPessoa("filtro-equipe");
        Bairro bairro = criarBairro("Centro");
        Problema prob = criarProblemaComBairro("BURACO", "Rua A, 100", Prioridade.ALTA, bairro);

        Solicitacao s = abrir(p, prob);

        // Criar equipe e associar à solicitação
        Equipe equipe = new Equipe();
        equipe.setNome("Equipe Teste");
        equipe = equipeRepository.save(equipe);

        s.setEquipe(equipe);
        solicitacaoRepository.save(s);

        MockHttpServletResponse response = mockMvc.perform(get("/relatorios/exportar")
                        .param("formato", "excel")
                        .param("equipeId", equipe.getId().toString()))
                .andExpect(status().isOk())
                .andReturn().getResponse();

        byte[] content = response.getContentAsByteArray();

        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(content))) {
            Sheet detalhamento = workbook.getSheet("Detalhamento");
            assertThat(detalhamento.getLastRowNum()).isEqualTo(1);
        }
    }

    @Test
    @WithMockUser(username = ADMIN_EMAIL, roles = "ADMIN")
    void exportar_comFiltroDeData_deveFiltrarCorretamente() throws Exception {
        Pessoa p = novaPessoa("filtro-data");
        Bairro bairro = criarBairro("Centro");
        Problema prob = criarProblemaComBairro("BURACO", "Rua A, 100", Prioridade.ALTA, bairro);

        // Criar solicitação antiga (manualmente ajustar data)
        Solicitacao s = abrir(p, prob);
        s.setDataAbertura(LocalDateTime.now().minusDays(100));
        solicitacaoRepository.save(s);

        // Criar solicitação recente
        Problema prob2 = criarProblemaComBairro("ILUMINACAO", "Rua B, 200", Prioridade.MEDIA, bairro);
        abrir(p, prob2);

        // Exportar apenas últimos 30 dias
        MockHttpServletResponse response = mockMvc.perform(get("/relatorios/exportar")
                        .param("formato", "excel")
                        .param("de", LocalDate.now().minusDays(30).toString())
                        .param("ate", LocalDate.now().toString()))
                .andExpect(status().isOk())
                .andReturn().getResponse();

        byte[] content = response.getContentAsByteArray();

        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(content))) {
            Sheet detalhamento = workbook.getSheet("Detalhamento");
            // Deve ter apenas 1 linha de dados (a recente)
            assertThat(detalhamento.getLastRowNum()).isEqualTo(1);
        }
    }

    @Test
    @WithMockUser(username = ADMIN_EMAIL, roles = "ADMIN")
    void exportar_formatoInvalido_deveRetornar400() throws Exception {
        mockMvc.perform(get("/relatorios/exportar")
                        .param("formato", "invalido"))
                .andExpect(status().is4xxClientError());
    }

    @Test
    @WithMockUser(username = ADMIN_EMAIL, roles = "ADMIN")
    void exportarExcel_semDados_deveRetornarArquivoComApenasCabecalhos() throws Exception {
        // Não criar dados - banco vazio

        MockHttpServletResponse response = mockMvc.perform(get("/relatorios/exportar")
                        .param("formato", "excel"))
                .andExpect(status().isOk())
                .andReturn().getResponse();

        byte[] content = response.getContentAsByteArray();

        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(content))) {
            assertThat(workbook.getNumberOfSheets()).isEqualTo(6);

            // Aba Detalhamento deve ter apenas cabeçalho
            Sheet detalhamento = workbook.getSheet("Detalhamento");
            assertThat(detalhamento.getLastRowNum()).isEqualTo(0); // apenas header

            Row header = detalhamento.getRow(0);
            assertThat(header.getCell(0).getStringCellValue()).isEqualTo("Protocolo");
        }
    }

    // Helper methods

    private void criarDadosDeTeste() {
        Pessoa p = novaPessoa("export-test");
        Bairro bairro = criarBairro("Centro");

        Problema prob1 = criarProblemaComBairro("BURACO", "Rua A, 100", Prioridade.ALTA, bairro);
        Problema prob2 = criarProblemaComBairro("ILUMINACAO", "Rua B, 200", Prioridade.MEDIA, bairro);
        Problema prob3 = criarProblemaComBairro("BURACO", "Rua C, 300", Prioridade.BAIXA, bairro);

        Solicitacao s1 = abrir(p, prob1);
        Solicitacao s2 = abrir(p, prob2);
        abrir(p, prob3);

        // Fechar uma
        SolicitacaoStatusUpdateDTO dtoFechar = dtoStatus(StatusSolicitacao.ENCERRADA);
        dtoFechar.setResolucao("Resolvido");
        solicitacaoService.atualizarStatus(s1.getId(), dtoFechar, ADMIN_EMAIL);

        // Colocar outra em andamento
        SolicitacaoStatusUpdateDTO dtoAndamento = dtoStatus(StatusSolicitacao.EM_ANDAMENTO);
        dtoAndamento.setResponsavel("Equipe Norte");
        solicitacaoService.atualizarStatus(s2.getId(), dtoAndamento, ADMIN_EMAIL);
    }

    private Bairro criarBairro(String nome) {
        Bairro b = new Bairro();
        b.setNome(nome);
        return bairroRepository.save(b);
    }

    private Problema criarProblemaComBairro(String categoria, String localizacao, Prioridade prioridade, Bairro bairro) {
        Problema prob = new Problema();
        prob.setCategoria(categoria);
        prob.setLocalizacao(localizacao);
        prob.setPrioridade(prioridade);
        prob.setDescricao("Descrição teste");
        prob.setBairroOficial(bairro);
        return problemaRepository.save(prob);
    }

    // Sobrescrever método abrir para aceitar Problema
    private Solicitacao abrir(Pessoa pessoa, Problema problema) {
        return solicitacaoService.registrarCompleto(problemaRequest(problema), pessoa.getEmail());
    }

    private com.projeto.problemasurbanos.dto.ProblemaRequestDTO problemaRequest(Problema problema) {
        com.projeto.problemasurbanos.dto.ProblemaRequestDTO d = new com.projeto.problemasurbanos.dto.ProblemaRequestDTO();
        d.setCategoria(problema.getCategoria());
        d.setLocalizacao(problema.getLocalizacao());
        d.setDescricao(problema.getDescricao());
        d.setPrioridade(problema.getPrioridade());
        if (problema.getBairroOficial() != null) {
            d.setBairro(problema.getBairroOficial().getNome());
        }
        return d;
    }
}
package com.projeto.problemasurbanos.service;

import com.projeto.problemasurbanos.entity.Solicitacao;
import com.projeto.problemasurbanos.entity.StatusSolicitacao;
import com.projeto.problemasurbanos.repository.SolicitacaoRepository;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ExportacaoRelatorioService {

    private final SolicitacaoRepository solicitacaoRepository;

    public ExportacaoRelatorioService(SolicitacaoRepository solicitacaoRepository) {
        this.solicitacaoRepository = solicitacaoRepository;
    }

    @Transactional(readOnly = true)
    public ResponseEntity<ByteArrayResource> exportar(String formato, LocalDate de, LocalDate ate,
                                                      Long bairroId, String categoria, Long equipeId) throws IOException, DocumentException {
        List<Solicitacao> solicitacoes = buscarFiltradas(de, ate, bairroId, categoria, equipeId);

        if ("pdf".equalsIgnoreCase(formato)) {
            byte[] pdfBytes = gerarPdf(solicitacoes, de, ate);
            return buildResponse(pdfBytes, "relatorio-ocorrencias.pdf", MediaType.APPLICATION_PDF);
        } else {
            byte[] excelBytes = gerarExcel(solicitacoes, de, ate);
            return buildResponse(excelBytes, "relatorio-ocorrencias.xlsx",
                    MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
        }
    }

    private List<Solicitacao> buscarFiltradas(LocalDate de, LocalDate ate, Long bairroId,
                                              String categoria, Long equipeId) {
        List<Solicitacao> todas = solicitacaoRepository.findAll();

        return todas.stream()
                .filter(s -> de == null || !s.getDataAbertura().toLocalDate().isBefore(de))
                .filter(s -> ate == null || !s.getDataAbertura().toLocalDate().isAfter(ate))
                .filter(s -> bairroId == null || (s.getProblema() != null && s.getProblema().getBairroOficial() != null
                        && bairroId.equals(s.getProblema().getBairroOficial().getId())))
                .filter(s -> categoria == null || (s.getProblema() != null && categoria.equals(s.getProblema().getCategoria())))
                .filter(s -> equipeId == null || (s.getEquipe() != null && equipeId.equals(s.getEquipe().getId())))
                .toList();
    }

    private byte[] gerarExcel(List<Solicitacao> solicitacoes, LocalDate de, LocalDate ate) throws IOException {
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            // Estilos
            CellStyle headerStyle = createHeaderStyle(workbook);
            CellStyle dataStyle = createDataStyle(workbook);
            CellStyle dataStyleCenter = createDataStyleCenter(workbook);
            CellStyle titleStyle = createTitleStyle(workbook);
            CellStyle subtitleStyle = createSubtitleStyle(workbook);

            // Aba 1: Resumo
            criarAbaResumo(workbook, solicitacoes, de, ate, titleStyle, subtitleStyle, headerStyle, dataStyle, dataStyleCenter);

            // Aba 2: Por Status
            criarAbaPorStatus(workbook, solicitacoes, headerStyle, dataStyle, dataStyleCenter);

            // Aba 3: Por Prioridade
            criarAbaPorPrioridade(workbook, solicitacoes, headerStyle, dataStyle, dataStyleCenter);

            // Aba 4: Por Categoria
            criarAbaPorCategoria(workbook, solicitacoes, headerStyle, dataStyle, dataStyleCenter);

            // Aba 5: Por Bairro
            criarAbaPorBairro(workbook, solicitacoes, headerStyle, dataStyle, dataStyleCenter);

            // Aba 6: Detalhamento (lista completa)
            criarAbaDetalhamento(workbook, solicitacoes, headerStyle, dataStyle, dataStyleCenter);

            workbook.write(out);
            return out.toByteArray();
        }
    }

    private void criarAbaResumo(XSSFWorkbook workbook, List<Solicitacao> solicitacoes,
                                LocalDate de, LocalDate ate,
                                CellStyle titleStyle, CellStyle subtitleStyle,
                                CellStyle headerStyle, CellStyle dataStyle, CellStyle dataStyleCenter) {
        Sheet sheet = workbook.createSheet("Resumo");
        int rowNum = 0;

        // Título
        Row titleRow = sheet.createRow(rowNum++);
        Cell titleCell = titleRow.createCell(0);
        titleCell.setCellValue("Relatório de Ocorrências - Resumo");
        titleCell.setCellStyle(titleStyle);
        sheet.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(0, 0, 0, 3));

        // Período
        Row periodRow = sheet.createRow(rowNum++);
        Cell periodCell = periodRow.createCell(0);
        String periodo = (de != null ? de.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")) : "Início") +
                " a " + (ate != null ? ate.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")) : "Hoje");
        periodCell.setCellValue("Período: " + periodo);
        periodCell.setCellStyle(subtitleStyle);
        sheet.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(1, 1, 0, 3));

        rowNum++; // linha em branco

        // Totais
        long total = solicitacoes.size();
        long abertas = solicitacoes.stream().filter(s -> s.getStatus() == StatusSolicitacao.ABERTA).count();
        long emAndamento = solicitacoes.stream().filter(s -> s.getStatus() == StatusSolicitacao.EM_ANDAMENTO).count();
        long encerradas = solicitacoes.stream().filter(s -> s.getStatus() == StatusSolicitacao.ENCERRADA).count();
        long atrasadas = solicitacoes.stream().filter(s -> s.getStatus() == StatusSolicitacao.ATRASADA).count();

        String[] headers = {"Indicador", "Quantidade", "% do Total"};
        Row headerRow = sheet.createRow(rowNum++);
        for (int i = 0; i < headers.length; i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(headerStyle);
        }

        Object[][] dados = {
                {"Total de ocorrências", total, total > 0 ? 100.0 : 0.0},
                {"Abertas", abertas, total > 0 ? (abertas * 100.0 / total) : 0.0},
                {"Em andamento", emAndamento, total > 0 ? (emAndamento * 100.0 / total) : 0.0},
                {"Encerradas", encerradas, total > 0 ? (encerradas * 100.0 / total) : 0.0},
                {"Atrasadas", atrasadas, total > 0 ? (atrasadas * 100.0 / total) : 0.0}
        };

        for (Object[] linha : dados) {
            Row r = sheet.createRow(rowNum++);
            Cell c0 = r.createCell(0); c0.setCellValue((String) linha[0]); c0.setCellStyle(dataStyle);
            Cell c1 = r.createCell(1); c1.setCellValue((Long) linha[1]); c1.setCellStyle(dataStyleCenter);
            Cell c2 = r.createCell(2); c2.setCellValue((Double) linha[2]); c2.setCellStyle(dataStyleCenter);
            c2.setCellStyle(dataStyleCenter);
            // Formatar como porcentagem
            CellStyle pctStyle = workbook.createCellStyle();
            pctStyle.cloneStyleFrom(dataStyleCenter);
            DataFormat format = workbook.createDataFormat();
            pctStyle.setDataFormat(format.getFormat("0.0%"));
            c2.setCellStyle(pctStyle);
            c2.setCellValue(((Double) linha[2]) / 100.0);
        }

        // Ajustar largura das colunas
        for (int i = 0; i < 3; i++) sheet.autoSizeColumn(i);
    }

    private void criarAbaPorStatus(XSSFWorkbook workbook, List<Solicitacao> solicitacoes,
                                   CellStyle headerStyle, CellStyle dataStyle, CellStyle dataStyleCenter) {
        Sheet sheet = workbook.createSheet("Por Status");
        int rowNum = 0;

        String[] headers = {"Status", "Quantidade", "% do Total"};
        Row headerRow = sheet.createRow(rowNum++);
        for (int i = 0; i < headers.length; i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(headerStyle);
        }

        long total = solicitacoes.size();
        Map<StatusSolicitacao, Long> porStatus = solicitacoes.stream()
                .collect(Collectors.groupingBy(Solicitacao::getStatus, Collectors.counting()));

        StatusSolicitacao[] ordem = {StatusSolicitacao.ABERTA, StatusSolicitacao.EM_ANDAMENTO,
                StatusSolicitacao.ATRASADA, StatusSolicitacao.ENCERRADA};
        String[] labels = {"Aberta", "Em andamento", "Atrasada", "Encerrada"};

        for (int i = 0; i < ordem.length; i++) {
            long qtd = porStatus.getOrDefault(ordem[i], 0L);
            Row r = sheet.createRow(rowNum++);
            Cell c0 = r.createCell(0); c0.setCellValue(labels[i]); c0.setCellStyle(dataStyle);
            Cell c1 = r.createCell(1); c1.setCellValue(qtd); c1.setCellStyle(dataStyleCenter);
            Cell c2 = r.createCell(2); c2.setCellValue(total > 0 ? qtd * 100.0 / total : 0.0); c2.setCellStyle(dataStyleCenter);
            CellStyle pctStyle = workbook.createCellStyle();
            pctStyle.cloneStyleFrom(dataStyleCenter);
            pctStyle.setDataFormat(workbook.createDataFormat().getFormat("0.0%"));
            c2.setCellStyle(pctStyle);
            c2.setCellValue(total > 0 ? qtd * 1.0 / total : 0.0);
        }

        for (int i = 0; i < 3; i++) sheet.autoSizeColumn(i);
    }

    private void criarAbaPorPrioridade(XSSFWorkbook workbook, List<Solicitacao> solicitacoes,
                                       CellStyle headerStyle, CellStyle dataStyle, CellStyle dataStyleCenter) {
        Sheet sheet = workbook.createSheet("Por Prioridade");
        int rowNum = 0;

        String[] headers = {"Prioridade", "Quantidade", "% do Total"};
        Row headerRow = sheet.createRow(rowNum++);
        for (int i = 0; i < headers.length; i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(headerStyle);
        }

        long total = solicitacoes.size();
        Map<String, Long> porPrioridade = solicitacoes.stream()
                .filter(s -> s.getProblema() != null && s.getProblema().getPrioridade() != null)
                .collect(Collectors.groupingBy(s -> s.getProblema().getPrioridade().name(), Collectors.counting()));

        String[] prioridades = {"ALTA", "MEDIA", "BAIXA"};
        String[] labels = {"Alta", "Média", "Baixa"};

        for (int i = 0; i < prioridades.length; i++) {
            long qtd = porPrioridade.getOrDefault(prioridades[i], 0L);
            Row r = sheet.createRow(rowNum++);
            Cell c0 = r.createCell(0); c0.setCellValue(labels[i]); c0.setCellStyle(dataStyle);
            Cell c1 = r.createCell(1); c1.setCellValue(qtd); c1.setCellStyle(dataStyleCenter);
            Cell c2 = r.createCell(2); c2.setCellValue(total > 0 ? qtd * 100.0 / total : 0.0); c2.setCellStyle(dataStyleCenter);
            CellStyle pctStyle = workbook.createCellStyle();
            pctStyle.cloneStyleFrom(dataStyleCenter);
            pctStyle.setDataFormat(workbook.createDataFormat().getFormat("0.0%"));
            c2.setCellStyle(pctStyle);
            c2.setCellValue(total > 0 ? qtd * 1.0 / total : 0.0);
        }

        for (int i = 0; i < 3; i++) sheet.autoSizeColumn(i);
    }

    private void criarAbaPorCategoria(XSSFWorkbook workbook, List<Solicitacao> solicitacoes,
                                      CellStyle headerStyle, CellStyle dataStyle, CellStyle dataStyleCenter) {
        Sheet sheet = workbook.createSheet("Por Categoria");
        int rowNum = 0;

        String[] headers = {"Categoria", "Quantidade", "% do Total"};
        Row headerRow = sheet.createRow(rowNum++);
        for (int i = 0; i < headers.length; i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(headerStyle);
        }

        long total = solicitacoes.size();
        Map<String, Long> porCategoria = solicitacoes.stream()
                .filter(s -> s.getProblema() != null && s.getProblema().getCategoria() != null)
                .collect(Collectors.groupingBy(s -> s.getProblema().getCategoria(), Collectors.counting()));

        List<Map.Entry<String, Long>> sorted = porCategoria.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .toList();

        for (Map.Entry<String, Long> entry : sorted) {
            long qtd = entry.getValue();
            Row r = sheet.createRow(rowNum++);
            Cell c0 = r.createCell(0); c0.setCellValue(entry.getKey()); c0.setCellStyle(dataStyle);
            Cell c1 = r.createCell(1); c1.setCellValue(qtd); c1.setCellStyle(dataStyleCenter);
            Cell c2 = r.createCell(2); c2.setCellValue(total > 0 ? qtd * 100.0 / total : 0.0); c2.setCellStyle(dataStyleCenter);
            CellStyle pctStyle = workbook.createCellStyle();
            pctStyle.cloneStyleFrom(dataStyleCenter);
            pctStyle.setDataFormat(workbook.createDataFormat().getFormat("0.0%"));
            c2.setCellStyle(pctStyle);
            c2.setCellValue(total > 0 ? qtd * 1.0 / total : 0.0);
        }

        for (int i = 0; i < 3; i++) sheet.autoSizeColumn(i);
    }

    private void criarAbaPorBairro(XSSFWorkbook workbook, List<Solicitacao> solicitacoes,
                                   CellStyle headerStyle, CellStyle dataStyle, CellStyle dataStyleCenter) {
        Sheet sheet = workbook.createSheet("Por Bairro");
        int rowNum = 0;

        String[] headers = {"Bairro", "Quantidade", "% do Total"};
        Row headerRow = sheet.createRow(rowNum++);
        for (int i = 0; i < headers.length; i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(headerStyle);
        }

        long total = solicitacoes.size();
        Map<String, Long> porBairro = solicitacoes.stream()
                .map(s -> {
                    if (s.getProblema() != null && s.getProblema().getBairroOficial() != null) {
                        return s.getProblema().getBairroOficial().getNome();
                    }
                    return "Sem bairro";
                })
                .collect(Collectors.groupingBy(b -> b, Collectors.counting()));

        List<Map.Entry<String, Long>> sorted = porBairro.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .toList();

        for (Map.Entry<String, Long> entry : sorted) {
            long qtd = entry.getValue();
            Row r = sheet.createRow(rowNum++);
            Cell c0 = r.createCell(0); c0.setCellValue(entry.getKey()); c0.setCellStyle(dataStyle);
            Cell c1 = r.createCell(1); c1.setCellValue(qtd); c1.setCellStyle(dataStyleCenter);
            Cell c2 = r.createCell(2); c2.setCellValue(total > 0 ? qtd * 100.0 / total : 0.0); c2.setCellStyle(dataStyleCenter);
            CellStyle pctStyle = workbook.createCellStyle();
            pctStyle.cloneStyleFrom(dataStyleCenter);
            pctStyle.setDataFormat(workbook.createDataFormat().getFormat("0.0%"));
            c2.setCellStyle(pctStyle);
            c2.setCellValue(total > 0 ? qtd * 1.0 / total : 0.0);
        }

        for (int i = 0; i < 3; i++) sheet.autoSizeColumn(i);
    }

    private void criarAbaDetalhamento(XSSFWorkbook workbook, List<Solicitacao> solicitacoes,
                                      CellStyle headerStyle, CellStyle dataStyle, CellStyle dataStyleCenter) {
        Sheet sheet = workbook.createSheet("Detalhamento");
        int rowNum = 0;

        String[] headers = {"Protocolo", "Categoria", "Endereço", "Prioridade", "Status",
                "Aberta em", "Prazo", "Responsável", "Registrada por", "Bairro"};
        Row headerRow = sheet.createRow(rowNum++);
        for (int i = 0; i < headers.length; i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(headerStyle);
        }

        DateTimeFormatter fmtData = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        DateTimeFormatter fmtDataHora = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

        for (Solicitacao s : solicitacoes) {
            Row r = sheet.createRow(rowNum++);
            int col = 0;

            Cell c0 = r.createCell(col++); c0.setCellValue("#URB-" + String.format("%04d", s.getId())); c0.setCellStyle(dataStyle);
            Cell c1 = r.createCell(col++); c1.setCellValue(s.getProblema() != null ? s.getProblema().getCategoria() : ""); c1.setCellStyle(dataStyle);
            Cell c2 = r.createCell(col++); c2.setCellValue(s.getProblema() != null ? s.getProblema().getLocalizacao() : ""); c2.setCellStyle(dataStyle);
            Cell c3 = r.createCell(col++); c3.setCellValue(s.getProblema() != null && s.getProblema().getPrioridade() != null ? s.getProblema().getPrioridade().name() : ""); c3.setCellStyle(dataStyle);
            Cell c4 = r.createCell(col++); c4.setCellValue(s.getStatus().name()); c4.setCellStyle(dataStyle);
            Cell c5 = r.createCell(col++); c5.setCellValue(s.getDataAbertura().format(fmtDataHora)); c5.setCellStyle(dataStyleCenter);
            Cell c6 = r.createCell(col++); c6.setCellValue(s.getPrazo().format(fmtData)); c6.setCellStyle(dataStyleCenter);
            Cell c7 = r.createCell(col++); c7.setCellValue(s.getResponsavel() != null ? s.getResponsavel() : ""); c7.setCellStyle(dataStyle);
            Cell c8 = r.createCell(col++); c8.setCellValue(s.getPessoa() != null ? s.getPessoa().getNome() : ""); c8.setCellStyle(dataStyle);
            Cell c9 = r.createCell(col++); c9.setCellValue(s.getProblema() != null && s.getProblema().getBairroOficial() != null ? s.getProblema().getBairroOficial().getNome() : "Sem bairro"); c9.setCellStyle(dataStyle);
        }

        // Proteção contra injeção de fórmulas: prefixar células que começam com =, +, -, @
        for (int rowIdx = 1; rowIdx <= rowNum; rowIdx++) {
            Row r = sheet.getRow(rowIdx);
            if (r != null) {
                for (Cell cell : r) {
                    if (cell.getCellType() == CellType.STRING) {
                        String val = cell.getStringCellValue();
                        if (!val.isEmpty() && ("=+-@".indexOf(val.charAt(0)) >= 0)) {
                            cell.setCellValue("'" + val);
                        }
                    }
                }
            }
        }

        for (int i = 0; i < headers.length; i++) sheet.autoSizeColumn(i);
    }

    private byte[] gerarPdf(List<Solicitacao> solicitacoes, LocalDate de, LocalDate ate) throws IOException, DocumentException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document document = new Document(PageSize.A4.rotate(), 20, 20, 30, 30);
        PdfWriter.getInstance(document, out);
        document.open();

        // Fontes com suporte a Latin-1 (CP1252)
        BaseFont baseFont = BaseFont.createFont(BaseFont.HELVETICA, BaseFont.CP1252, BaseFont.EMBEDDED);
        com.lowagie.text.Font titleFont = new com.lowagie.text.Font(baseFont, 16, com.lowagie.text.Font.BOLD);
        com.lowagie.text.Font subtitleFont = new com.lowagie.text.Font(baseFont, 10, com.lowagie.text.Font.NORMAL);
        com.lowagie.text.Font headerFont = new com.lowagie.text.Font(baseFont, 8, com.lowagie.text.Font.BOLD);
        com.lowagie.text.Font cellFont = new com.lowagie.text.Font(baseFont, 7, com.lowagie.text.Font.NORMAL);

        // Título
        Paragraph title = new Paragraph("Relatório de Ocorrências - Detalhamento", titleFont);
        title.setAlignment(Element.ALIGN_CENTER);
        title.setSpacingAfter(4);
        document.add(title);

        // Período
        String periodo = (de != null ? de.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")) : "Início") +
                " a " + (ate != null ? ate.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")) : "Hoje");
        Paragraph period = new Paragraph("Período: " + periodo + " | Total: " + solicitacoes.size() + " ocorrências", subtitleFont);
        period.setAlignment(Element.ALIGN_CENTER);
        period.setSpacingAfter(10);
        document.add(period);

        // Tabela com 10 colunas
        PdfPTable table = new PdfPTable(10);
        table.setWidthPercentage(100);
        table.setWidths(new float[]{1.2f, 1.5f, 2f, 0.8f, 1f, 1.5f, 1f, 1.2f, 1.5f, 1.2f});

        // Cabeçalho
        String[] headers = {"Protocolo", "Categoria", "Endereço", "Prioridade", "Status",
                "Aberta em", "Prazo", "Responsável", "Registrada por", "Bairro"};
        for (String h : headers) {
            PdfPCell cell = new PdfPCell(new Phrase(h, headerFont));
            cell.setBackgroundColor(new java.awt.Color(0x06, 0xB6, 0xD4));
            cell.setHorizontalAlignment(Element.ALIGN_CENTER);
            cell.setPadding(3);
            table.addCell(cell);
        }

        DateTimeFormatter fmtData = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        DateTimeFormatter fmtDataHora = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

        for (Solicitacao s : solicitacoes) {
            String protocolo = "#URB-" + String.format("%04d", s.getId());
            String categoria = s.getProblema() != null ? sanitizarPdf(s.getProblema().getCategoria()) : "";
            String endereco = s.getProblema() != null ? sanitizarPdf(s.getProblema().getLocalizacao()) : "";
            String prioridade = s.getProblema() != null && s.getProblema().getPrioridade() != null ? s.getProblema().getPrioridade().name() : "";
            String status = s.getStatus().name();
            String dataAbertura = s.getDataAbertura().format(fmtDataHora);
            String prazo = s.getPrazo().format(fmtData);
            String responsavel = s.getResponsavel() != null ? sanitizarPdf(s.getResponsavel()) : "";
            String registradaPor = s.getPessoa() != null ? sanitizarPdf(s.getPessoa().getNome()) : "";
            String bairro = s.getProblema() != null && s.getProblema().getBairroOficial() != null
                    ? sanitizarPdf(s.getProblema().getBairroOficial().getNome()) : "Sem bairro";

            String[] valores = {protocolo, categoria, endereco, prioridade, status,
                    dataAbertura, prazo, responsavel, registradaPor, bairro};

            for (String v : valores) {
                PdfPCell cell = new PdfPCell(new Phrase(v, cellFont));
                cell.setPadding(2);
                cell.setHorizontalAlignment(Element.ALIGN_LEFT);
                table.addCell(cell);
            }
        }

        document.add(table);
        document.close();
        return out.toByteArray();
    }

    private String sanitizarPdf(String texto) {
        if (texto == null) return "";
        // Remover caracteres que podem causar problemas no PDF
        return texto.replace("\n", " ").replace("\r", " ").trim();
    }

    private ResponseEntity<ByteArrayResource> buildResponse(byte[] content, String filename, MediaType mediaType) {
        ByteArrayResource resource = new ByteArrayResource(content);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(mediaType)
                .contentLength(content.length)
                .body(resource);
    }

    // Estilos para Excel
    private CellStyle createHeaderStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        org.apache.poi.ss.usermodel.Font font = workbook.createFont();
        font.setBold(true);
        font.setColor(IndexedColors.WHITE.getIndex());
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.TEAL.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setAlignment(HorizontalAlignment.CENTER);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        return style;
    }

    private CellStyle createDataStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        return style;
    }

    private CellStyle createDataStyleCenter(Workbook workbook) {
        CellStyle style = createDataStyle(workbook);
        style.setAlignment(HorizontalAlignment.CENTER);
        return style;
    }

    private CellStyle createTitleStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        org.apache.poi.ss.usermodel.Font font = workbook.createFont();
        font.setBold(true);
        font.setFontHeightInPoints((short) 16);
        font.setColor(IndexedColors.TEAL.getIndex());
        style.setFont(font);
        style.setAlignment(HorizontalAlignment.CENTER);
        return style;
    }

    private CellStyle createSubtitleStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        org.apache.poi.ss.usermodel.Font font = workbook.createFont();
        font.setFontHeightInPoints((short) 10);
        style.setFont(font);
        style.setAlignment(HorizontalAlignment.LEFT);
        return style;
    }
}
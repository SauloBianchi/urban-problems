package com.projeto.problemasurbanos.entity;

import java.text.Normalizer;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Campos complementares de uma ocorrencia e quais deles se aplicam a cada grupo de categoria. Nenhum e obrigatorio.
 * Categorias sem grupo, ou de grupos que nao aparecem na tabela, recebem todos os campos do morador. Os dois campos
 * "somente da equipe" valem para qualquer categoria.
 */
public enum CampoOcorrencia {
    ENDERECO_COMPLETO("enderecoCompleto", "Endereço completo", Tipo.TEXTO, false),
    DATA_INICIO("dataInicioProblema", "Desde quando acontece", Tipo.DATA, false),
    FREQUENCIA("frequencia", "Frequência", Tipo.OPCAO, false),
    NIVEL_RISCO("nivelRisco", "Nível de risco", Tipo.OPCAO, false),
    IMPACTO_CIRCULACAO("impactoCirculacao", "Impacto na circulação", Tipo.OPCAO, false),
    IMPACTO_MORADORES("impactoMoradores", "Impacto nos moradores", Tipo.OPCAO, false),
    PESSOAS_AFETADAS("pessoasAfetadas", "Pessoas afetadas", Tipo.NUMERO, false),
    IMOVEIS_ATINGIDOS("imoveisAtingidos", "Imóveis atingidos", Tipo.NUMERO, false),
    NECESSIDADE_INTERDICAO("necessidadeInterdicao", "Precisa interditar o local?", Tipo.SIM_NAO, false),
    SECRETARIA("secretariaId", "Secretaria responsável", Tipo.SECRETARIA, true),
    JUSTIFICATIVA("justificativaRecusa", "Justificativa de recusa ou cancelamento", Tipo.TEXTO_LONGO, true);

    public enum Tipo { TEXTO, TEXTO_LONGO, DATA, OPCAO, NUMERO, SIM_NAO, SECRETARIA }

    private static final Set<CampoOcorrencia> DO_MORADOR = EnumSet.range(ENDERECO_COMPLETO, NECESSIDADE_INTERDICAO);
    private static final Set<CampoOcorrencia> DA_EQUIPE = EnumSet.of(SECRETARIA, JUSTIFICATIVA);

    // vias, calcadas e sinalizacao: circulacao e risco; sem impacto nos moradores nem imoveis
    private static final Set<CampoOcorrencia> VIAS = EnumSet.of(ENDERECO_COMPLETO, DATA_INICIO, FREQUENCIA, NIVEL_RISCO, IMPACTO_CIRCULACAO,
            PESSOAS_AFETADAS, NECESSIDADE_INTERDICAO);
    // iluminacao: seguranca de quem mora perto; nao interdita nem atinge imoveis
    private static final Set<CampoOcorrencia> ILUMINACAO = EnumSet.of(ENDERECO_COMPLETO, DATA_INICIO, FREQUENCIA, NIVEL_RISCO, IMPACTO_MORADORES);
    // drenagem e arvores: risco para pessoas e imoveis, circulacao e interdicao
    private static final Set<CampoOcorrencia> RISCO_FISICO = EnumSet.of(ENDERECO_COMPLETO, DATA_INICIO, FREQUENCIA, NIVEL_RISCO, IMPACTO_CIRCULACAO,
            IMPACTO_MORADORES, PESSOAS_AFETADAS, IMOVEIS_ATINGIDOS, NECESSIDADE_INTERDICAO);
    // limpeza e espacos publicos: incomodo e circulacao
    private static final Set<CampoOcorrencia> LIMPEZA = EnumSet.of(ENDERECO_COMPLETO, DATA_INICIO, FREQUENCIA, NIVEL_RISCO, IMPACTO_CIRCULACAO, IMPACTO_MORADORES);

    private final String chave;
    private final String rotulo;
    private final Tipo tipo;
    private final boolean somenteEquipe;

    CampoOcorrencia(String chave, String rotulo, Tipo tipo, boolean somenteEquipe) {
        this.chave = chave;
        this.rotulo = rotulo;
        this.tipo = tipo;
        this.somenteEquipe = somenteEquipe;
    }

    public String getChave() { return chave; }
    public String getRotulo() { return rotulo; }
    public Tipo getTipo() { return tipo; }
    public boolean isSomenteEquipe() { return somenteEquipe; }

    /** Opcoes de um campo de escolha (valor gravado e rotulo); vazio para os demais tipos. */
    public List<String[]> opcoes() {
        return switch (this) {
            case FREQUENCIA -> Arrays.stream(FrequenciaProblema.values()).map(o -> new String[]{o.name(), o.getRotulo()}).toList();
            case NIVEL_RISCO -> Arrays.stream(NivelRisco.values()).map(o -> new String[]{o.name(), o.getRotulo()}).toList();
            case IMPACTO_CIRCULACAO -> Arrays.stream(ImpactoCirculacao.values()).map(o -> new String[]{o.name(), o.getRotulo()}).toList();
            case IMPACTO_MORADORES -> Arrays.stream(ImpactoMoradores.values()).map(o -> new String[]{o.name(), o.getRotulo()}).toList();
            default -> List.of();
        };
    }

    /** Campos que se aplicam a um grupo de categoria (o do morador mais os da equipe). */
    public static Set<CampoOcorrencia> paraGrupo(String grupo) {
        Set<CampoOcorrencia> base = switch (normalizar(grupo)) {
            case "vias publicas", "calcadas e acessibilidade", "sinalizacao e transito" -> VIAS;
            case "iluminacao" -> ILUMINACAO;
            case "drenagem", "arborizacao" -> RISCO_FISICO;
            case "limpeza urbana", "espacos publicos" -> LIMPEZA;
            default -> DO_MORADOR;
        };
        Set<CampoOcorrencia> todos = EnumSet.copyOf(base);
        todos.addAll(DA_EQUIPE);
        return todos;
    }

    private static String normalizar(String s) {
        if (s == null) {
            return "";
        }
        return Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "").trim().toLowerCase(Locale.ROOT);
    }
}

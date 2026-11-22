package com.projeto.problemasurbanos.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Catalogo ampliado de categorias de problemas urbanos, organizado em grupos. Roda a cada inicializacao e e IDEMPOTENTE:
 * cria so o que falta (por nome), preenche o grupo das categorias originais e nunca altera o que a equipe ja editou.
 * Para nao recriar uma categoria que a equipe nao quer, desative-a (nao exclua). Desligue com app.categorias.catalogo-completo=false.
 */
@Component
@Order(2)
public class CatalogoCategoriasSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(CatalogoCategoriasSeeder.class);

    // As seis categorias originais (CategoriaSeeder) ganham grupo; os nomes e codigos delas nao mudam
    private static final String[][] ORIGINAIS = {
            {"BURACO", "Vias públicas"}, {"ILUMINACAO", "Iluminação"}, {"SEMAFORO", "Sinalização e trânsito"},
            {"DESCARTE_IRREGULAR", "Limpeza urbana"}, {"QUEDA_ARVORE", "Arborização"}, {"ALAGAMENTO", "Drenagem"}
    };

    // {grupo, nome, icone}. Os icones sao nomes que o front sabe desenhar. "Descarte irregular" ja existe como categoria original
    // e "Buracos", "Árvore caída", "Alagamento" e "Semáforo defeituoso" ja sao cobertos pelas originais (Asfalto / Buraco,
    // Queda de Árvore, Alagamento / Bueiro, Semáforo / Sinalização), por isso nao ganham duplicata.
    public static final String[][] CATALOGO = {
            {"Vias públicas", "Rachaduras na via", "wrench"},
            {"Vias públicas", "Afundamento de pista", "wrench"},
            {"Vias públicas", "Erosão", "alert"},
            {"Vias públicas", "Pavimentação danificada", "wrench"},

            {"Calçadas e acessibilidade", "Calçada quebrada", "wrench"},
            {"Calçadas e acessibilidade", "Ausência de rampa", "users"},
            {"Calçadas e acessibilidade", "Desnível na calçada", "users"},
            {"Calçadas e acessibilidade", "Obstáculos na passagem da calçada", "alert"},
            {"Calçadas e acessibilidade", "Piso tátil danificado", "users"},
            {"Calçadas e acessibilidade", "Travessia inacessível", "users"},

            {"Sinalização e trânsito", "Placa danificada", "traffic"},
            {"Sinalização e trânsito", "Placa ausente", "traffic"},
            {"Sinalização e trânsito", "Faixa de pedestres apagada", "traffic"},
            {"Sinalização e trânsito", "Sinalização inadequada", "traffic"},

            {"Iluminação", "Poste apagado", "bulb"},
            {"Iluminação", "Iluminação intermitente", "bulb"},
            {"Iluminação", "Fiação exposta", "alert"},
            {"Iluminação", "Luminária danificada", "bulb"},

            {"Drenagem", "Bueiro entupido", "drop"},
            {"Drenagem", "Boca de lobo danificada", "drop"},
            {"Drenagem", "Tubulação exposta", "drop"},
            {"Drenagem", "Problemas de escoamento", "drop"},

            {"Limpeza urbana", "Lixo acumulado", "trash"},
            {"Limpeza urbana", "Entulho", "trash"},
            {"Limpeza urbana", "Terreno sujo", "trash"},
            {"Limpeza urbana", "Falta de limpeza em espaço público", "trash"},

            {"Arborização", "Galhos perigosos", "tree"},
            {"Arborização", "Necessidade de poda", "tree"},
            {"Arborização", "Árvore obstruindo passagem", "tree"},
            {"Arborização", "Raízes danificando calçadas", "tree"},

            {"Meio ambiente", "Esgoto a céu aberto", "drop"},
            {"Meio ambiente", "Poluição de córregos", "drop"},
            {"Meio ambiente", "Mau cheiro", "alert"},
            {"Meio ambiente", "Queimada irregular", "alert"},
            {"Meio ambiente", "Contaminação ambiental", "alert"},

            {"Transporte público", "Ponto de ônibus danificado", "building"},
            {"Transporte público", "Abrigo de ônibus quebrado", "building"},
            {"Transporte público", "Falta de acessibilidade no transporte público", "users"},
            {"Transporte público", "Informações incorretas no ponto de ônibus", "map"},
            {"Transporte público", "Estrutura inadequada no transporte público", "building"},

            {"Espaços públicos", "Praça abandonada", "tree"},
            {"Espaços públicos", "Banco de praça quebrado", "building"},
            {"Espaços públicos", "Brinquedo de praça danificado", "building"},
            {"Espaços públicos", "Academia ao ar livre danificada", "building"},
            {"Espaços públicos", "Equipamento público deteriorado", "building"},

            {"Saneamento", "Vazamento de água", "drop"},
            {"Saneamento", "Rede de esgoto danificada", "drop"},
            {"Saneamento", "Tampa de inspeção quebrada", "alert"},
            {"Saneamento", "Vazamento em tubulação", "drop"},

            {"Segurança e patrimônio público", "Imóvel abandonado", "building"},
            {"Segurança e patrimônio público", "Estrutura com risco de desabamento", "shield"},
            {"Segurança e patrimônio público", "Vandalismo", "shield"},
            {"Segurança e patrimônio público", "Patrimônio público danificado", "shield"},
            {"Segurança e patrimônio público", "Situação de risco em área pública", "shield"}
    };

    private final CategoriaService categoriaService;
    private final boolean ativo;

    public CatalogoCategoriasSeeder(CategoriaService categoriaService,
                                    @Value("${app.categorias.catalogo-completo:true}") boolean ativo) {
        this.categoriaService = categoriaService;
        this.ativo = ativo;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!ativo) {
            return;
        }
        int criadas = aplicarCatalogo();
        if (criadas > 0) {
            log.info("Catalogo de categorias: {} categoria(s) nova(s) adicionada(s).", criadas);
        }
    }

    /** @return quantas categorias foram criadas nesta execucao (0 quando o catalogo ja estava completo) */
    public int aplicarCatalogo() {
        for (String[] original : ORIGINAIS) {
            categoriaService.agruparSeVazio(original[0], original[1]);
        }
        int criadas = 0;
        for (String[] item : CATALOGO) {
            if (categoriaService.garantirNoCatalogo(item[0], item[1], item[2])) {
                criadas++;
            }
        }
        return criadas;
    }
}

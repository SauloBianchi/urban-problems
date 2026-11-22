package com.projeto.problemasurbanos.service;

import com.projeto.problemasurbanos.entity.Categoria;
import com.projeto.problemasurbanos.entity.ServicoPublico;
import com.projeto.problemasurbanos.repository.CategoriaRepository;
import com.projeto.problemasurbanos.repository.ServicoPublicoRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Catalogo inicial de servicos publicos. IDEMPOTENTE: cria so o que falta (por nome) e nunca altera o que a equipe editou;
 * para nao recriar um servico, desative-o (nao exclua). Os textos sao orientacoes GENERICAS, sem prazos nem telefones:
 * a prefeitura deve revisa-los. Desligue com app.servicos.catalogo=false.
 */
@Component
@Order(3)
public class ServicoPublicoSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(ServicoPublicoSeeder.class);

    // {nome, descricao, requisitos, informacoes necessarias, orientacoes, categoria (codigo ou nome), grupo}
    public static final String[][] CATALOGO = {
            {"Coleta de entulho", "Retirada de entulho, restos de obra e objetos volumosos deixados em vias, calçadas e áreas públicas.",
                    "Indicar o local exato onde o material está.", "Endereço ou ponto de referência, tipo e volume aproximado do material e uma foto do local.",
                    "Não queime nem espalhe o material. Acompanhe o andamento pelo número da ocorrência.", "Entulho", "Limpeza urbana"},
            {"Poda de árvores", "Poda de galhos que ameaçam pessoas, fiação ou imóveis, ou que obstruem a passagem.",
                    "A árvore deve estar em área pública (rua, calçada ou praça).", "Endereço, localização da árvore e uma foto mostrando o galho ou o problema.",
                    "Não pode a árvore por conta própria quando houver fiação por perto.", "Necessidade de poda", "Arborização"},
            {"Limpeza de terrenos", "Solicitação de limpeza de terrenos sujos ou com mato alto que prejudiquem a vizinhança.",
                    "Informar o endereço do terreno.", "Endereço, situação do terreno (mato alto, lixo, entulho) e uma foto.",
                    "Se o terreno for particular, a prefeitura pode notificar o proprietário.", "Terreno sujo", "Limpeza urbana"},
            {"Manutenção de vias e calçadas", "Reparo de buracos, pavimento danificado e calçadas quebradas ou com desnível.",
                    "Informar o local exato do dano.", "Endereço, tamanho aproximado do dano e uma foto que mostre o risco.",
                    "Sinalize o local, se puder, e evite o trecho até o reparo.", "Pavimentação danificada", "Vias públicas"},
            {"Iluminação pública", "Conserto de postes apagados, luminárias danificadas e iluminação intermitente.",
                    "Informar o poste ou o trecho afetado.", "Endereço, número do poste (se houver), se está apagado ou piscando e, se possível, uma foto.",
                    "Fio caído ou exposto é perigoso: mantenha distância e registre como prioridade alta.", "ILUMINACAO", "Iluminação"},
            {"Bueiros e drenagem", "Limpeza e conserto de bueiros, bocas de lobo e redes de escoamento de água.",
                    "Informar o ponto exato do bueiro ou do alagamento.", "Endereço, o que está acontecendo (entupido, quebrado, transbordando) e uma foto.",
                    "Evite jogar lixo nas ruas: ele entope a drenagem.", "Bueiro entupido", "Drenagem"},
            {"Praças e áreas verdes", "Conservação de praças, jardins e áreas verdes públicas.",
                    "Informar a praça ou a área.", "Nome da praça ou endereço, o problema encontrado e uma foto.",
                    "Equipamentos quebrados oferecem risco: afaste crianças do local.", "Praça abandonada", "Espaços públicos"},
            {"Fiscalização de terrenos", "Pedido de fiscalização de terrenos e imóveis abandonados ou com irregularidades.",
                    "Informar o endereço do imóvel ou do terreno.", "Endereço, descrição da irregularidade e uma foto.",
                    "A fiscalização avalia o caso e pode notificar o responsável pelo imóvel.", "Imóvel abandonado", "Segurança e patrimônio público"},
            {"Equipamentos públicos", "Manutenção de equipamentos públicos (bancos, brinquedos, academias ao ar livre, abrigos).",
                    "Informar o equipamento e onde ele fica.", "Nome do local, qual equipamento está danificado e uma foto.",
                    "Evite usar o equipamento danificado até a manutenção.", "Equipamento público deteriorado", "Espaços públicos"}
    };

    private final ServicoPublicoRepository servicoRepository;
    private final CategoriaRepository categoriaRepository;
    private final boolean ativo;

    public ServicoPublicoSeeder(ServicoPublicoRepository servicoRepository, CategoriaRepository categoriaRepository,
                                @Value("${app.servicos.catalogo:true}") boolean ativo) {
        this.servicoRepository = servicoRepository;
        this.categoriaRepository = categoriaRepository;
        this.ativo = ativo;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!ativo) {
            return;
        }
        int criados = aplicarCatalogo();
        if (criados > 0) {
            log.info("Catalogo de servicos publicos: {} servico(s) novo(s) adicionado(s).", criados);
        }
    }

    /** @return quantos servicos foram criados nesta execucao (0 quando o catalogo ja estava completo) */
    @Transactional
    public int aplicarCatalogo() {
        int criados = 0;
        for (String[] item : CATALOGO) {
            if (servicoRepository.existsByNomeIgnoreCase(item[0])) {
                continue;
            }
            ServicoPublico s = new ServicoPublico();
            s.setNome(item[0]);
            s.setDescricao(item[1]);
            s.setRequisitos(item[2]);
            s.setInformacoesNecessarias(item[3]);
            s.setOrientacoes(item[4]);
            // a categoria so e ligada se existir (por codigo ou nome); senao o registro destaca apenas o grupo
            s.setCategoriaCodigo(categoriaRepository.findByCodigo(item[5]).or(() -> categoriaRepository.findByNomeIgnoreCase(item[5]))
                    .map(Categoria::getCodigo).orElse(null));
            s.setGrupoCategoria(item[6]);
            servicoRepository.save(s);
            criados++;
        }
        return criados;
    }
}

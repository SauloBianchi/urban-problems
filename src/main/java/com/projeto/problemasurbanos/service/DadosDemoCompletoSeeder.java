package com.projeto.problemasurbanos.service;

import com.lowagie.text.Document;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfWriter;
import com.projeto.problemasurbanos.dto.AtividadeRequestDTO;
import com.projeto.problemasurbanos.dto.AvisoRequestDTO;
import com.projeto.problemasurbanos.dto.EquipamentoRequestDTO;
import com.projeto.problemasurbanos.dto.FiscalizacaoRequestDTO;
import com.projeto.problemasurbanos.dto.FiscalizacaoResultadoDTO;
import com.projeto.problemasurbanos.dto.FuncionarioRequestDTO;
import com.projeto.problemasurbanos.dto.InfraestruturaRequestDTO;
import com.projeto.problemasurbanos.dto.IntervencaoRequestDTO;
import com.projeto.problemasurbanos.dto.ObraAtualizacaoRequestDTO;
import com.projeto.problemasurbanos.dto.ObraRequestDTO;
import com.projeto.problemasurbanos.dto.OcorrenciaDetalheRequestDTO;
import com.projeto.problemasurbanos.dto.PessoaRequestDTO;
import com.projeto.problemasurbanos.dto.SecretariaRequestDTO;
import com.projeto.problemasurbanos.dto.UsoMaterialRequestDTO;
import com.projeto.problemasurbanos.entity.AtividadeProgramada;
import com.projeto.problemasurbanos.entity.Bairro;
import com.projeto.problemasurbanos.entity.CampoOcorrencia;
import com.projeto.problemasurbanos.entity.Categoria;
import com.projeto.problemasurbanos.entity.CategoriaArquivo;
import com.projeto.problemasurbanos.entity.CategoriaAviso;
import com.projeto.problemasurbanos.entity.CategoriaEquipamento;
import com.projeto.problemasurbanos.entity.Conservacao;
import com.projeto.problemasurbanos.entity.Equipe;
import com.projeto.problemasurbanos.entity.FrequenciaProblema;
import com.projeto.problemasurbanos.entity.ImpactoCirculacao;
import com.projeto.problemasurbanos.entity.ImpactoMoradores;
import com.projeto.problemasurbanos.entity.NivelRisco;
import com.projeto.problemasurbanos.entity.Obra;
import com.projeto.problemasurbanos.entity.Pessoa;
import com.projeto.problemasurbanos.entity.Prioridade;
import com.projeto.problemasurbanos.entity.ResultadoFiscalizacao;
import com.projeto.problemasurbanos.entity.Secretaria;
import com.projeto.problemasurbanos.entity.SituacaoAtividade;
import com.projeto.problemasurbanos.entity.Solicitacao;
import com.projeto.problemasurbanos.entity.StatusObra;
import com.projeto.problemasurbanos.entity.TipoAtividade;
import com.projeto.problemasurbanos.entity.TipoInfraestrutura;
import com.projeto.problemasurbanos.entity.TipoIntervencao;
import com.projeto.problemasurbanos.entity.TipoIrregularidade;
import com.projeto.problemasurbanos.repository.ArquivoRepository;
import com.projeto.problemasurbanos.repository.AtividadeProgramadaRepository;
import com.projeto.problemasurbanos.repository.AvisoRepository;
import com.projeto.problemasurbanos.repository.BairroRepository;
import com.projeto.problemasurbanos.repository.CategoriaRepository;
import com.projeto.problemasurbanos.repository.EquipamentoRepository;
import com.projeto.problemasurbanos.repository.EquipeRepository;
import com.projeto.problemasurbanos.repository.FiscalizacaoRepository;
import com.projeto.problemasurbanos.repository.FuncionarioRepository;
import com.projeto.problemasurbanos.repository.InfraestruturaRepository;
import com.projeto.problemasurbanos.repository.IntervencaoRepository;
import com.projeto.problemasurbanos.repository.ObraRepository;
import com.projeto.problemasurbanos.repository.OcorrenciaDetalheRepository;
import com.projeto.problemasurbanos.repository.PessoaRepository;
import com.projeto.problemasurbanos.repository.SecretariaRepository;
import com.projeto.problemasurbanos.repository.SolicitacaoRepository;
import com.projeto.problemasurbanos.repository.UsoMaterialRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.function.IntConsumer;

/**
 * Seed de demonstracao COMPLETO: preenche as telas que o seed basico e o de volume deixam vazias (secretarias,
 * funcionarios, equipamentos, obras, programacao, infraestrutura, intervencoes, vistorias, materiais, detalhes das
 * ocorrencias, avisos e documentos), para a apresentacao ter exemplo em todo o menu.
 *
 * Tudo passa pelos SERVICOS reais (as regras de negocio valem). Cada modulo e cada item rodam em try/catch proprio:
 * uma falha registra um aviso e o resto segue. Cada modulo e idempotente (so cria se o repositorio dele estiver vazio),
 * entao rodar duas vezes nao duplica. Os dados saem sempre iguais (Random com semente fixa).
 *
 * Desligar so este seed: app.seed.completo=false. Todos os seeds: app.seed.ativo=false.
 */
@Component
@Order(4) // depois do DadosDemoSeeder (2) e do DadosDemoVolumeSeeder (3)
@ConditionalOnProperty(name = "app.seed.ativo", havingValue = "true", matchIfMissing = true)
public class DadosDemoCompletoSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DadosDemoCompletoSeeder.class);

    private static final String DOMINIO_EQUIPE = "@prefeitura.exemplo.com";

    private static final String[] RUAS = {
            "Rua das Acácias", "Rua dos Ipês", "Rua das Palmeiras", "Av. Central", "Av. Principal",
            "Rua do Comércio", "Rua da Igreja", "Rua São João", "Rua Dom Pedro", "Av. Independência",
            "Rua das Flores", "Rua dos Jacarandás", "Rua Sete de Setembro", "Av. Brasil", "Rua XV de Novembro",
            "Rua da Liberdade", "Rua do Rosário", "Rua Tiradentes", "Rua Duque de Caxias", "Av. Getúlio Vargas"
    };

    // sigla, nome, descricao, responsavel, e-mail, telefone
    private static final String[][] SECRETARIAS = {
            {"SEOINF", "Secretaria de Obras e Infraestrutura",
                    "Cuida de obras, pavimentação, drenagem e da manutenção das vias e dos prédios públicos.",
                    "Eng. Marcos Teixeira", "obras@prefeitura.exemplo.com", "(11) 3000-1001"},
            {"SEMA", "Secretaria do Meio Ambiente",
                    "Responsável por arborização, parques, poda, descarte irregular e licenciamento ambiental.",
                    "Bióloga Helena Prado", "meioambiente@prefeitura.exemplo.com", "(11) 3000-1002"},
            {"SEMOB", "Secretaria de Mobilidade e Trânsito",
                    "Semáforos, sinalização, transporte coletivo, ciclovias e fiscalização de trânsito.",
                    "Carlos Eduardo Lemos", "transito@prefeitura.exemplo.com", "(11) 3000-1003"},
            {"SEIP", "Secretaria de Iluminação Pública",
                    "Manutenção e expansão da rede de iluminação pública da cidade.",
                    "Eng. Paula Ribeiro", "iluminacao@prefeitura.exemplo.com", "(11) 3000-1004"},
            {"SESAN", "Secretaria de Saneamento e Drenagem",
                    "Galerias pluviais, bueiros, alagamentos e limpeza de córregos.",
                    "Eng. Roberto Falcão", "saneamento@prefeitura.exemplo.com", "(11) 3000-1005"},
            {"SESAU", "Secretaria de Saúde",
                    "Unidades básicas de saúde, vigilância sanitária e campanhas de saúde pública.",
                    "Dra. Ana Beatriz Moraes", "saude@prefeitura.exemplo.com", "(11) 3000-1006"},
            {"SEDUC", "Secretaria de Educação",
                    "Escolas municipais, creches e programas educacionais.",
                    "Prof. Fernando Alencar", "educacao@prefeitura.exemplo.com", "(11) 3000-1007"}
    };

    // nome, usuario do e-mail, cargo
    private static final String[][] FUNCIONARIOS = {
            {"Renato Duarte", "renato.duarte", "Engenheiro civil"},
            {"Luciana Prado", "luciana.prado", "Técnica de obras"},
            {"Márcio Andrade", "marcio.andrade", "Encarregado de campo"},
            {"Sandra Vieira", "sandra.vieira", "Fiscal de posturas"},
            {"Eduardo Nogueira", "eduardo.nogueira", "Eletricista"},
            {"Tatiane Moura", "tatiane.moura", "Agente de zeladoria"},
            {"Rogério Campos", "rogerio.campos", "Operador de máquinas"},
            {"Priscila Barros", "priscila.barros", "Arquiteta urbanista"}
    };

    // nome, endereco, horario, informacoes, sigla da secretaria (2 por categoria, na ordem de CategoriaEquipamento)
    private static final String[][] EQUIPAMENTOS = {
            {"Praça da Matriz", "Praça da Matriz, s/n", "Aberta 24 horas", "Praça central com coreto, bancos e área de convivência.", "SEOINF"},
            {"Praça Tiradentes", "Rua Tiradentes, 200", "Aberta 24 horas", "Praça com playground e quiosque de leitura.", "SEMA"},
            {"Parque Municipal das Águas", "Av. Brasil, 1500", "Diariamente, das 6h às 20h", "Parque com lago, pista de caminhada e área de piquenique.", "SEMA"},
            {"Parque Linear do Ribeirão", "Rua das Palmeiras, 80", "Diariamente, das 6h às 19h", "Trilha ao longo do ribeirão com ciclovia e bancos.", "SEMA"},
            {"EMEF Professora Helena Silva", "Rua dos Ipês, 340", "Segunda a sexta, das 7h às 17h", "Escola de ensino fundamental com 480 alunos.", "SEDUC"},
            {"EMEI Pequeno Aprendiz", "Rua das Flores, 90", "Segunda a sexta, das 7h às 18h", "Escola de educação infantil com sala de leitura.", "SEDUC"},
            {"UBS Jardim das Flores", "Rua das Flores, 410", "Segunda a sexta, das 7h às 17h", "Atendimento clínico, vacinação e pré-natal.", "SESAU"},
            {"UBS Vila Nova", "Av. Independência, 720", "Segunda a sexta, das 7h às 19h", "Clínica da família com equipe de saúde bucal.", "SESAU"},
            {"Terminal Urbano Central", "Av. Central, 10", "Diariamente, das 5h às 23h", "Terminal com 12 plataformas e bicicletário.", "SEMOB"},
            {"Ponto de Ônibus da Av. Principal", "Av. Principal, 880", "Diariamente, das 5h às 23h", "Ponto com abrigo e painel de horários.", "SEMOB"},
            {"Quadra Poliesportiva do Bairro Norte", "Rua do Comércio, 55", "Diariamente, das 7h às 22h", "Quadra coberta com arquibancada e vestiários.", "SEOINF"},
            {"Ginásio Municipal Raul Pompeia", "Rua Dom Pedro, 300", "Diariamente, das 8h às 22h", "Ginásio para 1.200 pessoas, sede dos jogos escolares.", "SEOINF"},
            {"Academia ao Ar Livre da Praça Sul", "Rua da Liberdade, 120", "Aberta 24 horas", "Oito aparelhos de ginástica ao ar livre.", "SEMA"},
            {"Academia ao Ar Livre do Parque das Águas", "Av. Brasil, 1500", "Diariamente, das 6h às 20h", "Circuito de exercícios ao lado da pista de caminhada.", "SEMA"},
            {"Paço Municipal", "Praça da Matriz, 1", "Segunda a sexta, das 8h às 17h", "Sede da prefeitura e do atendimento ao cidadão.", "SEOINF"},
            {"Centro Administrativo Municipal", "Rua XV de Novembro, 600", "Segunda a sexta, das 8h às 17h", "Reúne as secretarias e o protocolo geral.", "SEOINF"},
            {"Área de Lazer Beira-Rio", "Rua do Rosário, 15", "Aberta 24 horas", "Área com churrasqueiras públicas e quadras de areia.", "SEMA"},
            {"Pista de Caminhada do Lago", "Rua Sete de Setembro, 900", "Diariamente, das 5h às 21h", "Pista de 2,4 km ao redor do lago, com iluminação.", "SEMA"},
            {"Mercado Municipal", "Rua do Comércio, 300", "Terça a domingo, das 6h às 16h", "Feira coberta com 60 bancas de produtores locais.", "SEOINF"},
            {"Biblioteca Pública Municipal", "Rua da Igreja, 45", "Segunda a sábado, das 9h às 18h", "Acervo de 25 mil volumes e sala de estudos.", "SEDUC"}
    };

    // titulo, descricao, status final, inicio (dias a partir de hoje), previsao (dias a partir de hoje), sigla, endereco
    private static final String[][] OBRAS = {
            {"Recapeamento da Av. Central", "Fresagem e novo asfalto em 2,8 km da avenida, com sinalização horizontal.", "EM_ANDAMENTO", "-35", "25", "SEOINF", "Av. Central"},
            {"Ciclovia da Av. Independência", "Construção de 3 km de ciclovia bidirecional com sinalização e iluminação.", "EM_ANDAMENTO", "-80", "-6", "SEMOB", "Av. Independência"},
            {"Revitalização da Praça Tiradentes", "Novo piso, bancos, paisagismo e playground acessível.", "CONCLUIDA", "-130", "-40", "SEOINF", "Rua Tiradentes, 200"},
            {"Troca de luminárias LED no Centro", "Substituição de 420 luminárias por LED nas ruas do Centro.", "CONCLUIDA", "-95", "-30", "SEIP", "Rua do Comércio"},
            {"Reforma da UBS Vila Nova", "Reforma geral, nova sala de vacina e acessibilidade.", "PLANEJADA", "20", "140", "SESAU", "Av. Independência, 720"},
            {"Galeria de águas pluviais da Rua dos Ipês", "Nova galeria de 650 m para acabar com o alagamento da rua.", "PLANEJADA", "45", "200", "SESAN", "Rua dos Ipês"},
            {"Contenção de encosta no Bairro Norte", "Muro de arrimo e drenagem em trecho com risco de deslizamento.", "SUSPENSA", "-60", "50", "SEOINF", "Rua do Rosário"},
            {"Ampliação da EMEF Helena Silva", "Construção de quatro novas salas e uma quadra coberta.", "SUSPENSA", "-100", "70", "SEDUC", "Rua dos Ipês, 340"},
            {"Mirante do Parque Linear", "Construção de um mirante de madeira sobre o ribeirão.", "CANCELADA", "30", "120", "SEMA", "Rua das Palmeiras, 80"},
            {"Passarela sobre o Ribeirão", "Passarela de pedestres ligando os dois lados do ribeirão.", "CANCELADA", "-45", "60", "SEOINF", "Rua das Palmeiras"}
    };

    private static final String[] ANDAMENTO_OBRA = {
            "Mobilização da equipe e instalação do canteiro de obras concluídas.",
            "Etapa de preparação do terreno finalizada, cerca de 30% da obra executada.",
            "Serviços avançam dentro do cronograma, cerca de 65% da obra executada.",
            "Acabamentos em andamento, cerca de 90% da obra executada."
    };

    // titulo por tipo de atividade (linha = TipoAtividade) e posicao (coluna = i / 6)
    private static final String[][] TITULOS_ATIVIDADE = {
            {"Poda de árvores na Av. Brasil", "Poda preventiva na Rua das Acácias", "Poda de árvores na Praça da Matriz"},
            {"Limpeza de bueiros no Centro", "Limpeza do Ribeirão Santa Clara", "Mutirão de limpeza do Parque Linear"},
            {"Tapa-buracos na Av. Central", "Recomposição de asfalto na Rua dos Ipês", "Sinalização horizontal na Av. Principal"},
            {"Manutenção da Praça Tiradentes", "Pintura dos brinquedos da Praça Sul", "Reforma dos bancos da Praça da Matriz"},
            {"Inspeção das pontes do Ribeirão", "Vistoria das calçadas do Centro", "Inspeção de semáforos da Av. Independência"},
            {"Campanha de vacinação itinerante", "Feira de serviços ao cidadão", "Atendimento do Dia da Cidade"}
    };

    private static final String[] DESCRICAO_INFRA = {
            "Poste de iluminação pública com luminária LED.",
            "Bueiro de captação de águas pluviais.",
            "Trecho de via com pavimento asfáltico.",
            "Calçada com piso podotátil.",
            "Praça com mobiliário urbano.",
            "Ponto de parada do transporte coletivo.",
            "Área pública de uso comum.",
            "Equipamento municipal de atendimento."
    };

    private static final String[] DESCRICAO_INTERVENCAO = {
            "Manutenção preventiva realizada pela equipe de campo, sem pendências.",
            "Reparo executado após vistoria; material reposto e área limpa.",
            "Inspeção de rotina com registro fotográfico e laudo curto.",
            "Substituição da peça danificada por uma nova, com teste de funcionamento."
    };

    private static final String[] DESCRICAO_IRREGULARIDADE = {
            "Obra sem alvará de construção visível e com material ocupando o passeio.",
            "Terreno com mato alto e acúmulo de entulho, com risco de proliferação de insetos.",
            "Ocupação de calçada por mercadorias e mesas, impedindo a passagem de pedestres.",
            "Calçada fora do padrão, com degraus e desnível acima do permitido.",
            "Descarte irregular de entulho e lixo doméstico em área pública.",
            "Reclamação de som alto após o horário permitido em estabelecimento comercial.",
            "Situação irregular diversa, identificada durante a ronda de fiscalização."
    };

    private static final String[] FISCAIS = {"Sandra Vieira", "Renato Duarte", "Márcio Andrade", "Priscila Barros"};

    // material, unidade, custo unitario
    private static final String[][] MATERIAIS = {
            {"Cimento CP-II (saco de 50 kg)", "saco", "32.90"},
            {"Areia média", "m³", "110.00"},
            {"Brita 1", "m³", "125.00"},
            {"Massa asfáltica CBUQ", "t", "410.00"},
            {"Lâmpada LED 100 W", "un", "189.90"},
            {"Cabo elétrico 10 mm²", "m", "7.50"},
            {"Tinta de sinalização viária", "L", "46.00"},
            {"Tubo PVC 200 mm", "m", "58.00"},
            {"Concreto usinado fck 25", "m³", "520.00"},
            {"Tinta acrílica", "L", "38.50"}
    };

    private static final String[] SIGLAS_DETALHE = {"SEOINF", "SEIP", "SEMOB", "SESAN", "SEMA"};

    // titulo, descricao, categoria, publicado, inicio (dias a partir de hoje), fim (dias, "" = sem fim), quantos bairros, indice da obra (-1 = nenhuma)
    private static final Object[][] AVISOS = {
            {"Interdição da Av. Central para recapeamento", "A Av. Central ficará interditada em trechos alternados durante o recapeamento. Use as ruas paralelas.", CategoriaAviso.INTERDICAO_RUA, true, -5, 12, 1, 0},
            {"Obras na Av. Independência", "Obras da ciclovia podem reduzir a faixa de rolamento em horários de pico.", CategoriaAviso.OBRAS, true, -20, 40, 1, 1},
            {"Desvio de trânsito na Rua das Palmeiras", "O trânsito será desviado pela Rua Dom Pedro por causa de serviços de drenagem.", CategoriaAviso.TRANSITO, true, 3, 10, 1, -1},
            {"Interrupção no abastecimento de água no Bairro Norte", "Manutenção na rede deixará o abastecimento interrompido das 9h às 15h.", CategoriaAviso.INTERRUPCAO_SERVICO, true, -1, 1, 1, -1},
            {"Mutirão de limpeza do Ribeirão", "Participe do mutirão de limpeza do Ribeirão. Luvas e sacos serão fornecidos.", CategoriaAviso.LIMPEZA_PROGRAMADA, true, 7, 7, 0, -1},
            {"Manutenção da iluminação do Parque Linear", "Serviço de troca de lâmpadas e reparo de postes concluído.", CategoriaAviso.MANUTENCAO, true, -30, -20, 1, -1},
            {"Alerta de chuvas fortes", "A Defesa Civil prevê chuvas fortes. Evite áreas de alagamento e acompanhe os avisos.", CategoriaAviso.EMERGENCIA, true, -2, 2, 0, -1},
            {"Calendário de coleta de lixo", "Consulte os dias de coleta comum e seletiva no seu bairro.", CategoriaAviso.GERAL, true, -60, null, 0, -1},
            {"Poda programada de árvores no Centro", "A equipe fará a poda de árvores nas ruas do Centro nos próximos dias.", CategoriaAviso.LIMPEZA_PROGRAMADA, false, 15, null, 1, -1},
            {"Fechamento temporário da ponte do Ribeirão", "A ponte ficou fechada para vistoria estrutural e já foi reaberta.", CategoriaAviso.INTERDICAO_RUA, true, -45, -35, 1, -1},
            {"Nova lombada na Rua dos Ipês", "Será instalada uma lombada para reduzir a velocidade em frente à escola.", CategoriaAviso.TRANSITO, false, 10, null, 1, -1},
            {"Revisão da iluminação no Setor Leste", "A equipe fará a revisão da iluminação pública do Setor Leste.", CategoriaAviso.MANUTENCAO, true, 20, 30, 1, -1}
    };

    private final SecretariaService secretariaService;
    private final SecretariaRepository secretariaRepository;
    private final BairroRepository bairroRepository;
    private final EquipeRepository equipeRepository;
    private final PessoaService pessoaService;
    private final PessoaRepository pessoaRepository;
    private final FuncionarioService funcionarioService;
    private final FuncionarioRepository funcionarioRepository;
    private final EquipamentoService equipamentoService;
    private final EquipamentoRepository equipamentoRepository;
    private final ObraService obraService;
    private final ObraRepository obraRepository;
    private final ProgramacaoService programacaoService;
    private final AtividadeProgramadaRepository atividadeRepository;
    private final InfraestruturaService infraestruturaService;
    private final InfraestruturaRepository infraestruturaRepository;
    private final IntervencaoService intervencaoService;
    private final IntervencaoRepository intervencaoRepository;
    private final FiscalizacaoService fiscalizacaoService;
    private final FiscalizacaoRepository fiscalizacaoRepository;
    private final UsoMaterialService usoMaterialService;
    private final UsoMaterialRepository usoMaterialRepository;
    private final OcorrenciaDetalheService detalheService;
    private final OcorrenciaDetalheRepository detalheRepository;
    private final AvisoService avisoService;
    private final AvisoRepository avisoRepository;
    private final DocumentoService documentoService;
    private final ArquivoRepository arquivoRepository;
    private final SolicitacaoRepository solicitacaoRepository;
    private final CategoriaRepository categoriaRepository;
    private final String emailAutor;
    private final String senha;
    private final double latitude;
    private final double longitude;
    private boolean completo;

    private final Random rnd = new Random(42);
    private List<Bairro> bairrosAtivos = new ArrayList<>();
    private List<Equipe> equipesAtivas = new ArrayList<>();
    private Map<String, Long> secretariaPorSigla = new HashMap<>();
    private final Map<Long, Long> ocorrenciaPorInfra = new HashMap<>();

    public DadosDemoCompletoSeeder(SecretariaService secretariaService, SecretariaRepository secretariaRepository,
                                   BairroRepository bairroRepository, EquipeRepository equipeRepository,
                                   PessoaService pessoaService, PessoaRepository pessoaRepository,
                                   FuncionarioService funcionarioService, FuncionarioRepository funcionarioRepository,
                                   EquipamentoService equipamentoService, EquipamentoRepository equipamentoRepository,
                                   ObraService obraService, ObraRepository obraRepository,
                                   ProgramacaoService programacaoService, AtividadeProgramadaRepository atividadeRepository,
                                   InfraestruturaService infraestruturaService, InfraestruturaRepository infraestruturaRepository,
                                   IntervencaoService intervencaoService, IntervencaoRepository intervencaoRepository,
                                   FiscalizacaoService fiscalizacaoService, FiscalizacaoRepository fiscalizacaoRepository,
                                   UsoMaterialService usoMaterialService, UsoMaterialRepository usoMaterialRepository,
                                   OcorrenciaDetalheService detalheService, OcorrenciaDetalheRepository detalheRepository,
                                   AvisoService avisoService, AvisoRepository avisoRepository,
                                   DocumentoService documentoService, ArquivoRepository arquivoRepository,
                                   SolicitacaoRepository solicitacaoRepository, CategoriaRepository categoriaRepository,
                                   @Value("${app.admins:}") String admins,
                                   @Value("${app.seed.senha:Demo@1234}") String senha,
                                   @Value("${app.seed.latitude:-23.5505}") double latitude,
                                   @Value("${app.seed.longitude:-46.6333}") double longitude,
                                   @Value("${app.seed.completo:true}") boolean completo) {
        this.secretariaService = secretariaService;
        this.secretariaRepository = secretariaRepository;
        this.bairroRepository = bairroRepository;
        this.equipeRepository = equipeRepository;
        this.pessoaService = pessoaService;
        this.pessoaRepository = pessoaRepository;
        this.funcionarioService = funcionarioService;
        this.funcionarioRepository = funcionarioRepository;
        this.equipamentoService = equipamentoService;
        this.equipamentoRepository = equipamentoRepository;
        this.obraService = obraService;
        this.obraRepository = obraRepository;
        this.programacaoService = programacaoService;
        this.atividadeRepository = atividadeRepository;
        this.infraestruturaService = infraestruturaService;
        this.infraestruturaRepository = infraestruturaRepository;
        this.intervencaoService = intervencaoService;
        this.intervencaoRepository = intervencaoRepository;
        this.fiscalizacaoService = fiscalizacaoService;
        this.fiscalizacaoRepository = fiscalizacaoRepository;
        this.usoMaterialService = usoMaterialService;
        this.usoMaterialRepository = usoMaterialRepository;
        this.detalheService = detalheService;
        this.detalheRepository = detalheRepository;
        this.avisoService = avisoService;
        this.avisoRepository = avisoRepository;
        this.documentoService = documentoService;
        this.arquivoRepository = arquivoRepository;
        this.solicitacaoRepository = solicitacaoRepository;
        this.categoriaRepository = categoriaRepository;
        this.emailAutor = primeiroEmail(admins);
        this.senha = senha;
        this.latitude = latitude;
        this.longitude = longitude;
        this.completo = completo;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            popular();
        } catch (Exception e) {
            // o seed de demonstracao nunca pode impedir a aplicacao de subir
            log.warn("Seed completo interrompido: {}", e.getMessage());
        }
    }

    public void popular() {
        if (!completo) {
            log.info("Seed completo desligado (app.seed.completo=false).");
            return;
        }
        carregarReferencias();
        modulo("secretarias", this::seedSecretarias);
        carregarReferencias();
        modulo("funcionarios", this::seedFuncionarios);
        modulo("equipamentos", this::seedEquipamentos);
        modulo("obras", this::seedObras);
        modulo("programacao", this::seedProgramacao);
        modulo("infraestrutura", this::seedInfraestrutura);
        modulo("vinculos-infraestrutura", this::seedVinculosInfra);
        modulo("intervencoes", this::seedIntervencoes);
        modulo("fiscalizacoes", this::seedFiscalizacoes);
        modulo("materiais", this::seedMateriais);
        modulo("detalhes-ocorrencia", this::seedDetalhes);
        modulo("avisos", this::seedAvisos);
        modulo("documentos", this::seedDocumentos);
        log.info("Seed completo concluído: secretarias={}, funcionarios={}, equipamentos={}, obras={}, atividades={}, "
                        + "infraestruturas={}, intervencoes={}, fiscalizacoes={}, materiais={}, detalhes={}, avisos={}, documentos={}",
                secretariaRepository.count(), funcionarioRepository.count(), equipamentoRepository.count(),
                obraRepository.count(), atividadeRepository.count(), infraestruturaRepository.count(),
                intervencaoRepository.count(), fiscalizacaoRepository.count(), usoMaterialRepository.count(),
                detalheRepository.count(), avisoRepository.count(), arquivoRepository.count());
    }

    // ------------------------------------------------------------------ secretarias

    private void seedSecretarias() {
        paraCada("secretaria", SECRETARIAS.length, i -> {
            String[] d = SECRETARIAS[i];
            if (secretariaRepository.existsByNomeIgnoreCase(d[1])) {
                return;
            }
            SecretariaRequestDTO dto = new SecretariaRequestDTO();
            dto.setNome(d[1]);
            dto.setSigla(d[0]);
            dto.setDescricao(d[2]);
            dto.setResponsavel(d[3]);
            dto.setEmail(d[4]);
            dto.setTelefone(d[5]);
            secretariaService.criar(dto);
        });
    }

    // ------------------------------------------------------------------ funcionarios

    private void seedFuncionarios() {
        if (funcionarioRepository.count() > 0) {
            return;
        }
        if (equipesAtivas.isEmpty()) {
            log.warn("Seed completo: sem equipes ativas, funcionários não criados.");
            return;
        }
        paraCada("funcionario", FUNCIONARIOS.length, i -> {
            String[] d = FUNCIONARIOS[i];
            String email = d[1] + DOMINIO_EQUIPE;
            Pessoa pessoa = pessoaRepository.findByEmail(email).orElse(null);
            if (pessoa == null) {
                PessoaRequestDTO p = new PessoaRequestDTO();
                p.setNome(d[0]);
                p.setEmail(email);
                p.setCpf(String.format("7000000%04d", i + 1));
                p.setTelefone(String.format("1196666%04d", i + 1));
                p.setSenha(senha);
                pessoa = pessoaService.cadastrar(p);
                pessoa.setDoisFatoresAtivo(false);
                pessoaRepository.save(pessoa);
            }
            FuncionarioRequestDTO dto = new FuncionarioRequestDTO();
            dto.setEmailPessoa(email);
            dto.setEquipeId(equipesAtivas.get(i % equipesAtivas.size()).getId());
            dto.setCargo(d[2]);
            funcionarioService.vincular(dto);
        });
    }

    // ------------------------------------------------------------------ equipamentos

    private void seedEquipamentos() {
        if (equipamentoRepository.count() > 0) {
            return;
        }
        CategoriaEquipamento[] categorias = CategoriaEquipamento.values();
        Conservacao[] estados = Conservacao.values();
        paraCada("equipamento", EQUIPAMENTOS.length, i -> {
            String[] d = EQUIPAMENTOS[i];
            EquipamentoRequestDTO dto = new EquipamentoRequestDTO();
            dto.setNome(d[0]);
            dto.setCategoria(categorias[(i / 2) % categorias.length]);
            dto.setDescricao(d[3]);
            dto.setEndereco(d[1]);
            dto.setBairroId(bairroId(i));
            dto.setLatitude(lat());
            dto.setLongitude(lon());
            dto.setConservacao(estados[i % estados.length]);
            dto.setHorarioFuncionamento(d[2]);
            dto.setInformacoes(d[3]);
            dto.setSecretariaId(secretariaPorSigla.get(d[4]));
            equipamentoService.criar(dto);
        });
    }

    // ------------------------------------------------------------------ obras

    private void seedObras() {
        if (obraRepository.count() > 0) {
            return;
        }
        paraCada("obra", OBRAS.length, this::criarObra);
    }

    private void criarObra(int i) {
        String[] d = OBRAS[i];
        StatusObra alvo = StatusObra.valueOf(d[2]);
        int inicio = Integer.parseInt(d[3]);
        int previsao = Integer.parseInt(d[4]);
        boolean comecaPlanejada = alvo == StatusObra.PLANEJADA || (alvo == StatusObra.CANCELADA && inicio > 0);

        ObraRequestDTO dto = new ObraRequestDTO();
        dto.setTitulo(d[0]);
        dto.setDescricao(d[1]);
        dto.setStatusInicial(comecaPlanejada ? StatusObra.PLANEJADA : StatusObra.EM_ANDAMENTO);
        dto.setBairroId(bairroId(i));
        dto.setEndereco(d[6]);
        dto.setLatitude(lat());
        dto.setLongitude(lon());
        dto.setSecretariaId(secretariaPorSigla.get(d[5]));
        dto.setEquipeId(equipeId(i));
        dto.setDataInicio(LocalDate.now().plusDays(inicio));
        dto.setPrevisaoConclusao(LocalDate.now().plusDays(previsao));
        dto.setPublica(true);
        Long id = obraService.criar(dto, emailAutor).getId();

        if (!comecaPlanejada) {
            int etapas = alvo == StatusObra.CONCLUIDA ? 3 : 2;
            for (int k = 0; k < etapas; k++) {
                obraService.registrarAtualizacao(id, atualizacaoObra(ANDAMENTO_OBRA[k], null), emailAutor);
            }
        }
        if (alvo == StatusObra.CONCLUIDA) {
            obraService.registrarAtualizacao(id, atualizacaoObra("Obra entregue e liberada para uso da população.", StatusObra.CONCLUIDA), emailAutor);
            Obra o = obraRepository.findById(id).orElseThrow();
            o.setDataConclusao(LocalDate.now().minusDays(15L + i * 5L));
            obraRepository.save(o);
        } else if (alvo == StatusObra.SUSPENSA) {
            obraService.registrarAtualizacao(id,
                    atualizacaoObra("Obra suspensa até a liberação de recursos e a definição de novo projeto.", StatusObra.SUSPENSA), emailAutor);
        } else if (alvo == StatusObra.CANCELADA) {
            obraService.registrarAtualizacao(id,
                    atualizacaoObra("Obra cancelada por decisão da secretaria, após revisão do planejamento.", StatusObra.CANCELADA), emailAutor);
        }
    }

    private ObraAtualizacaoRequestDTO atualizacaoObra(String texto, StatusObra novo) {
        ObraAtualizacaoRequestDTO dto = new ObraAtualizacaoRequestDTO();
        dto.setTexto(texto);
        dto.setNovoStatus(novo);
        return dto;
    }

    // ------------------------------------------------------------------ programacao

    private void seedProgramacao() {
        if (atividadeRepository.count() > 0) {
            return;
        }
        paraCada("atividade", 18, this::criarAtividade);
    }

    private void criarAtividade(int i) {
        TipoAtividade[] tipos = TipoAtividade.values();
        int tipoIdx = i % tipos.length;
        int dias;          // data prevista a partir de hoje
        SituacaoAtividade alvo;
        if (i < 4) {
            alvo = SituacaoAtividade.PROGRAMADA;
            dias = new int[]{2, 7, 14, 30}[i];
        } else if (i < 7) {
            alvo = SituacaoAtividade.PROGRAMADA;          // prazo vencido: aparece como atrasada
            dias = new int[]{-12, -8, -5}[i - 4];
        } else if (i < 11) {
            alvo = SituacaoAtividade.EM_ANDAMENTO;
            dias = -(i - 7);
        } else if (i < 16) {
            alvo = SituacaoAtividade.CONCLUIDA;
            dias = -(30 - (i - 11) * 5);
        } else {
            alvo = SituacaoAtividade.CANCELADA;
            dias = 10 + (i - 16) * 5;
        }
        LocalDate prevista = LocalDate.now().plusDays(dias);

        AtividadeRequestDTO dto = new AtividadeRequestDTO();
        dto.setTitulo(TITULOS_ATIVIDADE[tipoIdx][(i / tipos.length) % 3]);
        dto.setTipo(tipos[tipoIdx]);
        dto.setDescricao("Atividade de rotina da prefeitura, programada com antecedência para avisar os moradores.");
        dto.setResponsavel(FISCAIS[i % FISCAIS.length]);
        dto.setEquipeId(equipeId(i));
        dto.setSecretariaId(secretariaPorSigla.get(SIGLAS_DETALHE[i % SIGLAS_DETALHE.length]));
        dto.setBairroId(bairroId(i));
        dto.setLocal(RUAS[i % RUAS.length] + ", " + (100 + i * 23));
        dto.setDataPrevista(prevista);
        dto.setPrazo(prevista.plusDays(3));
        dto.setPrioridade(Prioridade.values()[i % Prioridade.values().length]);
        dto.setObservacoes("Em caso de chuva a atividade é remarcada.");
        dto.setPublica(true);
        Long id = programacaoService.criar(dto, emailAutor).getId();

        if (alvo == SituacaoAtividade.EM_ANDAMENTO || alvo == SituacaoAtividade.CONCLUIDA || alvo == SituacaoAtividade.CANCELADA) {
            programacaoService.mudarSituacao(id, alvo);
        }
        if (alvo == SituacaoAtividade.CONCLUIDA) {
            AtividadeProgramada a = atividadeRepository.findById(id).orElseThrow();
            a.setConcluidaEm(prevista.plusDays(1).atTime(16, 0));
            atividadeRepository.save(a);
        }
    }

    // ------------------------------------------------------------------ infraestrutura

    private void seedInfraestrutura() {
        if (infraestruturaRepository.count() > 0) {
            return;
        }
        TipoInfraestrutura[] tipos = TipoInfraestrutura.values();
        Conservacao[] estados = Conservacao.values();
        paraCada("infraestrutura", 24, i -> {
            InfraestruturaRequestDTO dto = new InfraestruturaRequestDTO();
            dto.setTipo(tipos[i % tipos.length]);
            dto.setDescricao(DESCRICAO_INFRA[(i % tipos.length) % DESCRICAO_INFRA.length]);
            dto.setEndereco(RUAS[i % RUAS.length] + ", " + (80 + i * 41));
            dto.setBairroId(bairroId(i));
            dto.setLatitude(lat());
            dto.setLongitude(lon());
            dto.setConservacao(estados[i % estados.length]);
            infraestruturaService.criar(dto);
        });
    }

    // liga algumas ocorrencias existentes a infraestruturas (alimenta o historico de cada uma)
    private void seedVinculosInfra() {
        List<Long> infras = infraestruturaRepository.findAll().stream().map(x -> x.getId()).sorted().toList();
        List<Solicitacao> ocorrencias = ocorrencias();
        if (infras.isEmpty() || ocorrencias.isEmpty()) {
            return;
        }
        int total = Math.min(12, ocorrencias.size());
        paraCada("vinculo", total, k -> {
            Long infraId = infras.get((k * 2) % infras.size());
            Long solicitacaoId = ocorrencias.get(k).getId();
            if (ocorrenciaPorInfra.containsKey(infraId)) {
                return;
            }
            infraestruturaService.vincularOcorrencia(solicitacaoId, infraId, emailAutor);
            ocorrenciaPorInfra.put(infraId, solicitacaoId);
        });
    }

    private void seedIntervencoes() {
        if (intervencaoRepository.count() > 0) {
            return;
        }
        List<Long> infras = infraestruturaRepository.findAll().stream().map(x -> x.getId()).sorted().toList();
        List<Long> obrasIniciadas = obraRepository.findAll().stream()
                .filter(o -> o.getStatus() != StatusObra.PLANEJADA)
                .map(o -> o.getId()).sorted().toList();
        if (infras.isEmpty()) {
            return;
        }
        TipoIntervencao[] tipos = TipoIntervencao.values();
        paraCada("intervencao", 24, i -> {
            Long infraId = infras.get(i % infras.size());
            IntervencaoRequestDTO dto = new IntervencaoRequestDTO();
            dto.setData(LocalDate.now().minusDays(4L + i * 4L));
            dto.setTipo(tipos[i % tipos.length]);
            dto.setDescricao(DESCRICAO_INTERVENCAO[i % DESCRICAO_INTERVENCAO.length]);
            if (i % 3 == 0 && !obrasIniciadas.isEmpty()) {
                dto.setObraId(obrasIniciadas.get((i / 3) % obrasIniciadas.size()));
            }
            if (i < infras.size() && ocorrenciaPorInfra.containsKey(infraId)) {
                dto.setSolicitacaoId(ocorrenciaPorInfra.get(infraId));
            }
            dto.setEquipeId(equipeId(i));
            intervencaoService.criar(infraId, dto, emailAutor);
        });
    }

    // ------------------------------------------------------------------ fiscalizacoes

    private void seedFiscalizacoes() {
        if (fiscalizacaoRepository.count() > 0) {
            return;
        }
        paraCada("fiscalizacao", 14, this::criarFiscalizacao);
    }

    private void criarFiscalizacao(int i) {
        TipoIrregularidade[] tipos = TipoIrregularidade.values();
        ResultadoFiscalizacao alvo;
        if (i < 4) {
            alvo = ResultadoFiscalizacao.PENDENTE;
        } else if (i < 7) {
            alvo = ResultadoFiscalizacao.REGULAR;
        } else if (i < 11) {
            alvo = ResultadoFiscalizacao.IRREGULAR;
        } else {
            alvo = ResultadoFiscalizacao.REGULARIZADA;
        }
        LocalDateTime quando = LocalDateTime.now().minusDays(3L + i * 5L).withHour(9 + i % 8).withMinute(0).withSecond(0).withNano(0);
        LocalDate prazo = i % 2 == 0 ? quando.toLocalDate().plusDays(10) : LocalDate.now().plusDays(7);

        FiscalizacaoRequestDTO dto = new FiscalizacaoRequestDTO();
        dto.setDataHora(quando);
        dto.setLocal(RUAS[(i + 3) % RUAS.length] + ", " + (60 + i * 37));
        dto.setBairroId(bairroId(i));
        dto.setTipo(tipos[i % tipos.length]);
        dto.setDescricao(DESCRICAO_IRREGULARIDADE[i % DESCRICAO_IRREGULARIDADE.length]);
        dto.setFiscal(FISCAIS[i % FISCAIS.length]);
        Long id = fiscalizacaoService.criar(dto, emailAutor).getId();

        List<Solicitacao> ocorrencias = ocorrencias();
        if ((i == 1 || i == 4 || i == 8 || i == 12) && !ocorrencias.isEmpty()) {
            fiscalizacaoService.vincularOcorrencia(id, ocorrencias.get((i * 3) % ocorrencias.size()).getId(), emailAutor);
        }
        if (alvo == ResultadoFiscalizacao.REGULAR) {
            fiscalizacaoService.mudarResultado(id, resultado(ResultadoFiscalizacao.REGULAR,
                    "Nenhuma irregularidade constatada na vistoria.", null, null), emailAutor);
        } else if (alvo == ResultadoFiscalizacao.IRREGULAR || alvo == ResultadoFiscalizacao.REGULARIZADA) {
            fiscalizacaoService.mudarResultado(id, resultado(ResultadoFiscalizacao.IRREGULAR,
                    "Irregularidade confirmada em vistoria.",
                    "Notificar o responsável e regularizar a situação dentro do prazo.", prazo), emailAutor);
            fiscalizacaoService.adicionarProvidencia(id, "Notificação entregue ao responsável pelo local.", emailAutor);
            if (alvo == ResultadoFiscalizacao.REGULARIZADA) {
                fiscalizacaoService.adicionarProvidencia(id, "Vistoria de retorno realizada: situação regularizada.", emailAutor);
                fiscalizacaoService.mudarResultado(id, resultado(ResultadoFiscalizacao.REGULARIZADA,
                        "Irregularidade sanada pelo responsável.", null, null), emailAutor);
            }
        }
    }

    private FiscalizacaoResultadoDTO resultado(ResultadoFiscalizacao r, String obs, String providencias, LocalDate prazo) {
        FiscalizacaoResultadoDTO dto = new FiscalizacaoResultadoDTO();
        dto.setResultado(r);
        dto.setObservacao(obs);
        dto.setProvidencias(providencias);
        dto.setPrazoRegularizacao(prazo);
        return dto;
    }

    // ------------------------------------------------------------------ materiais

    private void seedMateriais() {
        if (usoMaterialRepository.count() > 0) {
            return;
        }
        List<Long> obras = obraRepository.findAll().stream()
                .filter(o -> o.getStatus() != StatusObra.PLANEJADA)
                .map(o -> o.getId()).sorted().toList();
        List<Long> intervencoes = intervencaoRepository.findAll().stream().map(x -> x.getId()).sorted().toList();
        if (obras.isEmpty() && intervencoes.isEmpty()) {
            return;
        }
        paraCada("material", 30, i -> {
            String[] m = MATERIAIS[i % MATERIAIS.length];
            UsoMaterialRequestDTO dto = new UsoMaterialRequestDTO();
            dto.setMaterial(m[0]);
            dto.setQuantidade(BigDecimal.valueOf(2L + rnd.nextInt(48)));
            dto.setUnidade(m[1]);
            dto.setCustoUnitario(new BigDecimal(m[2]));
            dto.setDataUtilizacao(LocalDate.now().minusDays(2L + i * 3L));
            boolean paraObra = (i % 2 == 0 && !obras.isEmpty()) || intervencoes.isEmpty();
            if (paraObra) {
                dto.setObraId(obras.get((i / 2) % obras.size()));
            } else {
                dto.setIntervencaoId(intervencoes.get((i / 2) % intervencoes.size()));
            }
            dto.setEquipeId(equipeId(i));
            dto.setObservacoes(i % 4 == 0 ? "Material entregue pelo almoxarifado central." : null);
            usoMaterialService.criar(dto, emailAutor);
        });
    }

    // ------------------------------------------------------------------ detalhes das ocorrencias

    private void seedDetalhes() {
        if (detalheRepository.count() > 0) {
            return;
        }
        List<Solicitacao> ocorrencias = ocorrencias();
        int total = Math.min(24, ocorrencias.size());
        NivelRisco[] riscos = NivelRisco.values();
        FrequenciaProblema[] frequencias = FrequenciaProblema.values();
        ImpactoCirculacao[] circulacao = ImpactoCirculacao.values();
        ImpactoMoradores[] moradores = ImpactoMoradores.values();
        paraCada("detalhe", total, i -> {
            Solicitacao s = ocorrencias.get(i);
            String grupo = categoriaRepository.findByCodigo(s.getProblema().getCategoria())
                    .map(Categoria::getGrupo).orElse(null);
            Set<CampoOcorrencia> aplicaveis = CampoOcorrencia.paraGrupo(grupo);
            OcorrenciaDetalheRequestDTO dto = new OcorrenciaDetalheRequestDTO();
            if (aplicaveis.contains(CampoOcorrencia.ENDERECO_COMPLETO)) {
                dto.setEnderecoCompleto(RUAS[i % RUAS.length] + ", " + (100 + i * 17) + ", em frente ao número " + (90 + i));
            }
            if (aplicaveis.contains(CampoOcorrencia.DATA_INICIO)) {
                dto.setDataInicioProblema(LocalDate.now().minusDays(3L + rnd.nextInt(60)));
            }
            if (aplicaveis.contains(CampoOcorrencia.FREQUENCIA)) {
                dto.setFrequencia(frequencias[i % frequencias.length]);
            }
            if (aplicaveis.contains(CampoOcorrencia.NIVEL_RISCO)) {
                dto.setNivelRisco(riscos[(i + i / 4) % riscos.length]);
            }
            if (aplicaveis.contains(CampoOcorrencia.IMPACTO_CIRCULACAO)) {
                dto.setImpactoCirculacao(circulacao[i % circulacao.length]);
            }
            if (aplicaveis.contains(CampoOcorrencia.IMPACTO_MORADORES)) {
                dto.setImpactoMoradores(moradores[i % moradores.length]);
            }
            if (aplicaveis.contains(CampoOcorrencia.PESSOAS_AFETADAS)) {
                dto.setPessoasAfetadas(5 + rnd.nextInt(200));
            }
            if (aplicaveis.contains(CampoOcorrencia.IMOVEIS_ATINGIDOS)) {
                dto.setImoveisAtingidos(rnd.nextInt(30));
            }
            if (aplicaveis.contains(CampoOcorrencia.NECESSIDADE_INTERDICAO)) {
                dto.setNecessidadeInterdicao(i % 5 == 0);
            }
            if (aplicaveis.contains(CampoOcorrencia.SECRETARIA)) {
                dto.setSecretariaId(secretariaPorSigla.get(SIGLAS_DETALHE[i % SIGLAS_DETALHE.length]));
            }
            detalheService.salvar(s.getId(), dto, emailAutor, true);
        });
    }

    // ------------------------------------------------------------------ avisos

    private void seedAvisos() {
        Set<String> existentes = new java.util.HashSet<>();
        avisoRepository.findAll().forEach(a -> existentes.add(a.getTitulo().toLowerCase()));
        List<Long> obras = obraRepository.findAll().stream().map(o -> o.getId()).sorted().toList();
        paraCada("aviso", AVISOS.length, i -> {
            Object[] a = AVISOS[i];
            String titulo = (String) a[0];
            if (existentes.contains(titulo.toLowerCase())) {
                return;
            }
            AvisoRequestDTO dto = new AvisoRequestDTO();
            dto.setTitulo(titulo);
            dto.setDescricao((String) a[1]);
            dto.setCategoria((CategoriaAviso) a[2]);
            dto.setPublicado((Boolean) a[3]);
            dto.setInicio(LocalDate.now().plusDays((Integer) a[4]));
            dto.setFim(a[5] == null ? null : LocalDate.now().plusDays((Integer) a[5]));
            int quantos = (Integer) a[6];
            List<Long> bairros = new ArrayList<>();
            for (int k = 0; k < quantos && !bairrosAtivos.isEmpty(); k++) {
                bairros.add(bairrosAtivos.get((i + k) % bairrosAtivos.size()).getId());
            }
            dto.setBairroIds(bairros);
            dto.setSecretariaId(secretariaPorSigla.get(SIGLAS_DETALHE[i % SIGLAS_DETALHE.length]));
            int obraIdx = (Integer) a[7];
            if (obraIdx >= 0 && obraIdx < obras.size()) {
                dto.setObraId(obras.get(obraIdx));
            }
            avisoService.criar(dto, emailAutor);
        });
    }

    // ------------------------------------------------------------------ documentos (PDFs pequenos gerados na hora)

    private void seedDocumentos() {
        if (arquivoRepository.count() > 0) {
            return;
        }
        List<Long> obras = obraRepository.findAll().stream().map(o -> o.getId()).sorted().toList();
        List<Long> infras = infraestruturaRepository.findAll().stream().map(x -> x.getId()).sorted().toList();
        List<Long> fiscalizacoes = fiscalizacaoRepository.findAll().stream().map(x -> x.getId()).sorted().toList();
        List<Long> equipamentos = equipamentoRepository.findAll().stream().map(x -> x.getId()).sorted().toList();

        anexar("OBRA", obras, 0, CategoriaArquivo.DOCUMENTO_OBRA, "Projeto executivo", "Projeto executivo aprovado pela Secretaria de Obras.");
        anexar("OBRA", obras, 0, CategoriaArquivo.AUTORIZACAO, "Alvará de execução", "Alvará de execução de obra pública, válido por 12 meses.");
        anexar("OBRA", obras, 2, CategoriaArquivo.DOCUMENTO_OBRA, "Termo de recebimento da obra", "Termo de recebimento definitivo assinado pela fiscalização.");
        anexar("OBRA", obras, 3, CategoriaArquivo.RELATORIO_VISTORIA, "Relatório final de vistoria", "Relatório final com fotos e medições da obra concluída.");
        anexar("INFRAESTRUTURA", infras, 0, CategoriaArquivo.REGISTRO_MANUTENCAO, "Registro de manutenção", "Registro das manutenções realizadas no último semestre.");
        anexar("INFRAESTRUTURA", infras, 1, CategoriaArquivo.LAUDO_TECNICO, "Laudo técnico de conservação", "Laudo técnico sobre o estado de conservação do elemento.");
        anexar("FISCALIZACAO", fiscalizacoes, 7, CategoriaArquivo.RELATORIO_VISTORIA, "Auto de vistoria", "Auto de vistoria com a descrição da irregularidade constatada.");
        anexar("FISCALIZACAO", fiscalizacoes, 11, CategoriaArquivo.COMPROVANTE, "Comprovante de regularização", "Comprovante de que o responsável regularizou a situação.");
        anexar("EQUIPAMENTO", equipamentos, 0, CategoriaArquivo.LAUDO_TECNICO, "Laudo de acessibilidade", "Laudo de acessibilidade do equipamento público.");
        anexar("EQUIPAMENTO", equipamentos, 6, CategoriaArquivo.COMPROVANTE, "Comprovante de manutenção predial", "Comprovante da manutenção predial do último trimestre.");
    }

    private void anexar(String tipo, List<Long> ids, int idx, CategoriaArquivo categoria, String titulo, String texto) {
        if (idx >= ids.size()) {
            return;
        }
        try {
            byte[] pdf = gerarPdf(titulo, texto, "Documento de demonstração gerado automaticamente.",
                    "Emitido em " + LocalDate.now() + ".");
            documentoService.anexar(tipo, ids.get(idx), new ArquivoDemo(titulo.toLowerCase().replace(' ', '-') + ".pdf", pdf),
                    categoria, titulo, Boolean.TRUE, "Equipe técnica");
        } catch (Exception e) {
            log.warn("Seed completo: documento '{}' não criado: {}", titulo, e.getMessage());
        }
    }

    private static byte[] gerarPdf(String titulo, String... linhas) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document doc = new Document(PageSize.A4, 56, 56, 64, 56);
        try {
            PdfWriter.getInstance(doc, out);
            doc.open();
            doc.add(new Paragraph(titulo, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16)));
            doc.add(new Paragraph(" "));
            for (String linha : linhas) {
                doc.add(new Paragraph(linha, FontFactory.getFont(FontFactory.HELVETICA, 11)));
            }
            doc.close();
        } catch (Exception e) {
            throw new IllegalStateException("Falha ao gerar o PDF de demonstração", e);
        }
        return out.toByteArray();
    }

    // Arquivo em memoria no formato que o servico de documentos espera (nao depende de classes de teste)
    private static final class ArquivoDemo implements MultipartFile {
        private final String nome;
        private final byte[] bytes;

        ArquivoDemo(String nome, byte[] bytes) {
            this.nome = nome;
            this.bytes = bytes;
        }

        @Override
        public String getName() {
            return "arquivo";
        }

        @Override
        public String getOriginalFilename() {
            return nome;
        }

        @Override
        public String getContentType() {
            return "application/pdf";
        }

        @Override
        public boolean isEmpty() {
            return bytes.length == 0;
        }

        @Override
        public long getSize() {
            return bytes.length;
        }

        @Override
        public byte[] getBytes() {
            return bytes;
        }

        @Override
        public InputStream getInputStream() {
            return new ByteArrayInputStream(bytes);
        }

        @Override
        public void transferTo(File dest) throws IOException {
            Files.write(dest.toPath(), bytes);
        }
    }

    // ------------------------------------------------------------------ apoio

    private void carregarReferencias() {
        bairrosAtivos = bairroRepository.findAll().stream().filter(Bairro::isAtivo)
                .sorted(Comparator.comparing(Bairro::getId)).toList();
        equipesAtivas = equipeRepository.findAll().stream().filter(Equipe::isAtiva)
                .sorted(Comparator.comparing(Equipe::getId)).toList();
        Map<String, Long> mapa = new HashMap<>();
        for (Secretaria s : secretariaRepository.findAll()) {
            if (s.getSigla() != null) {
                mapa.put(s.getSigla(), s.getId());
            }
        }
        secretariaPorSigla = mapa;
    }

    private List<Solicitacao> ocorrencias() {
        return solicitacaoRepository.findAll().stream().sorted(Comparator.comparing(Solicitacao::getId)).toList();
    }

    private Long bairroId(int i) {
        return bairrosAtivos.isEmpty() ? null : bairrosAtivos.get(Math.floorMod(i, bairrosAtivos.size())).getId();
    }

    private Long equipeId(int i) {
        return equipesAtivas.isEmpty() ? null : equipesAtivas.get(Math.floorMod(i, equipesAtivas.size())).getId();
    }

    private Double lat() {
        return latitude + (rnd.nextDouble() - 0.5) * 0.06;
    }

    private Double lon() {
        return longitude + (rnd.nextDouble() - 0.5) * 0.06;
    }

    private void modulo(String nome, Runnable acao) {
        try {
            acao.run();
        } catch (Exception e) {
            log.warn("Seed completo: módulo '{}' falhou: {}", nome, e.getMessage());
        }
    }

    // roda cada item em try/catch proprio: um item com problema nao derruba os demais
    private void paraCada(String nome, int total, IntConsumer acao) {
        int falhas = 0;
        for (int i = 0; i < total; i++) {
            try {
                acao.accept(i);
            } catch (Exception e) {
                falhas++;
                log.warn("Seed completo: {} {} não criado(a): {}", nome, i + 1, e.getMessage());
            }
        }
        if (falhas > 0) {
            log.warn("Seed completo: {} com {} falha(s) de {}.", nome, falhas, total);
        }
    }

    private static String primeiroEmail(String admins) {
        if (admins == null || admins.isBlank()) {
            return "admin@cidadeativa.com";
        }
        return admins.split(",")[0].trim();
    }
}

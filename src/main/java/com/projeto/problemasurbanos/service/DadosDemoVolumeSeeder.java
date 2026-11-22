package com.projeto.problemasurbanos.service;

import com.projeto.problemasurbanos.dto.AtribuicaoRequestDTO;
import com.projeto.problemasurbanos.dto.AvaliacaoRequestDTO;
import com.projeto.problemasurbanos.dto.PessoaRequestDTO;
import com.projeto.problemasurbanos.dto.ProblemaRequestDTO;
import com.projeto.problemasurbanos.dto.SolicitacaoStatusUpdateDTO;
import com.projeto.problemasurbanos.entity.Atualizacao;
import com.projeto.problemasurbanos.entity.Aviso;
import com.projeto.problemasurbanos.entity.Bairro;
import com.projeto.problemasurbanos.entity.CategoriaAviso;
import com.projeto.problemasurbanos.entity.Equipe;
import com.projeto.problemasurbanos.entity.Pessoa;
import com.projeto.problemasurbanos.entity.Prioridade;
import com.projeto.problemasurbanos.entity.Solicitacao;
import com.projeto.problemasurbanos.entity.StatusSolicitacao;
import com.projeto.problemasurbanos.repository.AtualizacaoRepository;
import com.projeto.problemasurbanos.repository.AvisoRepository;
import com.projeto.problemasurbanos.repository.BairroRepository;
import com.projeto.problemasurbanos.repository.EquipeRepository;
import com.projeto.problemasurbanos.repository.PessoaRepository;
import com.projeto.problemasurbanos.repository.ProblemaRepository;
import com.projeto.problemasurbanos.repository.SolicitacaoRepository;
import com.projeto.problemasurbanos.security.Papeis;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Seed de volume adicional: cria um numero maior de ocorrencias realistas (padrao 60) espalhadas nos ultimos 6 meses,
 * para o dashboard, relatorios e mapa ficarem convincentes. So roda se o seed base (DadosDemoSeeder) ja tiver executado
 * (ou seja, ha exatamente 10 solicitacoes base) E nenhuma descricao de problema começar com "[demo]".
 *
 * Desligar: app.seed.volume.ocorrencias=0. Controla quantidade: app.seed.volume.ocorrencias (padrao 60).
 * Usa a mesma condicao do seed base: app.seed.ativo=true.
 */
@Component
@Order(3) // depois do DadosDemoSeeder (@Order 2)
@ConditionalOnProperty(name = "app.seed.ativo", havingValue = "true", matchIfMissing = true)
public class DadosDemoVolumeSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DadosDemoVolumeSeeder.class);

    private final PessoaService pessoaService;
    private final PessoaRepository pessoaRepository;
    private final SolicitacaoService solicitacaoService;
    private final SolicitacaoRepository solicitacaoRepository;
    private final ProblemaRepository problemaRepository;
    private final AtualizacaoRepository atualizacaoRepository;
    private final ComunidadeService comunidadeService;
    private final AvaliacaoService avaliacaoService;
    private final BairroRepository bairroRepository;
    private final EquipeRepository equipeRepository;
    private final AtribuicaoService atribuicaoService;
    private final AvisoRepository avisoRepository;
    private final JdbcTemplate jdbc;
    private final Papeis papeis;
    private final String emailAdmin;
    private final String senha;
    private final double latitude;
    private final double longitude;
    private final int volumeOcorrencias;
    private List<Pessoa> todosMoradores;

    // Nomes de ruas plausiveis em portugues para variar enderecos
    private static final String[] RUAS = {
        "Rua das Acácias", "Rua dos Ipês", "Rua das Palmeiras", "Av. Central", "Av. Principal",
        "Rua do Comércio", "Rua da Igreja", "Rua São João", "Rua Dom Pedro", "Av. Independência",
        "Rua das Flores", "Rua dos Jacarandás", "Rua Sete de Setembro", "Av. Brasil", "Av. Paulista",
        "Rua XV de Novembro", "Rua da Liberdade", "Rua do Rosário", "Rua do Carmo", "Av. das Nações",
        "Rua dos Andradas", "Rua Barão do Rio Branco", "Rua Voluntários da Pátria", "Av. Getúlio Vargas", "Rua Tiradentes",
        "Rua Coronel Pedroso", "Av. Marechal Floriano", "Rua Duque de Caxias", "Rua Benjamin Constant", "Av. Afonso Pena"
    };

    // Categorias existentes no catalogo (CategoriaProblema enum)
    private static final String[] CATEGORIAS = {
        "BURACO", "ILUMINACAO", "SEMAFORO", "DESCARTE_IRREGULAR", "QUEDA_ARVORE", "ALAGAMENTO"
    };

    // Descrições base por categoria
    private static final String[] DESCRICOES_BASE = {
        "Problema recorrente na região, precisa de atenção urgente.",
        "Situação perigosa para pedestres e veículos, já houve incidentes.",
        "Moradores relatam que o problema persiste há semanas sem solução.",
        "Requer intervenção da equipe responsável o mais breve possível.",
        "Afeta o trânsito local e a segurança dos moradores.",
        "Já foi reportado anteriormente mas não houve retorno.",
        "Condição piora a cada chuva, urgente reparo definitivo.",
        "Incomoda a vizinhança especialmente no período noturno."
    };

    // Nomes para moradores extras (15 extras para evitar RN2: 60 ocorrencias / 3 por pessoa = 20 min, temos 5 base + 15 = 20)
    private static final String[] NOMES_MORADORES_EXTRA = {
        "Carla Mendes", "Roberto Silva", "Fernanda Lima", "Ricardo Alves",
        "Patricia Rocha", "Gustavo Ferreira", "Juliana Costa", "Marcos Oliveira",
        "Amanda Santos", "Felipe Souza", "Luciana Pereira", "Rodrigo Lima",
        "Beatriz Almeida", "Thiago Ribeiro", "Camila Carvalho"
    };
    private static final String[] EMAILS_MORADORES_EXTRA = {
        "carla.mendes@exemplo.com", "roberto.silva@exemplo.com", "fernanda.lima@exemplo.com",
        "ricardo.alves@exemplo.com", "patricia.rocha@exemplo.com", "gustavo.ferreira@exemplo.com",
        "juliana.costa@exemplo.com", "marcos.oliveira@exemplo.com",
        "amanda.santos@exemplo.com", "felipe.souza@exemplo.com", "luciana.pereira@exemplo.com",
        "rodrigo.lima@exemplo.com", "beatriz.almeida@exemplo.com", "thiago.ribeiro@exemplo.com",
        "camila.carvalho@exemplo.com"
    };
    private static final String[] CPFS_MORADORES_EXTRA = {
        "22345678901", "33456789012", "44567890123", "55678901234", "66789012345", "77890123456",
        "88901234567", "99012345678", "10123456789", "11234567890", "12345678901", "13456789012",
        "14567890123", "15678901234", "16789012345"
    };
    private static final String[] TELEFONES_MORADORES_EXTRA = {
        "11977771111", "11977772222", "11977773333", "11977774444", "11977775555", "11977776666",
        "11977777777", "11977778888", "11977779999", "11977770000", "11977771112", "11977772223",
        "11977773334", "11977774445", "11977775556"
    };

    public DadosDemoVolumeSeeder(PessoaService pessoaService, PessoaRepository pessoaRepository,
                                 SolicitacaoService solicitacaoService, SolicitacaoRepository solicitacaoRepository,
                                 ProblemaRepository problemaRepository,
                                 AtualizacaoRepository atualizacaoRepository,
                                 ComunidadeService comunidadeService,
                                 AvaliacaoService avaliacaoService,
                                 BairroRepository bairroRepository, EquipeRepository equipeRepository,
                                 AtribuicaoService atribuicaoService,
                                 AvisoRepository avisoRepository,
                                 JdbcTemplate jdbc,
                                 Papeis papeis,
                                 @Value("${app.admins:}") String admins,
                                 @Value("${app.seed.senha:Demo@1234}") String senha,
                                 @Value("${app.seed.latitude:-23.5505}") double latitude,
                                 @Value("${app.seed.longitude:-46.6333}") double longitude,
                                 @Value("${app.seed.volume.ocorrencias:60}") int volumeOcorrencias) {
        this.pessoaService = pessoaService;
        this.pessoaRepository = pessoaRepository;
        this.solicitacaoService = solicitacaoService;
        this.solicitacaoRepository = solicitacaoRepository;
        this.problemaRepository = problemaRepository;
        this.atualizacaoRepository = atualizacaoRepository;
        this.comunidadeService = comunidadeService;
        this.avaliacaoService = avaliacaoService;
        this.bairroRepository = bairroRepository;
        this.equipeRepository = equipeRepository;
        this.atribuicaoService = atribuicaoService;
        this.avisoRepository = avisoRepository;
        this.jdbc = jdbc;
        this.papeis = papeis;
        String primeiro = admins == null ? "" : admins.split(",")[0].trim().toLowerCase();
        this.emailAdmin = primeiro.isEmpty() ? "admin@cidadeativa.com" : primeiro;
        this.senha = senha;
        this.latitude = latitude;
        this.longitude = longitude;
        this.volumeOcorrencias = volumeOcorrencias;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (volumeOcorrencias <= 0) {
            log.info("Seed de volume desligado (app.seed.volume.ocorrencias={}).", volumeOcorrencias);
            return;
        }
        // Idempotência: só roda se houver <= 10 solicitações (o seed base) E nenhuma descrição de problema começar com "[demo] "
        long totalSolicitacoes = solicitacaoRepository.count();
        boolean jaTemDemo = false;
        if (totalSolicitacoes <= 10) {
            Integer countDemo = jdbc.queryForObject(
                "SELECT COUNT(*) FROM problemas WHERE descricao LIKE '[demo] %'", Integer.class);
            jaTemDemo = countDemo != null && countDemo > 0;
        }
        if (totalSolicitacoes > 10 || jaTemDemo) {
            log.info("Seed de volume pulado: solicitacoes={}, jaTemDemo={}. Volume ja existe.", totalSolicitacoes, jaTemDemo);
            return;
        }
        try {
            popular();
        } catch (Exception e) {
            log.warn("Não foi possível carregar os dados de volume de demonstração: {}", e.getMessage(), e);
        }
    }

    // Publico para os testes chamarem direto e verem qualquer erro
    public void popular() {
        if (volumeOcorrencias <= 0) {
            log.info("Seed de volume desligado (app.seed.volume.ocorrencias={}).", volumeOcorrencias);
            return;
        }
        // Idempotência: só roda se houver <= 10 solicitações (o seed base) E nenhuma descrição de problema começar com "[demo] "
        long totalSolicitacoes = solicitacaoRepository.count();
        boolean jaTemDemo = false;
        if (totalSolicitacoes <= 10) {
            Integer countDemo = jdbc.queryForObject(
                "SELECT COUNT(*) FROM problemas WHERE descricao LIKE '[demo] %'", Integer.class);
            jaTemDemo = countDemo != null && countDemo > 0;
        }
        if (totalSolicitacoes > 10 || jaTemDemo) {
            log.info("Seed de volume pulado (idempotente): solicitacoes={}, jaTemDemo={}.", totalSolicitacoes, jaTemDemo);
            return;
        }
        Random rnd = new Random(42); // determinístico

        // ---- 1. Pessoas extras: 15 moradores (total 20 com os 5 do seed base) para evitar RN2 ----
        List<Pessoa> moradoresExtras = new ArrayList<>();
        for (int i = 0; i < NOMES_MORADORES_EXTRA.length; i++) {
            try {
                Pessoa existente = pessoaRepository.findByEmail(EMAILS_MORADORES_EXTRA[i]).orElse(null);
                if (existente != null) {
                    moradoresExtras.add(existente);
                } else {
                    Pessoa p = criarPessoa(NOMES_MORADORES_EXTRA[i], EMAILS_MORADORES_EXTRA[i],
                            CPFS_MORADORES_EXTRA[i], TELEFONES_MORADORES_EXTRA[i], rnd.nextInt(30) + 5);
                    moradoresExtras.add(p);
                }
            } catch (Exception e) {
                log.warn("Falha ao criar pessoa {}: {}", EMAILS_MORADORES_EXTRA[i], e.getMessage());
            }
        }

        // ---- 2. Bairros e equipes: reaproveita existentes; completa se faltar ----
        List<Bairro> bairros = bairroRepository.findAllByOrderByNomeAsc();
        if (bairros.size() < 6) {
            String[] bairrosExtras = {"Oeste", "Noroeste", "Sudeste", "Sudoeste", "Centro Histórico", "Vila Nova"};
            for (int i = bairros.size(); i < 6; i++) {
                bairros.add(criarBairro(bairrosExtras[i]));
            }
        }

        List<Equipe> equipes = equipeRepository.findAllByOrderByNomeAsc();
        if (equipes.size() < 4) {
            String[] equipesExtras = {"Equipe de Trânsito", "Equipe de Limpeza", "Equipe de Manutenção", "Equipe de Fiscalização"};
            for (int i = equipes.size(); i < 4; i++) {
                equipes.add(criarEquipe(equipesExtras[i]));
            }
        }

        // ---- 3. Preparar todas as pessoas disponíveis (5 base + 15 extras = 20) ----
        // Filtrar: excluir (a) quem tem bloqueadaAte != null e ainda não venceu; (b) o administrador (emailAdmin)
        // e qualquer conta de equipe/admin (usando Papeis.ehAdmin)
        LocalDate hoje = LocalDate.now();
        this.todosMoradores = pessoaRepository.findAll().stream()
                .filter(p -> p.getBloqueadaAte() == null || p.getBloqueadaAte().isBefore(hoje))
                .filter(p -> !papeis.ehAdmin(p.getEmail()))
                .toList();

        // Se sobrarem menos de 10 moradores, crie moradores extras até chegar a 10
        if (this.todosMoradores.size() < 10) {
            int necessarios = 10 - this.todosMoradores.size();
            List<Pessoa> extrasCriados = new ArrayList<>();
            for (int i = 0; i < necessarios; i++) {
                int idx = NOMES_MORADORES_EXTRA.length + i;
                String nome = "Morador Extra " + (idx + 1);
                String email = "morador.extra." + (idx + 1) + "@exemplo.com";
                String cpf = String.format("%011d", 20000000000L + idx);
                String telefone = String.format("1198888%04d", 1000 + idx);
                try {
                    Pessoa p = criarPessoa(nome, email, cpf, telefone, rnd.nextInt(30) + 5);
                    extrasCriados.add(p);
                } catch (Exception e) {
                    log.warn("Falha ao criar morador extra {}: {}", email, e.getMessage());
                }
            }
            if (!extrasCriados.isEmpty()) {
                List<Pessoa> novaLista = new ArrayList<>(this.todosMoradores);
                novaLista.addAll(extrasCriados);
                this.todosMoradores = novaLista;
            }
        }

        if (this.todosMoradores.isEmpty()) {
            log.warn("Nenhum morador disponível para criar ocorrências");
            return;
        }

        // ---- 4. Planejar distribuição exata de status ----
        int total = volumeOcorrencias;
        int targetEncerradas = (int) Math.round(total * 0.30); // ~18
        int targetEmAndamento = (int) Math.round(total * 0.30); // ~18
        int targetAbertas = (int) Math.round(total * 0.25); // ~15
        int targetAtrasadas = total - targetEncerradas - targetEmAndamento - targetAbertas; // resto ~9

        // Garantir mínimo de encerradas para avaliações
        if (targetEncerradas < 10) targetEncerradas = 10;

        LocalDateTime agora = LocalDateTime.now();
        int criadas = 0;
        int encerradas = 0;
        int emAndamento = 0;
        int abertas = 0;
        int atrasadas = 0;
        int avaliacoesCriadas = 0;
        int apoiosCriados = 0;
        int falhas = 0;
        String primeiraFalhaMotivo = null;

        // Para distribuir均匀amente entre pessoas e evitar RN2, vamos criar ocorrências em "rodadas"
        // Cada pessoa cria no máximo 3 ocorrências por categoria+localização
        // Vamos atribuir cada ocorrência a uma pessoa específica de forma round-robin

        // Criar lista de configurações para cada ocorrência
        List<OcorrenciaConfig> configs = new ArrayList<>();

        // Gerar configs para ENCERRADAS
        for (int i = 0; i < targetEncerradas; i++) {
            configs.add(new OcorrenciaConfig(StatusSolicitacao.ENCERRADA, i));
        }
        // EM_ANDAMENTO
        for (int i = 0; i < targetEmAndamento; i++) {
            configs.add(new OcorrenciaConfig(StatusSolicitacao.EM_ANDAMENTO, i));
        }
        // ABERTAS
        for (int i = 0; i < targetAbertas; i++) {
            configs.add(new OcorrenciaConfig(StatusSolicitacao.ABERTA, i));
        }
        // ATRASADAS
        for (int i = 0; i < targetAtrasadas; i++) {
            configs.add(new OcorrenciaConfig(StatusSolicitacao.ATRASADA, i));
        }

        // Embaralhar para variar, mas manter determinístico
        // (Random 42 já garante determinismo, shuffle também será determinístico)
        // Não embaralhamos para manter ordem: primeiro encerradas, depois em andamento, etc.
        // Isso ajuda a distribuir pessoas uniformemente

        // Distribuir pessoas round-robin
        int pessoaIdx = 0;
        for (OcorrenciaConfig config : configs) {
            config.autor = todosMoradores.get(pessoaIdx);
            pessoaIdx = (pessoaIdx + 1) % todosMoradores.size();
        }

        // Agora criar as ocorrências
        for (OcorrenciaConfig config : configs) {
            try {
                boolean avaliacaoGravada = criarOcorrencia(config, rnd, agora);
                criadas++;
                switch (config.statusFinal) {
                    case ENCERRADA -> encerradas++;
                    case EM_ANDAMENTO -> emAndamento++;
                    case ABERTA -> abertas++;
                    case ATRASADA -> atrasadas++;
                }
                if (avaliacaoGravada) avaliacoesCriadas++;
                apoiosCriados += config.apoiosCriados;
            } catch (Exception e) {
                falhas++;
                if (primeiraFalhaMotivo == null) {
                    primeiraFalhaMotivo = e.getMessage();
                }
                log.warn("Falha ao criar ocorrência para {}: {}", config.autor.getEmail(), e.getMessage());
            }
        }

        // Rodar RN4 para marcar atrasadas (pode converter algumas ABERTAS/EM_ANDAMENTO para ATRASADA)
        try {
            solicitacaoService.atualizarSolicitacoesAtrasadas();
        } catch (Exception e) {
            log.warn("Falha ao atualizar atrasadas: {}", e.getMessage());
        }

        // Recontar após RN4
        List<Solicitacao> todas = solicitacaoRepository.findAll();
        encerradas = (int) todas.stream().filter(s -> s.getStatus() == StatusSolicitacao.ENCERRADA).count();
        emAndamento = (int) todas.stream().filter(s -> s.getStatus() == StatusSolicitacao.EM_ANDAMENTO).count();
        abertas = (int) todas.stream().filter(s -> s.getStatus() == StatusSolicitacao.ABERTA).count();
        atrasadas = (int) todas.stream().filter(s -> s.getStatus() == StatusSolicitacao.ATRASADA).count();

        // ---- 5. Avisos públicos (3) ----
        int avisosCriados = 0;
        if (avisoRepository != null) {
            try {
                String[] titulosAvisos = {
                    "Manutenção programada na rede de água",
                    "Interdição temporária para obras de drenagem",
                    "Limpeza de bueiros no centro da cidade"
                };
                CategoriaAviso[] catsAvisos = {CategoriaAviso.MANUTENCAO, CategoriaAviso.OBRAS, CategoriaAviso.LIMPEZA_PROGRAMADA};
                LocalDate hojeAviso = LocalDate.now();
                for (int i = 0; i < 3; i++) {
                    Aviso aviso = new Aviso();
                    aviso.setTitulo(titulosAvisos[i]);
                    aviso.setDescricao("Aviso de demonstração para teste do sistema. " + titulosAvisos[i] + " entre " +
                            hojeAviso.plusDays(1) + " e " + hojeAviso.plusDays(10) + ".");
                    aviso.setCategoria(catsAvisos[i]);
                    aviso.setInicio(hojeAviso.plusDays(1));
                    aviso.setFim(hojeAviso.plusDays(10));
                    aviso.setPublicado(true);
                    aviso.setAutor(emailAdmin);
                    avisoRepository.save(aviso);
                    avisosCriados++;
                }
            } catch (Exception e) {
                log.warn("Falha ao criar avisos: {}", e.getMessage());
            }
        }

        log.info("Seed de volume concluído: pessoasExtras={}, ocorrencias={} (encerradas={}, emAndamento={}, abertas={}, atrasadas={}), avaliacoes={}, apoios={}, avisos={}, falhas={}, primeiraFalhaMotivo={}",
                moradoresExtras.size(), criadas, encerradas, emAndamento, abertas, atrasadas, avaliacoesCriadas, apoiosCriados, avisosCriados, falhas, primeiraFalhaMotivo);
    }

    // Classe auxiliar para configurar cada ocorrência
    private static class OcorrenciaConfig {
        final StatusSolicitacao statusFinal;
        final int index;
        Pessoa autor;
        boolean avaliacaoCriada = false;
        int apoiosCriados = 0;

        OcorrenciaConfig(StatusSolicitacao statusFinal, int index) {
            this.statusFinal = statusFinal;
            this.index = index;
        }
    }

    private boolean criarOcorrencia(OcorrenciaConfig config, Random rnd, LocalDateTime agora) {
        Pessoa autor = config.autor;

        // Categoria: variar para evitar RN2 (mesma pessoa + mesma categoria + mesmo local)
        String categoria = CATEGORIAS[config.index % CATEGORIAS.length];

        // Prioridade: distribuir
        Prioridade prioridade;
        int prioIdx = config.index % 3;
        if (prioIdx == 0) prioridade = Prioridade.ALTA;
        else if (prioIdx == 1) prioridade = Prioridade.MEDIA;
        else prioridade = Prioridade.BAIXA;

        // Bairro
        List<Bairro> bairros = bairroRepository.findAllByOrderByNomeAsc();
        Bairro bairro = bairros.get(config.index % bairros.size());

        // Equipe (70% chance)
        List<Equipe> equipes = equipeRepository.findAllByOrderByNomeAsc();
        Equipe equipe = (rnd.nextDouble() < 0.70 && !equipes.isEmpty()) ? equipes.get(config.index % equipes.size()) : null;

        // Endereço: variar rua e número para evitar RN2 (mesmo local)
        String rua = RUAS[config.index % RUAS.length];
        int numero = 100 + (config.index * 7) % 900; // números variados
        String endereco = rua + ", " + numero + " - " + bairro.getNome();

        // Coordenadas com dispersão
        double deslocamentoLat = (rnd.nextDouble() - 0.5) * 0.06;
        double deslocamentoLng = (rnd.nextDouble() - 0.5) * 0.06;

        // Descrição
        String descricaoBase = DESCRICOES_BASE[config.index % DESCRICOES_BASE.length];
        String descricao = "[demo] " + descricaoBase;

        // Calcular datas baseado no status final
        LocalDateTime dataAbertura = agora;
        LocalDateTime dataEmAndamento = null;
        LocalDateTime dataEncerrada = null;

        int prazoDias = switch (prioridade) {
            case ALTA -> 2;
            case MEDIA -> 5;
            case BAIXA -> 10;
        };

        switch (config.statusFinal) {
            default -> {
                // não deve acontecer, mas garante inicialização
                dataAbertura = agora.minusDays(1);
            }
            case ENCERRADA -> {
                // Abriu há 5 a 180 dias (mais densidade nos últimos 60)
                double dp = rnd.nextDouble();
                int diasAtras;
                if (dp < 0.60) {
                    diasAtras = rnd.nextInt(60) + 5; // 5-64 dias
                } else {
                    diasAtras = rnd.nextInt(120) + 65; // 65-184 dias
                }
                dataAbertura = agora.minusDays(diasAtras);

                // Duração total: 1 a 25 dias
                int duracaoTotal = rnd.nextInt(25) + 1;
                int diasEmAndamento = Math.min(rnd.nextInt(duracaoTotal), duracaoTotal - 1);
                if (diasEmAndamento < 1) diasEmAndamento = 1;

                dataEmAndamento = dataAbertura.plusDays(diasEmAndamento);
                dataEncerrada = dataAbertura.plusDays(duracaoTotal);

                // Garantir que dataEncerrada seja antes de agora
                if (dataEncerrada.isAfter(agora.minusHours(1))) {
                    dataEncerrada = agora.minusHours(1);
                }
                if (dataEmAndamento.isAfter(dataEncerrada.minusHours(1))) {
                    dataEmAndamento = dataEncerrada.minusHours(1);
                }

                // Avaliação em ~60% das encerradas
                if (rnd.nextDouble() < 0.60) {
                    config.avaliacaoCriada = true;
                }
            }
            case EM_ANDAMENTO -> {
                // Abriu há 1 a (prazoDias-1) dias atrás (dentro do prazo)
                int maxDiasAtras = prazoDias - 1;
                if (maxDiasAtras < 1) maxDiasAtras = 1;
                int diasAtras = rnd.nextInt(maxDiasAtras) + 1;
                dataAbertura = agora.minusDays(diasAtras);

                // Em andamento há alguns dias (1 a diasAtras)
                int diasEmAndamento = Math.min(rnd.nextInt(diasAtras) + 1, diasAtras);
                dataEmAndamento = dataAbertura.plusDays(diasEmAndamento);

                if (dataEmAndamento.isAfter(agora.minusHours(1))) {
                    dataEmAndamento = agora.minusHours(1);
                }
            }
            case ABERTA -> {
                // Abriu recentemente, dentro do prazo: 1 a (prazoDias-1) dias atrás
                int maxDiasAtras = prazoDias - 1;
                if (maxDiasAtras < 1) maxDiasAtras = 1;
                int diasAtras = rnd.nextInt(maxDiasAtras) + 1;
                dataAbertura = agora.minusDays(diasAtras);
            }
            case ATRASADA -> {
                // Abriu há mais tempo que o prazo: prazoDias + 2 a prazoDias + 12 dias atrás
                int diasAtras = prazoDias + rnd.nextInt(10) + 2;
                dataAbertura = agora.minusDays(diasAtras);
            }
        }

        // Criar ocorrência
        Long solicitacaoId = abrirComBairro(autor, categoria, endereco, null, prioridade,
                descricao, deslocamentoLat, deslocamentoLng, bairro);

        // Atribuir equipe se houver (faz antes das mudanças de status para evitar conflitos de versão)
        if (equipe != null) {
            atribuir(solicitacaoId, equipe);
        }

        // Aplicar mudanças de status com datas corretas
        boolean avaliacaoGravada = false;
        switch (config.statusFinal) {
            case ENCERRADA -> {
                statusComDuracao(solicitacaoId, StatusSolicitacao.EM_ANDAMENTO,
                        equipe != null ? equipe.getNome() : "Equipe", null,
                        dataEmAndamento, dataAbertura);
                statusComDuracao(solicitacaoId, StatusSolicitacao.ENCERRADA,
                        equipe != null ? equipe.getNome() : "Equipe",
                        "Resolvido pela equipe responsável.",
                        dataEncerrada, dataAbertura);
                // Avaliação
                if (config.avaliacaoCriada) {
                    avaliacaoGravada = criarAvaliacao(solicitacaoId, autor, rnd);
                }
            }
            case EM_ANDAMENTO -> {
                statusComDuracao(solicitacaoId, StatusSolicitacao.EM_ANDAMENTO,
                        equipe != null ? equipe.getNome() : "Equipe", null,
                        dataEmAndamento, dataAbertura);
            }
            case ABERTA -> {
                // Já está ABERTA, apenas ajustar datas via query nativa (evita optimistic locking)
                jdbc.update(
                    "UPDATE solicitacoes SET data_abertura = ?, prazo = ? WHERE id = ?",
                    java.sql.Timestamp.valueOf(dataAbertura),
                    java.sql.Date.valueOf(calcularPrazo(dataAbertura.toLocalDate(), prioridade)),
                    solicitacaoId);
            }
            case ATRASADA -> {
                // A RN4 vai converter para ATRASADA automaticamente
                // Mas garantimos que o prazo já venceu via query nativa
                jdbc.update(
                    "UPDATE solicitacoes SET data_abertura = ?, prazo = ? WHERE id = ?",
                    java.sql.Timestamp.valueOf(dataAbertura),
                    java.sql.Date.valueOf(calcularPrazo(dataAbertura.toLocalDate(), prioridade)),
                    solicitacaoId);
            }
        }

        // Apoios da comunidade (0 a 8, de moradores diferentes, sem apoiar a própria)
        List<Pessoa> possiveisApoiadores = this.todosMoradores.stream()
                .filter(m -> !m.getEmail().equals(autor.getEmail()))
                .toList();
        int numApoios = rnd.nextInt(9); // 0 a 8
        for (int a = 0; a < numApoios && a < possiveisApoiadores.size(); a++) {
            try {
                comunidadeService.alternarApoio(solicitacaoId, possiveisApoiadores.get(a).getEmail());
                config.apoiosCriados++;
            } catch (Exception e) {
                // ignora se já apoiou ou erro
            }
        }
        return avaliacaoGravada;
    }

    private Pessoa criarPessoa(String nome, String email, String cpf, String telefone, int diasDeCadastro) {
        return criarPessoa(nome, email, cpf, telefone, diasDeCadastro, senha);
    }

    private Pessoa criarPessoa(String nome, String email, String cpf, String telefone, int diasDeCadastro, String senhaDaConta) {
        PessoaRequestDTO dto = new PessoaRequestDTO();
        dto.setNome(nome);
        dto.setEmail(email);
        dto.setCpf(cpf);
        dto.setTelefone(telefone);
        dto.setSenha(senhaDaConta);
        Pessoa pessoa = pessoaService.cadastrar(dto);
        pessoa.setDoisFatoresAtivo(false);
        pessoa = pessoaRepository.save(pessoa);
        jdbc.update("UPDATE pessoas SET data_cadastro = ? WHERE id = ?",
                java.sql.Date.valueOf(LocalDate.now().minusDays(diasDeCadastro)), pessoa.getId());
        return pessoa;
    }

    private Bairro criarBairro(String nome) {
        Bairro b = new Bairro();
        b.setNome(nome);
        b.setAtivo(true);
        return bairroRepository.save(b);
    }

    private Equipe criarEquipe(String nome) {
        Equipe e = new Equipe();
        e.setNome(nome);
        e.setAtiva(true);
        e.setDescricao("Equipe de demonstração: " + nome);
        return equipeRepository.save(e);
    }

    private Long abrirComBairro(Pessoa autor, String categoria, String endereco, String referencia, Prioridade prioridade,
                                String descricao, double deslocamentoLat, double deslocamentoLng, Bairro bairro) {
        ProblemaRequestDTO dto = new ProblemaRequestDTO();
        dto.setCategoria(categoria);
        dto.setLocalizacao(endereco);
        dto.setComplemento(referencia);
        dto.setDescricao(descricao);
        dto.setPrioridade(prioridade);
        dto.setLatitude(latitude + deslocamentoLat);
        dto.setLongitude(longitude + deslocamentoLng);
        Solicitacao s = solicitacaoService.registrarCompleto(dto, autor.getEmail());
        s.getProblema().setBairroOficial(bairro);
        problemaRepository.save(s.getProblema());
        return s.getId();
    }

    private void atribuir(Long solicitacaoId, Equipe equipe) {
        AtribuicaoRequestDTO dto = new AtribuicaoRequestDTO();
        dto.setEquipeId(equipe.getId());
        dto.setObservacao("Atribuição automática de seed de volume");
        atribuicaoService.atribuir(solicitacaoId, dto, emailAdmin);
    }

    private void statusComDuracao(Long id, StatusSolicitacao novo, String responsavel, String resolucao,
                                  LocalDateTime dataMudancaStatus, LocalDateTime dataAbertura) {
        SolicitacaoStatusUpdateDTO dto = new SolicitacaoStatusUpdateDTO();
        dto.setStatus(novo);
        dto.setResponsavel(responsavel);
        dto.setResolucao(resolucao);
        solicitacaoService.atualizarStatus(id, dto, emailAdmin);

        Solicitacao s = solicitacaoRepository.findById(id).orElseThrow();
        s.setDataAbertura(dataAbertura);
        s.setPrazo(calcularPrazo(dataAbertura.toLocalDate(), s.getProblema().getPrioridade()));
        solicitacaoRepository.save(s);

        List<Atualizacao> atualizacoes = atualizacaoRepository.findBySolicitacaoIdOrderByDataAscIdAsc(id);
        if (!atualizacoes.isEmpty()) {
            Atualizacao ultima = atualizacoes.get(atualizacoes.size() - 1);
            ultima.setData(dataMudancaStatus);
            atualizacaoRepository.save(ultima);
        }
        if (novo == StatusSolicitacao.ENCERRADA) {
            Solicitacao s2 = solicitacaoRepository.findById(id).orElseThrow();
            s2.setConcluidoEm(dataMudancaStatus);
            solicitacaoRepository.save(s2);
        }
    }

    private boolean criarAvaliacao(Long solicitacaoId, Pessoa autor, Random rnd) {
        try {
            int nota;
            double n = rnd.nextDouble();
            if (n < 0.10) nota = 1;
            else if (n < 0.15) nota = 2;
            else if (n < 0.30) nota = 3;
            else if (n < 0.55) nota = 4;
            else nota = 5;

            String[] comentarios = {
                "Atendimento dentro do prazo, equipe educada.",
                "Resolvido rápido, obrigado!",
                "Demorou um pouco mas resolveu.",
                "Poderia ser mais ágil, mas funcionou.",
                "Excelente atendimento, parabéns à equipe."
            };
            String comentario = comentarios[rnd.nextInt(comentarios.length)];

            AvaliacaoRequestDTO dto = new AvaliacaoRequestDTO();
            dto.setNota(nota);
            dto.setComentario(comentario);
            avaliacaoService.avaliar(solicitacaoId, dto, autor.getEmail());
            return true;
        } catch (Exception e) {
            log.warn("Falha ao criar avaliação para solicitação {}: {}", solicitacaoId, e.getMessage());
            return false;
        }
    }

    private LocalDate calcularPrazo(LocalDate dataBase, Prioridade prioridade) {
        return switch (prioridade) {
            case ALTA -> dataBase.plusDays(2);
            case MEDIA -> dataBase.plusDays(5);
            case BAIXA -> dataBase.plusDays(10);
        };
    }
}
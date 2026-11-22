package com.projeto.problemasurbanos.service;

import com.projeto.problemasurbanos.dto.AtribuicaoRequestDTO;
import com.projeto.problemasurbanos.dto.PessoaRequestDTO;
import com.projeto.problemasurbanos.dto.ProblemaRequestDTO;
import com.projeto.problemasurbanos.dto.SolicitacaoStatusUpdateDTO;
import com.projeto.problemasurbanos.entity.Atualizacao;
import com.projeto.problemasurbanos.entity.Bairro;
import com.projeto.problemasurbanos.entity.Equipe;
import com.projeto.problemasurbanos.entity.Pessoa;
import com.projeto.problemasurbanos.entity.Prioridade;
import com.projeto.problemasurbanos.entity.Solicitacao;
import com.projeto.problemasurbanos.entity.StatusSolicitacao;
import com.projeto.problemasurbanos.repository.AtualizacaoRepository;
import com.projeto.problemasurbanos.repository.BairroRepository;
import com.projeto.problemasurbanos.repository.EquipeRepository;
import com.projeto.problemasurbanos.repository.PessoaRepository;
import com.projeto.problemasurbanos.repository.ProblemaRepository;
import com.projeto.problemasurbanos.repository.SolicitacaoRepository;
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
import java.util.List;

/**
 * Seed: na primeira execucao com o banco vazio, cria pessoas e ocorrencias de demonstracao em estados variados
 * (aberta, em andamento, atrasada, encerrada), com comentarios, apoios, notificacoes e uma conta bloqueada.
 * Tudo passa pelos Services, entao as regras de negocio (prazo, RN1 a RN4) valem tambem para os dados de exemplo.
 *
 * Desligar: app.seed.ativo=false. Se o banco ja tiver pessoas (perfil "arquivo"), nada e alterado.
 */
@Component
@Order(2) // depois do CategoriaSeeder, que cria as categorias
@ConditionalOnProperty(name = "app.seed.ativo", havingValue = "true", matchIfMissing = true)
public class DadosDemoSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DadosDemoSeeder.class);

    private final PessoaService pessoaService;
    private final PessoaRepository pessoaRepository;
    private final SolicitacaoService solicitacaoService;
    private final SolicitacaoRepository solicitacaoRepository;
    private final ProblemaRepository problemaRepository;
    private final AtualizacaoRepository atualizacaoRepository;
    private final ComunidadeService comunidadeService;
    private final BairroRepository bairroRepository;
    private final EquipeRepository equipeRepository;
    private final AtribuicaoService atribuicaoService;
    private final JdbcTemplate jdbc;
    private final String emailAdmin;
    private final String senha;
    private final double latitude;
    private final double longitude;

    // Opcional: senha propria da conta da equipe. Vazia = a mesma senha de demonstracao (comportamento original).
    @Value("${app.seed.senha-admin:}")
    private String senhaAdmin = "";

    public DadosDemoSeeder(PessoaService pessoaService, PessoaRepository pessoaRepository,
                           SolicitacaoService solicitacaoService, SolicitacaoRepository solicitacaoRepository,
                           ProblemaRepository problemaRepository,
                           AtualizacaoRepository atualizacaoRepository, ComunidadeService comunidadeService,
                           BairroRepository bairroRepository, EquipeRepository equipeRepository,
                           AtribuicaoService atribuicaoService,
                           JdbcTemplate jdbc,
                           @Value("${app.admins:}") String admins,
                           @Value("${app.seed.senha:Demo@1234}") String senha,
                           @Value("${app.seed.latitude:-23.5505}") double latitude,
                           @Value("${app.seed.longitude:-46.6333}") double longitude) {
        this.pessoaService = pessoaService;
        this.pessoaRepository = pessoaRepository;
        this.solicitacaoService = solicitacaoService;
        this.solicitacaoRepository = solicitacaoRepository;
        this.problemaRepository = problemaRepository;
        this.atualizacaoRepository = atualizacaoRepository;
        this.comunidadeService = comunidadeService;
        this.bairroRepository = bairroRepository;
        this.equipeRepository = equipeRepository;
        this.atribuicaoService = atribuicaoService;
        this.jdbc = jdbc;
        // o administrador do seed e o primeiro e-mail de app.admins (se houver) ou admin@cidadeativa.com
        String primeiro = admins == null ? "" : admins.split(",")[0].trim().toLowerCase();
        this.emailAdmin = primeiro.isEmpty() ? "admin@cidadeativa.com" : primeiro;
        this.senha = senha;
        this.latitude = latitude;
        this.longitude = longitude;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (pessoaRepository.count() > 0) {
            return; // o banco ja tem dados: nao mexe
        }
        try {
            popular();
        } catch (Exception e) {
            // o sistema precisa subir mesmo se o seed falhar
            log.warn("Nao foi possivel carregar os dados de demonstracao: {}", e.getMessage(), e);
        }
    }

    // Publico para os testes chamarem direto e verem qualquer erro
    public void popular() {
        Pessoa admin = criarPessoa("Carla Menezes", emailAdmin, "52998224725", "11988880001", 45, senhaAdmin == null || senhaAdmin.isBlank() ? senha : senhaAdmin);
        Pessoa maria = criarPessoa("Maria Souza", "maria@exemplo.com", "11144477735", "11988880002", 30);
        Pessoa joao = criarPessoa("João Lima", "joao@exemplo.com", "39053344705", "11988880003", 25);
        Pessoa ana = criarPessoa("Ana Costa", "ana@exemplo.com", "93541134780", "11988880004", 20);
        Pessoa carlos = criarPessoa("Carlos Pereira", "carlos@exemplo.com", "16899535009", "11988880005", 60);

        // ---- bairros: usa os que ja existem (CategoriaSeeder nao cria; mas o seed pode ter bairros de perfil anterior ou cadastrados) ----
        // Se nao houver nenhum, cria 4 bairros demo (minimo 4 para o dashboard ter variedade; nao afeta testes pois so roda com banco vazio)
        List<Bairro> bairros = bairroRepository.findAllByOrderByNomeAsc();
        if (bairros.isEmpty()) {
            bairros.add(criarBairro("Centro"));
            bairros.add(criarBairro("Norte"));
            bairros.add(criarBairro("Sul"));
            bairros.add(criarBairro("Leste"));
        }

        // ---- equipes: usa as que ja existem; se nao houver, cria 3 demo ----
        List<Equipe> equipes = equipeRepository.findAllByOrderByNomeAsc();
        if (equipes.isEmpty()) {
            equipes.add(criarEquipe("Equipe de Obras"));
            equipes.add(criarEquipe("Equipe de Iluminação"));
            equipes.add(criarEquipe("Equipe de Drenagem"));
        }

        // ---- ocorrencias (autor, categoria, endereco, referencia, prioridade, descricao, deslocamento no mapa) ----
        // Distribui bairros ciclicamente entre as ocorrencias (garante pelo menos 4 bairros diferentes usados)
        Long o1 = abrirComBairro(maria, "BURACO", "Rua das Flores, 120 - Centro", "Em frente à padaria", Prioridade.ALTA,
                "Buraco grande na pista, já causou dano em dois carros. Tem risco para motos e ciclistas.", 0.004, -0.003, bairros.get(0));
        Long o2 = abrirComBairro(maria, "ILUMINACAO", "Av. Brasil, 455 - São José", "Poste 14, perto do ponto de ônibus", Prioridade.MEDIA,
                "Três postes seguidos com a lâmpada queimada. À noite a calçada fica totalmente escura.", -0.006, 0.005, bairros.get(1 % bairros.size()));
        abrirComBairro(joao, "SEMAFORO", "Cruzamento da Rua A com a Rua B", null, Prioridade.BAIXA,
                "O tempo do sinal para pedestres está muito curto, não dá para atravessar com calma.", 0.002, 0.007, bairros.get(2 % bairros.size()));
        Long o4 = abrirComBairro(ana, "DESCARTE_IRREGULAR", "Terreno baldio ao lado da escola municipal", null, Prioridade.MEDIA,
                "Acúmulo de entulho e lixo doméstico. Já tem mau cheiro e aparecem ratos.", -0.003, -0.008, bairros.get(3 % bairros.size()));
        Long o5 = abrirComBairro(maria, "ALAGAMENTO", "Rua do Rio, 88 - Ribeira", "Esquina com a travessa", Prioridade.ALTA,
                "O bueiro entope toda vez que chove e a água invade as calçadas e as lojas.", 0.007, 0.002, bairros.get(0));
        Long o6 = abrirComBairro(joao, "BURACO", "Rua Sete de Setembro, 300", null, Prioridade.MEDIA,
                "Asfalto cedendo na faixa da direita, o buraco aumenta a cada chuva.", -0.001, 0.003, bairros.get(1 % bairros.size()));
        Long o7 = abrirComBairro(ana, "QUEDA_ARVORE", "Praça da Matriz, em frente ao coreto", null, Prioridade.ALTA,
                "Galho grosso quebrou e está pendurado sobre o banco onde as pessoas sentam.", 0.001, -0.001, bairros.get(2 % bairros.size()));
        Long o8 = abrirComBairro(carlos, "ILUMINACAO", "Rua XV de Novembro, 45", null, Prioridade.BAIXA,
                "Lâmpada do poste na frente do prédio piscando há semanas.", -0.005, -0.004, bairros.get(3 % bairros.size()));
        Long o9 = abrirComBairro(joao, "ALAGAMENTO", "Av. das Palmeiras, 900", "Perto da passarela", Prioridade.ALTA,
                "Água parada na pista depois da chuva, os carros precisam desviar pela contramão.", 0.005, 0.006, bairros.get(0));
        Long o10 = abrirComBairro(ana, "SEMAFORO", "Rua Marechal Deodoro, 210", null, Prioridade.MEDIA,
                "O semáforo fica piscando em amarelo o dia todo, sem nunca abrir o verde.", -0.002, 0.001, bairros.get(1 % bairros.size()));

        // ---- atribuicao de equipes (usa AtribuicaoService para historico coerente) ----
        // o1, o6 -> Equipe de Obras; o2, o8 -> Equipe de Iluminação; o5, o9 -> Equipe de Drenagem; o10 -> Equipe de Trânsito (se houver) ou Drenagem
        Equipe eqObras = equipes.stream().filter(e -> e.getNome().contains("Obras")).findFirst().orElse(equipes.get(0));
        Equipe eqIlum = equipes.stream().filter(e -> e.getNome().contains("Iluminação")).findFirst().orElse(equipes.get(1 % equipes.size()));
        Equipe eqDren = equipes.stream().filter(e -> e.getNome().contains("Drenagem")).findFirst().orElse(equipes.get(2 % equipes.size()));
        atribuir(o1, eqObras);
        atribuir(o6, eqObras);
        atribuir(o2, eqIlum);
        atribuir(o8, eqIlum);
        atribuir(o5, eqDren);
        atribuir(o9, eqDren);
        atribuir(o10, eqDren);

        // ---- apoios da comunidade (ninguem apoia a propria ocorrencia) ----
        // Adicionados ANTES de encerrar o7, pois ENCERRADA nao aceita apoios
        comunidadeService.alternarApoio(o1, joao.getEmail());
        comunidadeService.alternarApoio(o1, ana.getEmail());
        comunidadeService.alternarApoio(o1, carlos.getEmail());
        comunidadeService.alternarApoio(o2, joao.getEmail());
        comunidadeService.alternarApoio(o2, ana.getEmail());
        comunidadeService.alternarApoio(o4, maria.getEmail());
        comunidadeService.alternarApoio(o7, maria.getEmail());
        comunidadeService.alternarApoio(o7, joao.getEmail());

        // ---- andamento feito pela equipe: encerradas passam por mudanca de status real com duracao 2-20 dias ----
        // Distribui aberturas em pelo menos 3 meses diferentes (set, out, nov) nos ultimos 6 meses
        LocalDateTime now = LocalDateTime.now();
        // o5: aberta ha 55 dias (setembro), EM_ANDAMENTO 10 dias depois, ENCERRADA com duracao 12 dias (concluida ha 43 dias)
        LocalDateTime dataAberturaO5 = now.minusDays(55);
        statusComDuracao(o5, StatusSolicitacao.EM_ANDAMENTO, "Equipe de Drenagem", null, now.minusDays(45), dataAberturaO5); // 10 dias depois da abertura
        statusComDuracao(o5, StatusSolicitacao.ENCERRADA, "Equipe de Drenagem", "Bueiro desobstruído e galeria limpa. Escoamento normalizado.", now.minusDays(43), dataAberturaO5); // duracao 12 dias
        // o8: aberta ha 40 dias (outubro), EM_ANDAMENTO 15 dias depois, ENCERRADA com duracao 7 dias (concluida ha 33 dias)
        LocalDateTime dataAberturaO8 = now.minusDays(40);
        statusComDuracao(o8, StatusSolicitacao.EM_ANDAMENTO, "Equipe de Iluminação", null, now.minusDays(25), dataAberturaO8); // 15 dias depois da abertura
        statusComDuracao(o8, StatusSolicitacao.ENCERRADA, "Equipe de Iluminação", "Lâmpada trocada por uma de LED.", now.minusDays(33), dataAberturaO8); // duracao 7 dias
        // o7: aberta ha 20 dias (novembro), EM_ANDAMENTO 2 dias depois, ENCERRADA com duracao 3 dias (concluida ha 17 dias)
        LocalDateTime dataAberturaO7 = now.minusDays(20);
        statusComDuracao(o7, StatusSolicitacao.EM_ANDAMENTO, "Equipe de Obras", null, now.minusDays(18), dataAberturaO7); // 2 dias depois da abertura
        statusComDuracao(o7, StatusSolicitacao.ENCERRADA, "Equipe de Obras", "Galho removido e area limpa.", now.minusDays(17), dataAberturaO7); // duracao 3 dias
        // o1: em andamento (nao encerrada) - aberta ha 40 dias, EM_ANDAMENTO 5 dias depois (35 dias atras) -> ATRASADA (prioridade ALTA = prazo 2 dias)
        statusComDuracao(o1, StatusSolicitacao.EM_ANDAMENTO, "Equipe de Obras", null, now.minusDays(35), now.minusDays(40));
        solicitacaoService.comentar(o1, "A equipe fez a vistoria e o reparo foi programado para esta semana.", emailAdmin, true);
        solicitacaoService.comentar(o1, "Obrigada! Coloquei uma sinalização provisória no local.", maria.getEmail(), false);
        // o2: em andamento - aberta ha 30 dias, EM_ANDAMENTO 3 dias depois (27 dias atras)
        statusComDuracao(o2, StatusSolicitacao.EM_ANDAMENTO, "Equipe de Iluminação", null, now.minusDays(27), now.minusDays(30));
        // o6: em andamento - aberta ha 25 dias, EM_ANDAMENTO 6 dias depois (19 dias atras) -> ATRASADA (prioridade MEDIA = prazo 5 dias)
        statusComDuracao(o6, StatusSolicitacao.EM_ANDAMENTO, "Equipe de Obras", null, now.minusDays(19), now.minusDays(25));
        // o9: em andamento - aberta ha 15 dias, EM_ANDAMENTO 6 dias depois (9 dias atras) -> ATRASADA (prioridade ALTA = prazo 2 dias)
        statusComDuracao(o9, StatusSolicitacao.EM_ANDAMENTO, "Equipe de Drenagem", null, now.minusDays(9), now.minusDays(15));
        // o10: em andamento - aberta ha 3 dias, EM_ANDAMENTO 1 dia depois (2 dias atras) -> ainda EM_ANDAMENTO (prioridade MEDIA = prazo 5 dias, vence daqui a 2 dias)
        statusComDuracao(o10, StatusSolicitacao.EM_ANDAMENTO, "Equipe de Drenagem", null, now.minusDays(2), now.minusDays(3));
        solicitacaoService.comentar(o10, "O técnico de trânsito vai ao local amanhã para ajustar a programação.", emailAdmin, true);

        // ---- datas: ocorrencias abertas ha alguns dias; algumas com prazo vencido (RN4 transforma em ATRASADA) ----
        // As datas de abertura jah estao corretas pelo statusComDuracao; so chamamos atualizarAtrasadas
        solicitacaoService.atualizarSolicitacoesAtrasadas();

        // ---- uma conta bloqueada, para a tela de Pessoas ----
        pessoaService.bloquear(carlos.getId(), 30);

        log.warn("Dados de DEMONSTRACAO carregados (5 pessoas, 10 ocorrencias) com senhas conhecidas. Nao use em producao: "
                + "ative o perfil prod (app.seed.ativo=false). Equipe: {} / morador: maria@exemplo.com / senha dos moradores: {}",
                admin.getEmail(), senha);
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
        pessoa.setDoisFatoresAtivo(false); // contas de demonstracao entram so com a senha
        pessoa = pessoaRepository.save(pessoa);
        // data_cadastro nao e atualizavel pelo JPA (updatable = false): o ajuste do seed vai direto no banco
        jdbc.update("UPDATE pessoas SET data_cadastro = ? WHERE id = ?", java.sql.Date.valueOf(LocalDate.now().minusDays(diasDeCadastro)), pessoa.getId());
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
        // define bairro oficial no problema e persiste
        s.getProblema().setBairroOficial(bairro);
        problemaRepository.save(s.getProblema());
        return s.getId();
    }

    private void atribuir(Long solicitacaoId, Equipe equipe) {
        AtribuicaoRequestDTO dto = new AtribuicaoRequestDTO();
        dto.setEquipeId(equipe.getId());
        dto.setObservacao("Atribuição automática de seed");
        atribuicaoService.atribuir(solicitacaoId, dto, emailAdmin);
    }

    private void status(Long id, StatusSolicitacao novo, String responsavel, String resolucao) {
        SolicitacaoStatusUpdateDTO dto = new SolicitacaoStatusUpdateDTO();
        dto.setStatus(novo);
        dto.setResponsavel(responsavel);
        dto.setResolucao(resolucao);
        solicitacaoService.atualizarStatus(id, dto, emailAdmin);
    }

    private void statusComDuracao(Long id, StatusSolicitacao novo, String responsavel, String resolucao,
                                LocalDateTime dataMudancaStatus, LocalDateTime dataAbertura) {
        // Altera status agora
        status(id, novo, responsavel, resolucao);
        // Recarrega entidade fresca apos a mudanca de status (evita optimistic locking)
        Solicitacao s = solicitacaoRepository.findById(id).orElseThrow();
        // Ajusta todas as datas para os valores absolutos corretos
        s.setDataAbertura(dataAbertura);
        s.setPrazo(calcularPrazo(dataAbertura.toLocalDate(), s.getProblema().getPrioridade()));
        solicitacaoRepository.save(s);
        // Atualiza a atualizacao de status mais recente (a que acabamos de criar)
        List<Atualizacao> atualizacoes = atualizacaoRepository.findBySolicitacaoIdOrderByDataAscIdAsc(id);
        if (!atualizacoes.isEmpty()) {
            Atualizacao ultima = atualizacoes.get(atualizacoes.size() - 1);
            ultima.setData(dataMudancaStatus);
            atualizacaoRepository.save(ultima);
        }
        // Se ENCERRADA, ajusta concluidoEm para a mesma data (recarrega entidade de novo)
        if (novo == StatusSolicitacao.ENCERRADA) {
            Solicitacao s2 = solicitacaoRepository.findById(id).orElseThrow();
            s2.setConcluidoEm(dataMudancaStatus);
            solicitacaoRepository.save(s2);
        }
    }

    // Calcula prazo conforme a prioridade (copia da logica do service)
    private LocalDate calcularPrazo(LocalDate dataBase, Prioridade prioridade) {
        return switch (prioridade) {
            case ALTA -> dataBase.plusDays(2);
            case MEDIA -> dataBase.plusDays(5);
            case BAIXA -> dataBase.plusDays(10);
        };
    }

}

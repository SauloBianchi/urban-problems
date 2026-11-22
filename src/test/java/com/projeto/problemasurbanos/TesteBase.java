package com.projeto.problemasurbanos;

import com.projeto.problemasurbanos.dto.PessoaRequestDTO;
import com.projeto.problemasurbanos.dto.ProblemaRequestDTO;
import com.projeto.problemasurbanos.dto.SolicitacaoStatusUpdateDTO;
import com.projeto.problemasurbanos.entity.Pessoa;
import com.projeto.problemasurbanos.entity.Prioridade;
import com.projeto.problemasurbanos.entity.Solicitacao;
import com.projeto.problemasurbanos.entity.StatusSolicitacao;
import com.projeto.problemasurbanos.repository.*;
import com.projeto.problemasurbanos.security.CodigoEmailService;
import com.projeto.problemasurbanos.service.*;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Base dos testes: sobe a aplicacao com banco H2 em memoria (perfil "test"), limpa as tabelas antes de cada teste
 * e troca o envio de e-mail por uma captura do codigo gerado.
 * Administrador dos testes: admin@teste.com.
 */
@SpringBootTest(properties = {
        "spring.config.import=optional:file:./nao-existe-nos-testes.properties",
        "spring.autoconfigure.exclude=org.springframework.boot.autoconfigure.security.oauth2.client.servlet.OAuth2ClientAutoConfiguration"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TesteBase.Config.class)
public abstract class TesteBase {

    protected static final String ADMIN_EMAIL = "admin@teste.com";
    protected static final String SENHA = "Senha#12345";
    private static final AtomicInteger SEQ = new AtomicInteger(1000);

    @TestConfiguration
    static class Config {
        @Bean
        @Primary
        CapturaCodigos capturaCodigos() {
            return new CapturaCodigos();
        }
    }

    // Em vez de enviar e-mail, guarda o ultimo codigo gerado para o teste poder digita-lo
    public static class CapturaCodigos extends CodigoEmailService {
        public volatile String ultimoCodigo;

        public CapturaCodigos() {
            super(null, "");
        }

        @Override
        public boolean enviar(String destino, String nome, String codigo, String assunto) {
            this.ultimoCodigo = codigo;
            return true;
        }
    }

    @Autowired protected MockMvc mvc;
    @Autowired protected CapturaCodigos captura;

    @Autowired protected PessoaService pessoaService;
    @Autowired protected ProblemaService problemaService;
    @Autowired protected SolicitacaoService solicitacaoService;
    @Autowired protected ComunidadeService comunidadeService;
    @Autowired protected NotificacaoService notificacaoService;
    @Autowired protected CategoriaService categoriaService;

    @Autowired protected PessoaRepository pessoaRepository;
    @Autowired protected ProblemaRepository problemaRepository;
    @Autowired protected SolicitacaoRepository solicitacaoRepository;
    @Autowired protected AtualizacaoRepository atualizacaoRepository;
    @Autowired protected AnexoRepository anexoRepository;
    @Autowired protected ApoioRepository apoioRepository;
    @Autowired protected NotificacaoRepository notificacaoRepository;
    @Autowired protected CategoriaRepository categoriaRepository;
    @Autowired protected EquipeRepository equipeRepository;
    @Autowired protected BairroRepository bairroRepository;
    @Autowired protected EquipamentoRepository equipamentoRepository;
    @Autowired protected ObraRepository obraRepository;
    @Autowired protected ObraAtualizacaoRepository obraAtualizacaoRepository;
    @Autowired protected ArquivoRepository arquivoRepository;
    @Autowired protected SecretariaRepository secretariaRepository;
    @Autowired protected FuncionarioRepository funcionarioRepository;
    @Autowired protected AvaliacaoRepository avaliacaoRepository;
    @Autowired protected AvaliacaoService avaliacaoService;
    @Autowired protected PreferenciaNotificacaoRepository preferenciaRepository;
    @Autowired protected AtribuicaoService atribuicaoService;
    @Autowired protected InfraestruturaRepository infraestruturaRepository;
    @Autowired protected IntervencaoRepository intervencaoRepository;
    @Autowired protected UsoMaterialRepository usoMaterialRepository;
    @Autowired protected AvisoRepository avisoRepository;
    @Autowired protected ServicoPublicoRepository servicoPublicoRepository;
    @Autowired protected AtividadeProgramadaRepository atividadeRepository;
    @Autowired protected FiscalizacaoRepository fiscalizacaoRepository;
    @Autowired protected FiscalizacaoHistoricoRepository fiscalizacaoHistoricoRepository;
    @Autowired protected OcorrenciaDetalheRepository ocorrenciaDetalheRepository;
    @Autowired protected HistoricoAlteracaoRepository historicoAlteracaoRepository;

    // Categorias sao mantidas (vem do seed); o resto e apagado respeitando as chaves estrangeiras
    @BeforeEach
    void limparBanco() {
        atividadeRepository.deleteAll();        // atividades apontam para bairros, equipes e secretarias
        avisoRepository.deleteAll();            // avisos apontam para bairros, secretarias, obras e servicos (a juncao aviso_bairros sai junto)
        servicoPublicoRepository.deleteAll();   // servicos apontam para secretarias
        usoMaterialRepository.deleteAll();      // materiais apontam para obras, intervencoes e equipes
        intervencaoRepository.deleteAll();      // intervencoes apontam para infraestruturas, obras, solicitacoes e equipes
        fiscalizacaoHistoricoRepository.deleteAll(); // historico e arquivos apontam para a fiscalizacao
        arquivoRepository.deleteAll();          // fotos e documentos apontam para equipamentos, obras e infraestruturas
        fiscalizacaoRepository.deleteAll();     // fiscalizacoes apontam para bairros e solicitacoes (apagadas depois)
        obraAtualizacaoRepository.deleteAll();
        obraRepository.deleteAll();
        equipamentoRepository.deleteAll();
        avaliacaoRepository.deleteAll();
        preferenciaRepository.deleteAll();
        funcionarioRepository.deleteAll();
        atualizacaoRepository.deleteAll();
        anexoRepository.deleteAll();
        apoioRepository.deleteAll();
        notificacaoRepository.deleteAll();
        ocorrenciaDetalheRepository.deleteAll(); // detalhes apontam para a solicitacao e para a secretaria
        historicoAlteracaoRepository.deleteAll();
        solicitacaoRepository.deleteAll();
        infraestruturaRepository.deleteAll(); // depois das solicitacoes (que apontam para ela) e antes dos bairros
        problemaRepository.deleteAll();
        pessoaRepository.deleteAll();
        bairroRepository.deleteAll();     // depois de pessoas e problemas, que apontam para o bairro
        secretariaRepository.deleteAll();
        equipeRepository.deleteAll(); // depois das solicitacoes e dos funcionarios, que apontam para a equipe
    }

    // ---------- fabricas ----------

    protected Pessoa novaPessoa(String prefixo) {
        int n = SEQ.incrementAndGet();
        PessoaRequestDTO dto = new PessoaRequestDTO();
        dto.setNome("Pessoa Teste " + prefixo);
        dto.setEmail(prefixo + n + "@teste.com");
        dto.setCpf(String.format("%011d", 10_000_000_000L + n));
        dto.setTelefone("(11) 98412-7634");
        dto.setSenha(SENHA);
        return pessoaService.cadastrar(dto);
    }

    protected ProblemaRequestDTO problema(String local, Prioridade prioridade) {
        ProblemaRequestDTO d = new ProblemaRequestDTO();
        d.setCategoria("BURACO");
        d.setLocalizacao(local);
        d.setDescricao("Buraco grande na pista, perigoso para motos");
        d.setPrioridade(prioridade);
        return d;
    }

    // Abre uma solicitacao pelo mesmo caminho da tela (problema + solicitacao numa transacao)
    protected Solicitacao abrir(Pessoa pessoa, String local, Prioridade prioridade) {
        return solicitacaoService.registrarCompleto(problema(local, prioridade), pessoa.getEmail());
    }

    // (nome diferente de "status" para nao esconder o status() do MockMvc usado nas outras classes)
    protected SolicitacaoStatusUpdateDTO dtoStatus(StatusSolicitacao s) {
        SolicitacaoStatusUpdateDTO d = new SolicitacaoStatusUpdateDTO();
        d.setStatus(s);
        return d;
    }

    // ---------- usuarios autenticados nas requisicoes ----------

    protected RequestPostProcessor como(Pessoa pessoa) {
        return SecurityMockMvcRequestPostProcessors.user(pessoa.getEmail()).roles("USER");
    }

    protected RequestPostProcessor admin() {
        return SecurityMockMvcRequestPostProcessors.user(ADMIN_EMAIL).roles("ADMIN", "USER");
    }
}

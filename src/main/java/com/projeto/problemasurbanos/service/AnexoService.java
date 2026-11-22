package com.projeto.problemasurbanos.service;

import com.projeto.problemasurbanos.entity.Anexo;
import com.projeto.problemasurbanos.entity.MomentoFoto;
import com.projeto.problemasurbanos.entity.Atualizacao;
import com.projeto.problemasurbanos.entity.Pessoa;
import com.projeto.problemasurbanos.entity.Solicitacao;
import com.projeto.problemasurbanos.entity.TipoAtualizacao;
import com.projeto.problemasurbanos.exception.BusinessException;
import com.projeto.problemasurbanos.exception.ResourceNotFoundException;
import com.projeto.problemasurbanos.repository.AnexoRepository;
import com.projeto.problemasurbanos.repository.AtualizacaoRepository;
import com.projeto.problemasurbanos.repository.PessoaRepository;
import com.projeto.problemasurbanos.repository.SolicitacaoRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

/** Fotos das solicitacoes: salvas em disco (pasta app.uploads); so o dono da solicitacao e a equipe acessam. */
@Service
public class AnexoService {

    public record ArquivoAnexo(String contentType, byte[] bytes) {}

    private static final long MAX_BYTES = 5L * 1024 * 1024;
    private static final int MAX_POR_SOLICITACAO = 5;

    private final Path pasta;
    private final SolicitacaoRepository solicitacaoRepository;
    private final AnexoRepository anexoRepository;
    private final AtualizacaoRepository atualizacaoRepository;
    private final PessoaRepository pessoaRepository;

    public AnexoService(@Value("${app.uploads:./uploads}") String diretorio,
                        SolicitacaoRepository solicitacaoRepository, AnexoRepository anexoRepository,
                        AtualizacaoRepository atualizacaoRepository, PessoaRepository pessoaRepository) throws IOException {
        this.pasta = Path.of(diretorio).toAbsolutePath().normalize();
        Files.createDirectories(this.pasta);
        this.solicitacaoRepository = solicitacaoRepository;
        this.anexoRepository = anexoRepository;
        this.atualizacaoRepository = atualizacaoRepository;
        this.pessoaRepository = pessoaRepository;
    }

    // app.uploads.limpeza=false desliga a remocao de arquivos sem registro (util com banco em memoria, que zera a cada execucao)
    @Value("${app.uploads.limpeza:true}")
    private boolean limpezaAtiva = true;

    private static final org.slf4j.Logger logLimpeza = org.slf4j.LoggerFactory.getLogger(AnexoService.class);

    /**
     * Apaga do disco arquivos que nao tem registro no banco (sobras de um envio cuja transacao falhou depois de gravar o arquivo).
     * So remove arquivos com mais de 24 horas, para nunca apagar um envio que ainda esta sendo concluido.
     * @return quantos arquivos foram removidos
     */
    @org.springframework.scheduling.annotation.Scheduled(initialDelay = 3_600_000, fixedDelay = 86_400_000)
    public int limparArquivosOrfaos() {
        if (!limpezaAtiva) {
            return 0;
        }
        java.util.Set<String> registrados = new java.util.HashSet<>(anexoRepository.nomesDeArquivos());
        java.time.Instant limite = java.time.Instant.now().minus(java.time.Duration.ofHours(24));
        int removidos = 0;
        try (java.util.stream.Stream<Path> arquivos = Files.list(pasta)) {
            for (Path arquivo : (Iterable<Path>) arquivos::iterator) {
                try {
                    if (Files.isRegularFile(arquivo)
                            && !registrados.contains(arquivo.getFileName().toString())
                            && Files.getLastModifiedTime(arquivo).toInstant().isBefore(limite)) {
                        Files.delete(arquivo);
                        removidos++;
                    }
                } catch (IOException e) {
                    logLimpeza.warn("Nao foi possivel remover o arquivo orfao {}", arquivo.getFileName());
                }
            }
        } catch (IOException e) {
            logLimpeza.warn("Nao foi possivel listar a pasta de uploads para a limpeza: {}", e.getMessage());
        }
        if (removidos > 0) {
            logLimpeza.info("Limpeza de uploads: {} arquivo(s) orfao(s) removido(s).", removidos);
        }
        return removidos;
    }

    private Solicitacao comAcesso(Long solicitacaoId, String email, boolean admin) {
        Solicitacao s = solicitacaoRepository.findById(solicitacaoId)
                .orElseThrow(() -> new ResourceNotFoundException("Solicitacao nao encontrada com id: " + solicitacaoId));
        if (!admin && !s.getPessoa().getEmail().equalsIgnoreCase(email)) {
            throw new AccessDeniedException("Voce nao tem acesso a esta solicitacao.");
        }
        return s;
    }

    @Transactional
    public Anexo salvar(Long solicitacaoId, MultipartFile arquivo, String email, boolean admin) {
        Solicitacao s = comAcesso(solicitacaoId, email, admin);
        if (arquivo == null || arquivo.isEmpty()) {
            throw new BusinessException("Selecione uma imagem.");
        }
        if (arquivo.getSize() > MAX_BYTES) {
            throw new BusinessException("A imagem deve ter no maximo 5 MB.");
        }
        if (anexoRepository.countBySolicitacaoId(solicitacaoId) >= MAX_POR_SOLICITACAO) {
            throw new BusinessException("Limite de " + MAX_POR_SOLICITACAO + " fotos por solicitacao.");
        }
        byte[] dados;
        try {
            dados = arquivo.getBytes();
        } catch (IOException e) {
            throw new BusinessException("Nao foi possivel ler o arquivo enviado.");
        }
        String[] tipo = detectarTipo(dados); // confere o conteudo real, nao so a extensao/Content-Type enviados

        String nomeArquivo = UUID.randomUUID() + "." + tipo[0];
        try {
            Files.write(pasta.resolve(nomeArquivo), dados);
        } catch (IOException e) {
            throw new BusinessException("Nao foi possivel salvar o arquivo.");
        }

        String original = arquivo.getOriginalFilename() == null ? "foto" : arquivo.getOriginalFilename();
        original = original.replaceAll("[\\\\/\\r\\n]", "_");
        if (original.length() > 150) original = original.substring(0, 150);

        Anexo a = new Anexo();
        a.setSolicitacao(s);
        a.setArquivo(nomeArquivo);
        a.setNomeOriginal(original);
        a.setContentType(tipo[1]);
        a.setTamanho(dados.length);
        a = anexoRepository.save(a);

        Atualizacao at = new Atualizacao();
        at.setSolicitacao(s);
        at.setTipo(TipoAtualizacao.ANEXO);
        at.setTexto("Foto adicionada: " + original);
        at.setAutor(pessoaRepository.findByEmail(email).map(Pessoa::getNome).orElse(email));
        atualizacaoRepository.save(at);
        return a;
    }

    /** Marca a foto como "antes" ou "depois" do atendimento (nulo remove a marca). So a equipe chama (ver SecurityConfig). */
    @Transactional
    public Anexo marcarMomento(Long anexoId, MomentoFoto momento) {
        Anexo a = anexoRepository.findById(anexoId).orElseThrow(() -> new ResourceNotFoundException("Foto nao encontrada."));
        a.setMomento(momento);
        return anexoRepository.save(a);
    }

    @Transactional(readOnly = true)
    public List<Anexo> listar(Long solicitacaoId, String email, boolean admin) {
        comAcesso(solicitacaoId, email, admin);
        return anexoRepository.findBySolicitacaoIdOrderByIdAsc(solicitacaoId);
    }

    @Transactional(readOnly = true)
    public ArquivoAnexo carregar(Long anexoId, String email, boolean admin) {
        Anexo a = anexoRepository.findById(anexoId)
                .orElseThrow(() -> new ResourceNotFoundException("Foto nao encontrada."));
        comAcesso(a.getSolicitacao().getId(), email, admin);
        try {
            return new ArquivoAnexo(a.getContentType(), Files.readAllBytes(pasta.resolve(a.getArquivo())));
        } catch (IOException e) {
            throw new ResourceNotFoundException("Arquivo nao encontrado no servidor.");
        }
    }

    // {extensao, content-type} pelos primeiros bytes (JPEG, PNG ou WEBP)
    static String[] detectarTipo(byte[] b) {
        if (b.length > 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) {
            return new String[]{"jpg", "image/jpeg"};
        }
        if (b.length > 8 && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G') {
            return new String[]{"png", "image/png"};
        }
        if (b.length > 12 && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P') {
            return new String[]{"webp", "image/webp"};
        }
        throw new BusinessException("Envie imagens JPG, PNG ou WEBP.");
    }
}

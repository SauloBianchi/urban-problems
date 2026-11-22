package com.projeto.problemasurbanos.service;

import com.projeto.problemasurbanos.dto.ArquivoResponseDTO;
import com.projeto.problemasurbanos.entity.Arquivo;
import com.projeto.problemasurbanos.entity.CategoriaArquivo;
import com.projeto.problemasurbanos.entity.Equipamento;
import com.projeto.problemasurbanos.entity.Fiscalizacao;
import com.projeto.problemasurbanos.entity.Infraestrutura;
import com.projeto.problemasurbanos.entity.Obra;
import com.projeto.problemasurbanos.exception.BusinessException;
import com.projeto.problemasurbanos.exception.ResourceNotFoundException;
import com.projeto.problemasurbanos.repository.ArquivoRepository;
import com.projeto.problemasurbanos.repository.EquipamentoRepository;
import com.projeto.problemasurbanos.repository.FiscalizacaoRepository;
import com.projeto.problemasurbanos.repository.InfraestruturaRepository;
import com.projeto.problemasurbanos.repository.ObraRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * Fotos e documentos de equipamentos, obras, infraestruturas e fiscalizacoes. Salvos em disco (subpasta "arquivos" de app.uploads) com nome gerado (UUID);
 * o tipo e conferido pelo CONTEUDO do arquivo (JPEG, PNG, WEBP e, para documentos, PDF), nunca so pela extensao enviada.
 * Quem envia e apaga e a administracao; cidadaos so baixam arquivos marcados como publicos de itens visiveis.
 */
@Service
public class ArquivoService {

    private static final Logger log = LoggerFactory.getLogger(ArquivoService.class);

    private static final long MAX_IMAGEM = 5L * 1024 * 1024;
    private static final long MAX_PDF = 10L * 1024 * 1024;
    private static final int MAX_POR_ENTIDADE = 40;

    public record Conteudo(String contentType, byte[] bytes, String nomeOriginal) {}

    private final Path pasta;
    private final ArquivoRepository arquivoRepository;
    private final EquipamentoRepository equipamentoRepository;
    private final ObraRepository obraRepository;
    private final InfraestruturaRepository infraestruturaRepository;
    private final FiscalizacaoRepository fiscalizacaoRepository;

    @Value("${app.uploads.limpeza:true}")
    private boolean limpezaAtiva = true;

    public ArquivoService(@Value("${app.uploads:./uploads}") String diretorio, ArquivoRepository arquivoRepository,
                          EquipamentoRepository equipamentoRepository, ObraRepository obraRepository,
                          InfraestruturaRepository infraestruturaRepository, FiscalizacaoRepository fiscalizacaoRepository) throws IOException {
        this.pasta = Path.of(diretorio).toAbsolutePath().normalize().resolve("arquivos");
        Files.createDirectories(this.pasta);
        this.arquivoRepository = arquivoRepository;
        this.equipamentoRepository = equipamentoRepository;
        this.obraRepository = obraRepository;
        this.infraestruturaRepository = infraestruturaRepository;
        this.fiscalizacaoRepository = fiscalizacaoRepository;
    }

    @Transactional
    public Arquivo enviarParaEquipamento(Long equipamentoId, MultipartFile arquivo, CategoriaArquivo categoria,
                                         String titulo, Boolean publico, String autor) {
        Equipamento e = equipamentoRepository.findById(equipamentoId)
                .orElseThrow(() -> new ResourceNotFoundException("Equipamento nao encontrado com id: " + equipamentoId));
        if (arquivoRepository.countByEquipamentoId(equipamentoId) >= MAX_POR_ENTIDADE) {
            throw new BusinessException("Limite de " + MAX_POR_ENTIDADE + " arquivos por equipamento.");
        }
        Arquivo a = new Arquivo();
        a.setEquipamento(e);
        return armazenar(a, arquivo, categoria, titulo, publico, autor);
    }

    @Transactional
    public Arquivo enviarParaObra(Long obraId, MultipartFile arquivo, CategoriaArquivo categoria,
                                  String titulo, Boolean publico, String autor) {
        Obra o = obraRepository.findById(obraId)
                .orElseThrow(() -> new ResourceNotFoundException("Obra nao encontrada com id: " + obraId));
        if (arquivoRepository.countByObraId(obraId) >= MAX_POR_ENTIDADE) {
            throw new BusinessException("Limite de " + MAX_POR_ENTIDADE + " arquivos por obra.");
        }
        Arquivo a = new Arquivo();
        a.setObra(o);
        return armazenar(a, arquivo, categoria, titulo, publico, autor);
    }

    @Transactional
    public Arquivo enviarParaInfraestrutura(Long infraestruturaId, MultipartFile arquivo, CategoriaArquivo categoria,
                                            String titulo, Boolean publico, String autor) {
        Infraestrutura i = infraestruturaRepository.findById(infraestruturaId)
                .orElseThrow(() -> new ResourceNotFoundException("Infraestrutura nao encontrada com id: " + infraestruturaId));
        if (arquivoRepository.countByInfraestruturaId(infraestruturaId) >= MAX_POR_ENTIDADE) {
            throw new BusinessException("Limite de " + MAX_POR_ENTIDADE + " arquivos por infraestrutura.");
        }
        Arquivo a = new Arquivo();
        a.setInfraestrutura(i);
        return armazenar(a, arquivo, categoria, titulo, publico, autor);
    }

    @Transactional
    public Arquivo enviarParaFiscalizacao(Long fiscalizacaoId, MultipartFile arquivo, CategoriaArquivo categoria,
                                          String titulo, Boolean publico, String autor) {
        Fiscalizacao f = fiscalizacaoRepository.findById(fiscalizacaoId)
                .orElseThrow(() -> new ResourceNotFoundException("Fiscalizacao nao encontrada com id: " + fiscalizacaoId));
        if (arquivoRepository.countByFiscalizacaoId(fiscalizacaoId) >= MAX_POR_ENTIDADE) {
            throw new BusinessException("Limite de " + MAX_POR_ENTIDADE + " arquivos por fiscalizacao.");
        }
        Arquivo a = new Arquivo();
        a.setFiscalizacao(f);
        return armazenar(a, arquivo, categoria, titulo, publico, autor);
    }

    @Transactional(readOnly = true)
    public List<ArquivoResponseDTO> listarDoEquipamento(Long equipamentoId, boolean admin) {
        return arquivoRepository.findByEquipamentoIdOrderByDataDescIdDesc(equipamentoId).stream()
                .filter(a -> admin || a.isPublico()).map(ArquivoResponseDTO::new).toList();
    }

    @Transactional(readOnly = true)
    public List<ArquivoResponseDTO> listarDaObra(Long obraId, boolean admin) {
        return arquivoRepository.findByObraIdOrderByDataDescIdDesc(obraId).stream()
                .filter(a -> admin || a.isPublico()).map(ArquivoResponseDTO::new).toList();
    }

    @Transactional(readOnly = true)
    public List<ArquivoResponseDTO> listarDaInfraestrutura(Long infraestruturaId, boolean admin) {
        return arquivoRepository.findByInfraestruturaIdOrderByDataDescIdDesc(infraestruturaId).stream()
                .filter(a -> admin || a.isPublico()).map(ArquivoResponseDTO::new).toList();
    }

    @Transactional(readOnly = true)
    public List<ArquivoResponseDTO> listarDaFiscalizacao(Long fiscalizacaoId) {
        return arquivoRepository.findByFiscalizacaoIdOrderByDataDescIdDesc(fiscalizacaoId).stream().map(ArquivoResponseDTO::new).toList();
    }

    @Transactional(readOnly = true)
    public Conteudo carregar(Long id, boolean admin) {
        Arquivo a = obter(id);
        if (!admin && !visivelAoCidadao(a)) {
            throw new ResourceNotFoundException("Arquivo nao encontrado.");
        }
        try {
            return new Conteudo(a.getTipoConteudo(), Files.readAllBytes(pasta.resolve(a.getArquivo())), a.getNomeOriginal());
        } catch (IOException e) {
            throw new ResourceNotFoundException("Arquivo nao encontrado no servidor.");
        }
    }

    @Transactional
    public void excluir(Long id) {
        Arquivo a = obter(id);
        arquivoRepository.delete(a);
        apagarDoDisco(a);
    }

    @Transactional
    public void apagarDoEquipamento(Long equipamentoId) {
        List<Arquivo> lista = arquivoRepository.findByEquipamentoIdOrderByDataDescIdDesc(equipamentoId);
        arquivoRepository.deleteAll(lista);
        lista.forEach(this::apagarDoDisco);
    }

    @Transactional
    public void apagarDaObra(Long obraId) {
        List<Arquivo> lista = arquivoRepository.findByObraIdOrderByDataDescIdDesc(obraId);
        arquivoRepository.deleteAll(lista);
        lista.forEach(this::apagarDoDisco);
    }

    @Transactional
    public void apagarDaInfraestrutura(Long infraestruturaId) {
        List<Arquivo> lista = arquivoRepository.findByInfraestruturaIdOrderByDataDescIdDesc(infraestruturaId);
        arquivoRepository.deleteAll(lista);
        lista.forEach(this::apagarDoDisco);
    }

    @Transactional
    public void apagarDaFiscalizacao(Long fiscalizacaoId) {
        List<Arquivo> lista = arquivoRepository.findByFiscalizacaoIdOrderByDataDescIdDesc(fiscalizacaoId);
        arquivoRepository.deleteAll(lista);
        lista.forEach(this::apagarDoDisco);
    }

    /** Remove da pasta arquivos sem registro no banco e com mais de 24 h (sobras de envios que falharam). */
    @Scheduled(initialDelay = 3_600_000, fixedDelay = 86_400_000)
    public int limparArquivosOrfaos() {
        if (!limpezaAtiva) {
            return 0;
        }
        Set<String> registrados = new HashSet<>(arquivoRepository.nomesDeArquivos());
        Instant limite = Instant.now().minus(Duration.ofHours(24));
        int removidos = 0;
        try (Stream<Path> arquivos = Files.list(pasta)) {
            for (Path arquivo : (Iterable<Path>) arquivos::iterator) {
                try {
                    if (Files.isRegularFile(arquivo) && !registrados.contains(arquivo.getFileName().toString())
                            && Files.getLastModifiedTime(arquivo).toInstant().isBefore(limite)) {
                        Files.delete(arquivo);
                        removidos++;
                    }
                } catch (IOException e) {
                    log.warn("Nao foi possivel remover o arquivo orfao {}", arquivo.getFileName());
                }
            }
        } catch (IOException e) {
            log.warn("Nao foi possivel listar a pasta de arquivos para a limpeza: {}", e.getMessage());
        }
        if (removidos > 0) {
            log.info("Limpeza de arquivos: {} orfao(s) removido(s).", removidos);
        }
        return removidos;
    }

    private Arquivo armazenar(Arquivo a, MultipartFile arquivo, CategoriaArquivo categoria, String titulo,
                              Boolean publico, String autor) {
        if (arquivo == null || arquivo.isEmpty()) {
            throw new BusinessException("Selecione um arquivo.");
        }
        CategoriaArquivo cat = categoria == null ? CategoriaArquivo.FOTO : categoria;
        byte[] dados;
        try {
            dados = arquivo.getBytes();
        } catch (IOException e) {
            throw new BusinessException("Nao foi possivel ler o arquivo enviado.");
        }
        String[] tipo = detectarTipo(dados, !cat.isSoImagem()); // {extensao, content-type}
        boolean pdf = tipo[1].equals("application/pdf");
        if (dados.length > (pdf ? MAX_PDF : MAX_IMAGEM)) {
            throw new BusinessException(pdf ? "O PDF deve ter no maximo 10 MB." : "A imagem deve ter no maximo 5 MB.");
        }

        String nomeEmDisco = UUID.randomUUID() + "." + tipo[0];
        try {
            Files.write(pasta.resolve(nomeEmDisco), dados);
        } catch (IOException e) {
            throw new BusinessException("Nao foi possivel salvar o arquivo.");
        }

        String original = arquivo.getOriginalFilename() == null ? "arquivo" : arquivo.getOriginalFilename();
        original = original.replaceAll("[\\\\/\\r\\n]", "_");
        if (original.length() > 150) {
            original = original.substring(0, 150);
        }
        String t = (titulo == null || titulo.isBlank()) ? original : titulo.trim();
        if (t.length() > 150) {
            t = t.substring(0, 150);
        }

        a.setCategoria(cat);
        a.setTitulo(t);
        a.setNomeOriginal(original);
        a.setArquivo(nomeEmDisco);
        a.setTipoConteudo(tipo[1]);
        a.setTamanho(dados.length);
        a.setPublico(publico == null || publico);
        a.setEnviadoPor(autor);
        return arquivoRepository.save(a);
    }

    // PDF so para documentos; imagens (JPEG, PNG, WEBP) reaproveitam a deteccao ja usada nas fotos das ocorrencias
    private String[] detectarTipo(byte[] b, boolean permitirPdf) {
        if (permitirPdf && b.length > 5 && b[0] == '%' && b[1] == 'P' && b[2] == 'D' && b[3] == 'F' && b[4] == '-') {
            return new String[]{"pdf", "application/pdf"};
        }
        try {
            return AnexoService.detectarTipo(b);
        } catch (BusinessException e) {
            throw new BusinessException(permitirPdf ? "Envie imagens JPG, PNG, WEBP ou um PDF." : "Envie imagens JPG, PNG ou WEBP.");
        }
    }

    private boolean visivelAoCidadao(Arquivo a) {
        if (!a.isPublico()) {
            return false;
        }
        if (a.getEquipamento() != null) {
            return a.getEquipamento().isAtivo();
        }
        if (a.getInfraestrutura() != null) {
            return false; // infraestrutura e um modulo da equipe: nenhum arquivo dela e servido a cidadaos
        }
        if (a.getFiscalizacao() != null) {
            return false; // fiscalizacao e um modulo da equipe: nenhum arquivo dela e servido a cidadaos
        }
        return a.getObra() != null && a.getObra().isPublica();
    }

    private void apagarDoDisco(Arquivo a) {
        try {
            Files.deleteIfExists(pasta.resolve(a.getArquivo()));
        } catch (IOException e) {
            log.warn("Nao foi possivel apagar o arquivo {} do disco (a limpeza de orfaos remove depois).", a.getArquivo());
        }
    }

    private Arquivo obter(Long id) {
        return arquivoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Arquivo nao encontrado com id: " + id));
    }
}

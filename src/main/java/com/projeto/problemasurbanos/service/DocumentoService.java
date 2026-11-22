package com.projeto.problemasurbanos.service;

import com.projeto.problemasurbanos.dto.DocumentoResponseDTO;
import com.projeto.problemasurbanos.dto.PaginaDTO;
import com.projeto.problemasurbanos.entity.Arquivo;
import com.projeto.problemasurbanos.entity.CategoriaArquivo;
import com.projeto.problemasurbanos.exception.BusinessException;
import com.projeto.problemasurbanos.repository.ArquivoRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

/**
 * Aba administrativa "Documentos e laudos": consulta TODOS os arquivos (de equipamentos, obras, infraestruturas e fiscalizacoes)
 * e anexa um documento a qualquer uma dessas entidades pelo upload seguro que ja existe (ArquivoService: conteudo real, nome
 * UUID, limites, publico/interno). Download e exclusao continuam em /arquivos/{id}. So administracao.
 */
@Service
public class DocumentoService {

    public static final Set<String> ENTIDADES = Set.of("EQUIPAMENTO", "OBRA", "INFRAESTRUTURA", "FISCALIZACAO");

    private static final LocalDateTime DATA_MINIMA = LocalDate.of(1900, 1, 1).atStartOfDay();
    private static final LocalDateTime DATA_MAXIMA = LocalDate.of(2999, 12, 31).atTime(LocalTime.MAX);
    private static final List<CategoriaArquivo> FOTOS = Arrays.stream(CategoriaArquivo.values()).filter(CategoriaArquivo::isSoImagem).toList();

    private final ArquivoRepository arquivoRepository;
    private final ArquivoService arquivoService;

    public DocumentoService(ArquivoRepository arquivoRepository, ArquivoService arquivoService) {
        this.arquivoRepository = arquivoRepository;
        this.arquivoService = arquivoService;
    }

    @Transactional(readOnly = true)
    public PaginaDTO<DocumentoResponseDTO> consultar(CategoriaArquivo categoria, String tipoEntidade, Long entidadeId, String autor, LocalDate de,
                                                     LocalDate ate, String busca, boolean incluirFotos, int pagina, int tamanho) {
        String tipo = normalizarTipo(tipoEntidade, false);
        if (entidadeId != null && tipo == null) {
            throw new BusinessException("Informe o tipo da entidade junto com o id dela.");
        }
        if (de != null && ate != null && ate.isBefore(de)) {
            throw new BusinessException("A data final nao pode ser anterior a data inicial.");
        }
        PageRequest pr = PageRequest.of(Math.max(0, pagina), Math.min(Math.max(1, tamanho), 50), Sort.by(Sort.Order.desc("data"), Sort.Order.desc("id")));
        return new PaginaDTO<>(arquivoRepository.consultarDocumentos(incluirFotos, FOTOS, categoria, de == null ? DATA_MINIMA : de.atStartOfDay(),
                ate == null ? DATA_MAXIMA : ate.atTime(LocalTime.MAX), vazioParaNulo(autor), vazioParaNulo(busca), tipo, entidadeId, pr), DocumentoResponseDTO::new);
    }

    @Transactional
    public DocumentoResponseDTO anexar(String tipoEntidade, Long entidadeId, MultipartFile arquivo, CategoriaArquivo categoria, String titulo,
                                       Boolean publico, String autor) {
        String tipo = normalizarTipo(tipoEntidade, true);
        if (entidadeId == null) {
            throw new BusinessException("Informe o id da entidade.");
        }
        Arquivo a = switch (tipo) {
            case "EQUIPAMENTO" -> arquivoService.enviarParaEquipamento(entidadeId, arquivo, categoria, titulo, publico, autor);
            case "OBRA" -> arquivoService.enviarParaObra(entidadeId, arquivo, categoria, titulo, publico, autor);
            case "INFRAESTRUTURA" -> arquivoService.enviarParaInfraestrutura(entidadeId, arquivo, categoria, titulo, publico, autor);
            default -> arquivoService.enviarParaFiscalizacao(entidadeId, arquivo, categoria, titulo, publico, autor);
        };
        return new DocumentoResponseDTO(a);
    }

    private String normalizarTipo(String tipo, boolean obrigatorio) {
        if (tipo == null || tipo.isBlank()) {
            if (obrigatorio) {
                throw new BusinessException("Informe o tipo da entidade (EQUIPAMENTO, OBRA, INFRAESTRUTURA ou FISCALIZACAO).");
            }
            return null;
        }
        String t = tipo.trim().toUpperCase();
        if (!ENTIDADES.contains(t)) {
            throw new BusinessException("Tipo de entidade invalido: " + tipo + ". Use EQUIPAMENTO, OBRA, INFRAESTRUTURA ou FISCALIZACAO.");
        }
        return t;
    }

    private static String vazioParaNulo(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }
}

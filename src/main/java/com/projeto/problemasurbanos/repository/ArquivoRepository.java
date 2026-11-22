package com.projeto.problemasurbanos.repository;

import com.projeto.problemasurbanos.entity.Arquivo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ArquivoRepository extends JpaRepository<Arquivo, Long> {
    List<Arquivo> findByEquipamentoIdOrderByDataDescIdDesc(Long equipamentoId);
    List<Arquivo> findByObraIdOrderByDataDescIdDesc(Long obraId);
    List<Arquivo> findByInfraestruturaIdOrderByDataDescIdDesc(Long infraestruturaId);
    long countByInfraestruturaId(Long infraestruturaId);
    List<Arquivo> findByFiscalizacaoIdOrderByDataDescIdDesc(Long fiscalizacaoId);
    long countByFiscalizacaoId(Long fiscalizacaoId);
    // Aba "Documentos": todos os arquivos de qualquer entidade, com filtros opcionais. tipoEntidade (EQUIPAMENTO, OBRA, INFRAESTRUTURA,
    // FISCALIZACAO) deve vir junto com entidadeId (os ids de tipos diferentes se repetem). Fotos so entram se incluirFotos = true.
    @org.springframework.data.jpa.repository.Query("select a from Arquivo a where (:incluirFotos = true or a.categoria not in :fotos)"
            + " and (:categoria is null or a.categoria = :categoria)"
            + " and a.data >= :de and a.data <= :ate"
            + " and (:autor is null or lower(a.enviadoPor) like lower(concat('%', :autor, '%')))"
            + " and (:busca is null or lower(a.titulo) like lower(concat('%', :busca, '%')))"
            + " and (:tipo is null or (:tipo = 'EQUIPAMENTO' and a.equipamento is not null) or (:tipo = 'OBRA' and a.obra is not null)"
            + "      or (:tipo = 'INFRAESTRUTURA' and a.infraestrutura is not null) or (:tipo = 'FISCALIZACAO' and a.fiscalizacao is not null))"
            + " and (:entidadeId is null or (:tipo = 'EQUIPAMENTO' and a.equipamento.id = :entidadeId) or (:tipo = 'OBRA' and a.obra.id = :entidadeId)"
            + "      or (:tipo = 'INFRAESTRUTURA' and a.infraestrutura.id = :entidadeId) or (:tipo = 'FISCALIZACAO' and a.fiscalizacao.id = :entidadeId))")
    org.springframework.data.domain.Page<Arquivo> consultarDocumentos(@org.springframework.data.repository.query.Param("incluirFotos") boolean incluirFotos,
            @org.springframework.data.repository.query.Param("fotos") java.util.Collection<com.projeto.problemasurbanos.entity.CategoriaArquivo> fotos,
            @org.springframework.data.repository.query.Param("categoria") com.projeto.problemasurbanos.entity.CategoriaArquivo categoria,
            @org.springframework.data.repository.query.Param("de") java.time.LocalDateTime de,
            @org.springframework.data.repository.query.Param("ate") java.time.LocalDateTime ate,
            @org.springframework.data.repository.query.Param("autor") String autor,
            @org.springframework.data.repository.query.Param("busca") String busca,
            @org.springframework.data.repository.query.Param("tipo") String tipo,
            @org.springframework.data.repository.query.Param("entidadeId") Long entidadeId,
            org.springframework.data.domain.Pageable pageable);

    long countByEquipamentoId(Long equipamentoId);
    long countByObraId(Long obraId);

    // Nomes de arquivo registrados (sem carregar nada alem do nome): usado na limpeza de arquivos orfaos
    @Query("select a.arquivo from Arquivo a")
    List<String> nomesDeArquivos();
}

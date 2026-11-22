package com.projeto.problemasurbanos.service;

import com.projeto.problemasurbanos.dto.ConsultaMateriaisDTO;
import com.projeto.problemasurbanos.dto.PaginaDTO;
import com.projeto.problemasurbanos.dto.UsoMaterialRequestDTO;
import com.projeto.problemasurbanos.dto.UsoMaterialResponseDTO;
import com.projeto.problemasurbanos.entity.Equipe;
import com.projeto.problemasurbanos.entity.Intervencao;
import com.projeto.problemasurbanos.entity.Obra;
import com.projeto.problemasurbanos.entity.Pessoa;
import com.projeto.problemasurbanos.entity.UsoMaterial;
import com.projeto.problemasurbanos.exception.BusinessException;
import com.projeto.problemasurbanos.exception.ResourceNotFoundException;
import com.projeto.problemasurbanos.repository.EquipeRepository;
import com.projeto.problemasurbanos.repository.IntervencaoRepository;
import com.projeto.problemasurbanos.repository.ObraRepository;
import com.projeto.problemasurbanos.repository.PessoaRepository;
import com.projeto.problemasurbanos.repository.UsoMaterialRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Materiais e recursos usados em obras e intervencoes (so administracao). O custo total e calculado, nunca gravado.
 * Todo lancamento exige ao menos um vinculo (obra e/ou intervencao); quando os dois vem juntos, a intervencao
 * precisa ser da mesma obra (ou de nenhuma). Se so a intervencao vier e ela tiver obra, a obra e herdada.
 */
@Service
public class UsoMaterialService {

    private static final LocalDate DATA_MINIMA = LocalDate.of(1900, 1, 1);
    private static final LocalDate DATA_MAXIMA = LocalDate.of(2999, 12, 31);

    private final UsoMaterialRepository usoMaterialRepository;
    private final ObraRepository obraRepository;
    private final IntervencaoRepository intervencaoRepository;
    private final EquipeRepository equipeRepository;
    private final PessoaRepository pessoaRepository;

    public UsoMaterialService(UsoMaterialRepository usoMaterialRepository, ObraRepository obraRepository,
                              IntervencaoRepository intervencaoRepository, EquipeRepository equipeRepository,
                              PessoaRepository pessoaRepository) {
        this.usoMaterialRepository = usoMaterialRepository;
        this.obraRepository = obraRepository;
        this.intervencaoRepository = intervencaoRepository;
        this.equipeRepository = equipeRepository;
        this.pessoaRepository = pessoaRepository;
    }

    @Transactional(readOnly = true)
    public ConsultaMateriaisDTO consultar(Long obraId, Long bairroId, Long equipeId, LocalDate de, LocalDate ate,
                                          String busca, int pagina, int tamanho) {
        if (de != null && ate != null && ate.isBefore(de)) {
            throw new BusinessException("A data final nao pode ser anterior a data inicial.");
        }
        LocalDate inicio = de == null ? DATA_MINIMA : de;
        LocalDate fim = ate == null ? DATA_MAXIMA : ate;
        String b = (busca == null || busca.isBlank()) ? null : busca.trim();
        PageRequest pr = PageRequest.of(Math.max(0, pagina), Math.min(Math.max(1, tamanho), 50),
                Sort.by(Sort.Order.desc("dataUtilizacao"), Sort.Order.desc("id")));
        PaginaDTO<UsoMaterialResponseDTO> p = new PaginaDTO<>(
                usoMaterialRepository.filtrar(obraId, bairroId, equipeId, inicio, fim, b, pr), UsoMaterialResponseDTO::new);

        // Totais do filtro inteiro: soma dos totais JA arredondados por linha, igual ao que a tela mostra em cada linha
        List<Object[]> valores = usoMaterialRepository.valoresDoFiltro(obraId, bairroId, equipeId, inicio, fim, b);
        BigDecimal total = BigDecimal.ZERO;
        for (Object[] v : valores) {
            total = total.add(UsoMaterial.calcularTotal((BigDecimal) v[0], (BigDecimal) v[1]));
        }
        return new ConsultaMateriaisDTO(p, valores.size(), total);
    }

    @Transactional(readOnly = true)
    public UsoMaterialResponseDTO buscar(Long id) {
        return new UsoMaterialResponseDTO(obter(id));
    }

    @Transactional
    public UsoMaterialResponseDTO criar(UsoMaterialRequestDTO dto, String emailAutor) {
        UsoMaterial u = new UsoMaterial();
        u.setAutor(pessoaRepository.findByEmail(emailAutor).map(Pessoa::getNome).orElse(emailAutor));
        aplicar(u, dto);
        return new UsoMaterialResponseDTO(usoMaterialRepository.save(u));
    }

    @Transactional
    public UsoMaterialResponseDTO atualizar(Long id, UsoMaterialRequestDTO dto) {
        UsoMaterial u = obter(id);
        aplicar(u, dto);
        return new UsoMaterialResponseDTO(usoMaterialRepository.save(u));
    }

    @Transactional
    public void excluir(Long id) {
        usoMaterialRepository.delete(obter(id));
    }

    private UsoMaterial obter(Long id) {
        return usoMaterialRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Lancamento de material nao encontrado com id: " + id));
    }

    private void aplicar(UsoMaterial u, UsoMaterialRequestDTO dto) {
        if (dto.getObraId() == null && dto.getIntervencaoId() == null) {
            throw new BusinessException("Informe a obra e/ou a intervencao em que o material foi usado.");
        }
        Obra obra = null;
        if (dto.getObraId() != null) {
            obra = obraRepository.findById(dto.getObraId())
                    .orElseThrow(() -> new ResourceNotFoundException("Obra nao encontrada com id: " + dto.getObraId()));
        }
        Intervencao intervencao = null;
        if (dto.getIntervencaoId() != null) {
            intervencao = intervencaoRepository.findById(dto.getIntervencaoId())
                    .orElseThrow(() -> new ResourceNotFoundException("Intervencao nao encontrada com id: " + dto.getIntervencaoId()));
            if (obra != null && intervencao.getObra() != null && !intervencao.getObra().getId().equals(obra.getId())) {
                throw new BusinessException("A intervencao escolhida pertence a outra obra.");
            }
            // Obra nao informada: assume a da intervencao, para os filtros e totais por obra enxergarem este lancamento
            if (obra == null) {
                obra = intervencao.getObra();
            }
        }
        Equipe equipe = null;
        if (dto.getEquipeId() != null) {
            equipe = equipeRepository.findById(dto.getEquipeId())
                    .orElseThrow(() -> new ResourceNotFoundException("Equipe nao encontrada com id: " + dto.getEquipeId()));
            if ((u.getEquipe() == null || !u.getEquipe().getId().equals(equipe.getId())) && !equipe.isAtiva()) {
                throw new BusinessException("A equipe escolhida esta desativada.");
            }
        }
        u.setMaterial(dto.getMaterial());
        u.setQuantidade(dto.getQuantidade());
        u.setUnidade(dto.getUnidade());
        u.setCustoUnitario(dto.getCustoUnitario());
        u.setDataUtilizacao(dto.getDataUtilizacao());
        u.setObra(obra);
        u.setIntervencao(intervencao);
        u.setEquipe(equipe);
        u.setObservacoes(dto.getObservacoes());
    }
}

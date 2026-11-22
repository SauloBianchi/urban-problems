package com.projeto.problemasurbanos.service;

import com.projeto.problemasurbanos.dto.EquipamentoRequestDTO;
import com.projeto.problemasurbanos.dto.EquipamentoResponseDTO;
import com.projeto.problemasurbanos.dto.PaginaDTO;
import com.projeto.problemasurbanos.entity.Bairro;
import com.projeto.problemasurbanos.entity.CategoriaEquipamento;
import com.projeto.problemasurbanos.entity.Conservacao;
import com.projeto.problemasurbanos.entity.Equipamento;
import com.projeto.problemasurbanos.entity.Secretaria;
import com.projeto.problemasurbanos.exception.BusinessException;
import com.projeto.problemasurbanos.exception.ResourceNotFoundException;
import com.projeto.problemasurbanos.repository.BairroRepository;
import com.projeto.problemasurbanos.repository.EquipamentoRepository;
import com.projeto.problemasurbanos.repository.SecretariaRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EquipamentoService {

    private final EquipamentoRepository equipamentoRepository;
    private final BairroRepository bairroRepository;
    private final SecretariaRepository secretariaRepository;
    private final ArquivoService arquivoService;

    public EquipamentoService(EquipamentoRepository equipamentoRepository, BairroRepository bairroRepository,
                              SecretariaRepository secretariaRepository, ArquivoService arquivoService) {
        this.equipamentoRepository = equipamentoRepository;
        this.bairroRepository = bairroRepository;
        this.secretariaRepository = secretariaRepository;
        this.arquivoService = arquivoService;
    }

    // Cidadaos veem so os ativos; "todos" (inclui desativados) vale so para a administracao (o controller confere)
    @Transactional(readOnly = true)
    public PaginaDTO<EquipamentoResponseDTO> filtrar(boolean todos, CategoriaEquipamento categoria, Long bairroId,
                                                     Conservacao conservacao, String busca, int pagina, int tamanho) {
        String b = (busca == null || busca.isBlank()) ? null : busca.trim();
        PageRequest pr = PageRequest.of(Math.max(0, pagina), Math.min(Math.max(1, tamanho), 50), Sort.by("nome").ascending());
        return new PaginaDTO<>(equipamentoRepository.filtrar(todos, categoria, bairroId, conservacao, b, pr),
                e -> new EquipamentoResponseDTO(e, null));
    }

    @Transactional(readOnly = true)
    public EquipamentoResponseDTO buscar(Long id, boolean admin) {
        Equipamento e = obter(id);
        if (!e.isAtivo() && !admin) {
            throw new ResourceNotFoundException("Equipamento nao encontrado com id: " + id);
        }
        return new EquipamentoResponseDTO(e, arquivoService.listarDoEquipamento(id, admin));
    }

    @Transactional
    public EquipamentoResponseDTO criar(EquipamentoRequestDTO dto) {
        Equipamento e = new Equipamento();
        aplicar(e, dto);
        return new EquipamentoResponseDTO(equipamentoRepository.save(e), null);
    }

    @Transactional
    public EquipamentoResponseDTO atualizar(Long id, EquipamentoRequestDTO dto) {
        Equipamento e = obter(id);
        aplicar(e, dto);
        return new EquipamentoResponseDTO(equipamentoRepository.save(e), null);
    }

    @Transactional
    public EquipamentoResponseDTO alterarSituacao(Long id, boolean ativo) {
        Equipamento e = obter(id);
        e.setAtivo(ativo);
        return new EquipamentoResponseDTO(equipamentoRepository.save(e), null);
    }

    // Exclui o equipamento e as fotos/documentos dele (registro e arquivo em disco)
    @Transactional
    public void excluir(Long id) {
        Equipamento e = obter(id);
        arquivoService.apagarDoEquipamento(id);
        equipamentoRepository.delete(e);
    }

    Equipamento obter(Long id) {
        return equipamentoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Equipamento nao encontrado com id: " + id));
    }

    private void aplicar(Equipamento e, EquipamentoRequestDTO dto) {
        if ((dto.getLatitude() == null) != (dto.getLongitude() == null)) {
            throw new BusinessException("Informe latitude e longitude juntas, ou nenhuma das duas.");
        }
        Bairro bairro = null;
        if (dto.getBairroId() != null) {
            bairro = bairroRepository.findById(dto.getBairroId())
                    .orElseThrow(() -> new ResourceNotFoundException("Bairro nao encontrado com id: " + dto.getBairroId()));
            boolean mudou = e.getBairro() == null || !e.getBairro().getId().equals(bairro.getId());
            if (mudou && !bairro.isAtivo()) {
                throw new BusinessException("O bairro escolhido esta desativado.");
            }
        }
        Secretaria secretaria = null;
        if (dto.getSecretariaId() != null) {
            secretaria = secretariaRepository.findById(dto.getSecretariaId())
                    .orElseThrow(() -> new ResourceNotFoundException("Secretaria nao encontrada com id: " + dto.getSecretariaId()));
            boolean mudou = e.getSecretaria() == null || !e.getSecretaria().getId().equals(secretaria.getId());
            if (mudou && !secretaria.isAtiva()) {
                throw new BusinessException("A secretaria escolhida esta desativada.");
            }
        }
        e.setNome(dto.getNome());
        e.setCategoria(dto.getCategoria());
        e.setDescricao(dto.getDescricao());
        e.setEndereco(dto.getEndereco());
        e.setBairro(bairro);
        e.setLatitude(dto.getLatitude());
        e.setLongitude(dto.getLongitude());
        e.setConservacao(dto.getConservacao());
        e.setHorarioFuncionamento(dto.getHorarioFuncionamento());
        e.setInformacoes(dto.getInformacoes());
        e.setSecretaria(secretaria);
    }
}

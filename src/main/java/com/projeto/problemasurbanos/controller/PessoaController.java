package com.projeto.problemasurbanos.controller;

import com.projeto.problemasurbanos.dto.PessoaRequestDTO;
import com.projeto.problemasurbanos.dto.PessoaResponseDTO;
import com.projeto.problemasurbanos.dto.SolicitacaoResponseDTO;
import com.projeto.problemasurbanos.entity.Pessoa;
import com.projeto.problemasurbanos.service.PessoaService;
import com.projeto.problemasurbanos.service.SolicitacaoService;
import com.projeto.problemasurbanos.security.Papeis;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/pessoas")
public class PessoaController {

    private final PessoaService pessoaService;
    private final SolicitacaoService solicitacaoService;

    public PessoaController(PessoaService pessoaService, SolicitacaoService solicitacaoService) {
        this.pessoaService = pessoaService;
        this.solicitacaoService = solicitacaoService;
    }

    @PostMapping
    public ResponseEntity<PessoaResponseDTO> cadastrar(@Valid @RequestBody PessoaRequestDTO dto) {
        Pessoa pessoa = pessoaService.cadastrar(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(new PessoaResponseDTO(pessoa));
    }

    @GetMapping
    public ResponseEntity<List<PessoaResponseDTO>> listarTodas() {
        List<PessoaResponseDTO> pessoas = pessoaService.listarTodas().stream()
                .map(PessoaResponseDTO::new).toList();
        return ResponseEntity.ok(pessoas);
    }

    public record PerfilRequest(
            @NotBlank(message = "O nome e obrigatorio")
            @Size(min = 3, max = 120, message = "O nome deve ter entre 3 e 120 caracteres") String nome,
            @NotBlank(message = "O telefone e obrigatorio")
            @Pattern(regexp = "^\\(?\\d{2}\\)?\\s?\\d{4,5}-?\\d{4}$", message = "Telefone invalido. Use o formato (00) 00000-0000") String telefone) {}

    public record BloqueioRequest(@Min(value = 0, message = "Dias invalidos") @Max(value = 365, message = "Maximo de 365 dias") int dias) {}

    // Somente administrador (regra no SecurityConfig): bloqueia/desbloqueia novas solicitacoes
    @PatchMapping("/{id}/bloqueio")
    public ResponseEntity<PessoaResponseDTO> bloquear(@PathVariable Long id, @Valid @RequestBody BloqueioRequest req) {
        return ResponseEntity.ok(new PessoaResponseDTO(pessoaService.bloquear(id, req.dias())));
    }

    // Editar os proprios dados (nome e telefone)
    @PutMapping("/me")
    public ResponseEntity<PessoaResponseDTO> atualizarPerfil(@Valid @RequestBody PerfilRequest req, Authentication authentication) {
        return ResponseEntity.ok(new PessoaResponseDTO(
                pessoaService.atualizarPerfil(authentication.getName(), req.nome(), req.telefone())));
    }

    // Escolher (ou remover, com bairroId nulo) o proprio bairro
    @PutMapping("/me/bairro")
    public ResponseEntity<PessoaResponseDTO> definirBairro(@RequestBody com.projeto.problemasurbanos.dto.PessoaBairroDTO dto, Authentication authentication) {
        return ResponseEntity.ok(new PessoaResponseDTO(pessoaService.definirBairro(authentication.getName(), dto.getBairroId())));
    }

    @GetMapping("/{id}")
    public ResponseEntity<PessoaResponseDTO> buscarPorId(@PathVariable Long id, Authentication authentication) {
        Pessoa pessoa = pessoaService.buscarPorId(id);
        exigirDonoOuAdmin(pessoa, authentication);
        return ResponseEntity.ok(new PessoaResponseDTO(pessoa));
    }

    @PutMapping("/{id}")
    public ResponseEntity<PessoaResponseDTO> atualizar(@PathVariable Long id, @Valid @RequestBody PessoaRequestDTO dto,
                                                       Authentication authentication) {
        exigirDonoOuAdmin(pessoaService.buscarPorId(id), authentication);
        return ResponseEntity.ok(new PessoaResponseDTO(pessoaService.atualizar(id, dto, authentication.getName())));
    }

    // Transacoes da Pessoa (entidade 2): a propria pessoa ou a equipe
    @GetMapping("/{id}/solicitacoes")
    public ResponseEntity<List<SolicitacaoResponseDTO>> solicitacoesDaPessoa(@PathVariable Long id, Authentication authentication) {
        exigirDonoOuAdmin(pessoaService.buscarPorId(id), authentication);
        return ResponseEntity.ok(solicitacaoService.listarPorPessoa(id).stream().map(SolicitacaoResponseDTO::new).toList());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Long id, Authentication authentication) {
        exigirDonoOuAdmin(pessoaService.buscarPorId(id), authentication);
        pessoaService.excluir(id);
        return ResponseEntity.noContent().build();
    }

    private void exigirDonoOuAdmin(Pessoa pessoa, Authentication authentication) {
        if (!Papeis.ehAdmin(authentication) && !pessoa.getEmail().equalsIgnoreCase(authentication.getName())) {
            throw new AccessDeniedException("Voce so pode acessar a propria conta.");
        }
    }
}

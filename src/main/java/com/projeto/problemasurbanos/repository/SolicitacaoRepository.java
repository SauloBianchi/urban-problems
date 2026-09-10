package com.projeto.problemasurbanos.repository;

import com.projeto.problemasurbanos.entity.Solicitacao;
import com.projeto.problemasurbanos.entity.StatusSolicitacao;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface SolicitacaoRepository extends JpaRepository<Solicitacao, Long> {

    List<Solicitacao> findByPessoaId(Long pessoaId);

    List<Solicitacao> findByProblemaId(Long problemaId);

    // Usado na RN2: conta quantas solicitacoes a pessoa abriu para a mesma categoria/localizacao
    // desde uma data de corte (ex: ultimas 24h)
    long countByPessoaIdAndProblema_CategoriaIgnoreCaseAndProblema_LocalizacaoIgnoreCaseAndDataAberturaGreaterThanEqual(
            Long pessoaId, String categoria, String localizacao, LocalDate desde);

    // Usado na RN4: encontra solicitacoes com prazo vencido que ainda nao estao encerradas/atrasadas
    List<Solicitacao> findByStatusInAndPrazoBefore(List<StatusSolicitacao> statusList, LocalDate hoje);
}

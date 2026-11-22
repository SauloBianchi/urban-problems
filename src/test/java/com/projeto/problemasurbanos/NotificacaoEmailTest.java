package com.projeto.problemasurbanos;

import com.projeto.problemasurbanos.entity.Pessoa;
import com.projeto.problemasurbanos.entity.Prioridade;
import com.projeto.problemasurbanos.entity.Solicitacao;
import com.projeto.problemasurbanos.entity.StatusSolicitacao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.http.MediaType;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Copia da notificacao por e-mail (preferencia "por e-mail"), com o servidor de e-mail simulado. */
class NotificacaoEmailTest extends TesteBase {

    @MockitoBean private JavaMailSender mailSender;

    @BeforeEach
    void limparMock() {
        Mockito.reset(mailSender);
    }

    private void porEmail(Pessoa p, boolean ligado) throws Exception {
        mvc.perform(put("/notificacoes/preferencias").with(como(p)).contentType(MediaType.APPLICATION_JSON).content("{\"porEmail\":" + ligado + "}")).andExpect(status().isOk());
    }

    private void atualizar(Solicitacao s) {
        solicitacaoService.atualizarStatus(s.getId(), dtoStatus(StatusSolicitacao.EM_ANDAMENTO), ADMIN_EMAIL);
    }

    @Test
    void comPorEmailLigadoEnviaUmaCopiaParaOEmailDaPessoa() throws Exception {
        Pessoa p = novaPessoa("p");
        porEmail(p, true);
        Solicitacao s = abrir(p, "Rua A, 10", Prioridade.MEDIA);
        atualizar(s);
        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender, times(1)).send(captor.capture());
        SimpleMailMessage msg = captor.getValue();
        assertEquals(p.getEmail(), msg.getTo()[0]);
        assertTrue(msg.getText().contains("foi atualizada"));
        assertTrue(msg.getText().contains(p.getNome()));
        assertEquals(1, notificacaoRepository.countByPessoaIdAndLidaFalse(p.getId())); // e a notificacao dentro do sistema tambem existe
    }

    @Test
    void comPorEmailDesligadoNaoEnviaNada() throws Exception {
        Pessoa p = novaPessoa("p");
        Solicitacao s = abrir(p, "Rua A, 10", Prioridade.MEDIA);
        atualizar(s);
        verify(mailSender, never()).send(any(SimpleMailMessage.class));
        assertEquals(1, notificacaoRepository.countByPessoaIdAndLidaFalse(p.getId()));
    }

    @Test
    void avisoDesligadoNaoViraEmail() throws Exception {
        Pessoa p = novaPessoa("p");
        mvc.perform(put("/notificacoes/preferencias").with(como(p)).contentType(MediaType.APPLICATION_JSON).content("{\"porEmail\":true,\"statusAtualizado\":false}")).andExpect(status().isOk());
        Solicitacao s = abrir(p, "Rua A, 10", Prioridade.MEDIA);
        atualizar(s);
        verify(mailSender, never()).send(any(SimpleMailMessage.class));
        assertEquals(0, notificacaoRepository.countByPessoaIdAndLidaFalse(p.getId()));
    }

    @Test
    void falhaNoEnvioDeEmailNaoDerrubaANotificacaoNemOFluxo() throws Exception {
        Pessoa p = novaPessoa("p");
        porEmail(p, true);
        Solicitacao s = abrir(p, "Rua A, 10", Prioridade.MEDIA);
        doThrow(new org.springframework.mail.MailSendException("servidor fora do ar")).when(mailSender).send(any(SimpleMailMessage.class));
        atualizar(s); // nao lanca excecao
        assertEquals(StatusSolicitacao.EM_ANDAMENTO, solicitacaoRepository.findById(s.getId()).orElseThrow().getStatus());
        assertEquals(1, notificacaoRepository.countByPessoaIdAndLidaFalse(p.getId()));
        assertFalse(notificacaoRepository.findTop30ByPessoaIdOrderByDataDescIdDesc(p.getId()).isEmpty());
    }
}

package com.projeto.problemasurbanos.service;

import com.projeto.problemasurbanos.entity.Pessoa;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

/**
 * Copia de uma notificacao por e-mail, para quem ligou "por e-mail" nas preferencias. E melhor esforco: sem servidor de e-mail
 * configurado (mail.properties) nada e enviado e nada falha; um erro de envio nunca derruba a notificacao dentro do sistema.
 * O texto vai como esta (ja nao tem dados alem dos que a propria pessoa ve na notificacao).
 */
@Service
public class NotificacaoEmailService {

    private static final Logger log = LoggerFactory.getLogger(NotificacaoEmailService.class);

    private final ObjectProvider<JavaMailSender> mailSender;
    private final String remetente;

    public NotificacaoEmailService(ObjectProvider<JavaMailSender> mailSender, @Value("${app.mail.from:${spring.mail.username:}}") String remetente) {
        this.mailSender = mailSender;
        this.remetente = remetente;
    }

    /** @return true se o e-mail foi entregue ao servidor de e-mail; false se nao ha servidor configurado ou o envio falhou */
    public boolean enviar(Pessoa destino, String texto) {
        JavaMailSender sender = mailSender.getIfAvailable();
        if (sender == null) {
            log.debug("Servidor de e-mail nao configurado: notificacao por e-mail nao enviada (pessoa {}).", destino.getId());
            return false;
        }
        try {
            SimpleMailMessage msg = new SimpleMailMessage();
            if (!remetente.isBlank()) {
                msg.setFrom(remetente);
            }
            msg.setTo(destino.getEmail());
            msg.setSubject("Cidade Ativa · novo aviso");
            msg.setText("Olá, " + destino.getNome() + "!\n\n" + texto + "\n\nAbra o Cidade Ativa para ver os detalhes.\n"
                    + "Você recebe este e-mail porque ativou \"receber por e-mail\" nas suas preferências de notificação.");
            sender.send(msg);
            return true;
        } catch (RuntimeException e) {
            log.warn("Falha ao enviar notificacao por e-mail (pessoa {}): {}", destino.getId(), e.getMessage());
            return false;
        }
    }
}

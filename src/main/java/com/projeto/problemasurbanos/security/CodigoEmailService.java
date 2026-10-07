package com.projeto.problemasurbanos.security;

import com.projeto.problemasurbanos.exception.BusinessException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Gera e envia por e-mail o codigo de 6 digitos da verificacao em duas etapas.
 * Se o SMTP nao estiver configurado (arquivo mail.properties), roda em modo desenvolvimento:
 * o codigo e escrito no console do servidor em vez de ser enviado.
 */
@Service
public class CodigoEmailService {

    private static final Logger log = LoggerFactory.getLogger(CodigoEmailService.class);

    private final ObjectProvider<JavaMailSender> mailSender;
    private final String remetente;
    private final SecureRandom random = new SecureRandom();

    public CodigoEmailService(ObjectProvider<JavaMailSender> mailSender,
                              @Value("${app.mail.from:${spring.mail.username:}}") String remetente) {
        this.mailSender = mailSender;
        this.remetente = remetente;
    }

    public String gerarCodigo() {
        return String.format("%06d", random.nextInt(1_000_000));
    }

    // O codigo nunca fica guardado em texto puro na sessao
    public String hash(String codigo) {
        try {
            byte[] h = MessageDigest.getInstance("SHA-256").digest(codigo.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(h);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    public boolean confere(String codigoDigitado, String hashGuardado) {
        if (codigoDigitado == null || hashGuardado == null) return false;
        return MessageDigest.isEqual(hash(codigoDigitado).getBytes(StandardCharsets.UTF_8),
                hashGuardado.getBytes(StandardCharsets.UTF_8));
    }

    /** @return true se enviou por e-mail; false se caiu no modo desenvolvimento (codigo no console) */
    public boolean enviar(String destino, String nome, String codigo, String assunto) {
        JavaMailSender sender = mailSender.getIfAvailable();
        if (sender == null) {
            log.warn("\n===== 2FA (SMTP nao configurado: modo desenvolvimento) =====\n  Codigo para {}: {}\n=============================================================", destino, codigo);
            return false;
        }
        try {
            SimpleMailMessage msg = new SimpleMailMessage();
            if (!remetente.isBlank()) msg.setFrom(remetente);
            msg.setTo(destino);
            msg.setSubject("Cidade Ativa - " + assunto);
            msg.setText("Ola, " + nome + "!\n\nSeu codigo de verificacao: " + codigo
                    + "\n\nEle vale por 10 minutos. Se voce nao pediu este codigo, ignore este e-mail e troque sua senha.\n\nCidade Ativa");
            sender.send(msg);
            return true;
        } catch (MailException e) {
            log.error("Falha ao enviar e-mail de 2FA para {}: {}", destino, e.getMessage());
            throw new BusinessException("Nao foi possivel enviar o e-mail com o codigo. Verifique a configuracao do SMTP (mail.properties).");
        }
    }
}

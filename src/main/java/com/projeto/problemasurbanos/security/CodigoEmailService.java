package com.projeto.problemasurbanos.security;

import com.projeto.problemasurbanos.exception.BusinessException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.io.UnsupportedEncodingException;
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

    // Modo desenvolvimento (sem SMTP): escreve o codigo no console. Em producao use app.email.log-codigo=false.
    @org.springframework.beans.factory.annotation.Value("${app.email.log-codigo:true}")
    private boolean logCodigo = true;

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
            if (!logCodigo) {
                log.error("SMTP nao configurado e app.email.log-codigo=false: o codigo de 2FA de {} nao foi entregue.", destino);
                return false;
            }
            log.warn("\n===== 2FA (SMTP nao configurado: modo desenvolvimento) =====\n  Codigo para {}: {}\n=============================================================", destino, codigo);
            return false;
        }
        try {
            MimeMessage msg = sender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(msg, true, "UTF-8");
            if (!remetente.isBlank()) helper.setFrom(remetente, "Cidade Ativa");
            helper.setTo(destino);
            helper.setSubject("Cidade Ativa · " + assunto);
            boolean ativacao = assunto.toLowerCase().contains("confirme");
            String intro = ativacao
                    ? "Para ativar a verificação em duas etapas na sua conta, digite o código abaixo na tela de confirmação."
                    : "Alguém (esperamos que você) está entrando na sua conta. Digite o código abaixo na tela de login para continuar.";
            helper.setText(textoSimples(nome, codigo, intro), montarHtml(nome, codigo, assunto, intro)); // texto + HTML
            sender.send(msg);
            return true;
        } catch (MailException | MessagingException | UnsupportedEncodingException e) {
            log.error("Falha ao enviar e-mail de 2FA para {}: {}", destino, e.getMessage());
            throw new BusinessException("Nao foi possivel enviar o e-mail com o codigo. Verifique a configuracao do SMTP (mail.properties).");
        }
    }

    private String textoSimples(String nome, String codigo, String intro) {
        return "Olá, " + nome + "!\n\n" + intro + "\n\nSeu código: " + codigo
                + "\n\nEle vale por 10 minutos e só pode ser usado uma vez."
                + "\nSe não foi você, ignore este e-mail e troque sua senha.\n\nCidade Ativa";
    }

    // E-mail com layout da marca (cores do sistema), compativel com Gmail/Outlook: tabelas e CSS inline
    private String montarHtml(String nome, String codigo, String titulo, String intro) {
        String digitos = codigo.chars().mapToObj(c -> "<span style=\"display:inline-block;width:42px;height:54px;line-height:54px;"
                + "margin:0 3px;background:#0b1326;border:1px solid #1e3a4a;border-radius:8px;color:#4cd7f6;"
                + "font:700 28px 'Courier New',monospace;text-align:center;\">" + (char) c + "</span>")
                .reduce("", String::concat);
        return "<!DOCTYPE html><html lang=\"pt-BR\"><body style=\"margin:0;padding:0;background:#eef2f6;\">"
            + "<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" style=\"background:#eef2f6;padding:24px 12px;\"><tr><td align=\"center\">"
            + "<table role=\"presentation\" width=\"560\" cellpadding=\"0\" cellspacing=\"0\" style=\"max-width:560px;width:100%;background:#ffffff;border-radius:14px;overflow:hidden;font-family:Segoe UI,Arial,sans-serif;color:#1b2430;\">"
            // cabecalho
            + "<tr><td style=\"background:#0b1326;padding:22px 28px;\">"
            + "<span style=\"font-size:20px;font-weight:800;letter-spacing:1px;color:#4cd7f6;\">&#9679; CIDADE ATIVA</span>"
            + "<div style=\"font-size:12px;color:#8fa3b8;margin-top:2px;letter-spacing:.5px;\">Zeladoria urbana colaborativa</div></td></tr>"
            // corpo
            + "<tr><td style=\"padding:30px 28px 8px 28px;\">"
            + "<div style=\"font-size:13px;font-weight:700;color:#0891b2;text-transform:uppercase;letter-spacing:1px;\">" + escapar(titulo) + "</div>"
            + "<h1 style=\"margin:8px 0 12px 0;font-size:22px;color:#0b1326;\">Olá, " + escapar(nome) + "!</h1>"
            + "<p style=\"margin:0;font-size:15px;line-height:1.55;color:#3a4756;\">" + escapar(intro) + "</p></td></tr>"
            // codigo
            + "<tr><td align=\"center\" style=\"padding:22px 28px;\">" + digitos + "</td></tr>"
            + "<tr><td style=\"padding:0 28px 26px 28px;\"><p style=\"margin:0;font-size:13px;line-height:1.5;color:#5c6b7a;text-align:center;\">"
            + "Este código vale por <b>10 minutos</b> e só pode ser usado <b>uma vez</b>.</p></td></tr>"
            // aviso de seguranca
            + "<tr><td style=\"padding:0 28px 28px 28px;\"><div style=\"background:#fff7e6;border-left:4px solid #f5a524;border-radius:6px;padding:12px 14px;font-size:13px;line-height:1.5;color:#6b4a00;\">"
            + "<b>Não foi você?</b> Ignore este e-mail e troque sua senha. Nunca compartilhe este código com ninguém, nem com a equipe da Cidade Ativa."
            + "</div></td></tr>"
            // rodape
            + "<tr><td style=\"background:#f6f8fa;padding:16px 28px;font-size:12px;color:#7a8794;text-align:center;\">"
            + "Mensagem automática, não responda este e-mail.<br>Cidade Ativa · Registre e acompanhe problemas urbanos da sua cidade.</td></tr>"
            + "</table></td></tr></table></body></html>";
    }

    private String escapar(String texto) {
        return texto.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}

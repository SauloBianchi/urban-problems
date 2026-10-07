package com.projeto.problemasurbanos.security;

import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.ByteArrayOutputStream;
import java.net.URLEncoder;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;

/**
 * TOTP (RFC 6238) compativel com Google Authenticator, Microsoft Authenticator, Authy etc.
 * HMAC-SHA1, codigo de 6 digitos, passo de 30 segundos. Implementado so com a biblioteca padrao do Java.
 */
@Service
public class TotpService {

    private static final String BASE32 = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
    private static final int PASSO_SEGUNDOS = 30;
    private static final int TOLERANCIA = 1; // aceita 1 passo antes/depois (relogios um pouco fora de hora)

    private final SecureRandom random = new SecureRandom();

    public String gerarSegredo() {
        byte[] bytes = new byte[20]; // 160 bits
        random.nextBytes(bytes);
        return codificarBase32(bytes);
    }

    // URI que os apps autenticadores entendem (e que vira QR Code no front-end)
    public String uriOtpAuth(String emissor, String conta, String segredo) {
        return "otpauth://totp/" + url(emissor) + ":" + url(conta)
                + "?secret=" + segredo + "&issuer=" + url(emissor)
                + "&algorithm=SHA1&digits=6&period=" + PASSO_SEGUNDOS;
    }

    public boolean validar(String segredo, String codigo) {
        if (segredo == null || codigo == null || !codigo.matches("\\d{6}")) {
            return false;
        }
        long passoAtual = System.currentTimeMillis() / 1000 / PASSO_SEGUNDOS;
        boolean valido = false;
        for (long delta = -TOLERANCIA; delta <= TOLERANCIA; delta++) {
            String esperado = gerarCodigo(segredo, passoAtual + delta);
            // comparacao em tempo constante; nao interrompe no primeiro acerto
            valido |= MessageDigest.isEqual(esperado.getBytes(StandardCharsets.UTF_8),
                    codigo.getBytes(StandardCharsets.UTF_8));
        }
        return valido;
    }

    private String gerarCodigo(String segredo, long contador) {
        try {
            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(decodificarBase32(segredo), "HmacSHA1"));
            byte[] hash = mac.doFinal(ByteBuffer.allocate(8).putLong(contador).array());
            int offset = hash[hash.length - 1] & 0x0F;
            int binario = ((hash[offset] & 0x7F) << 24)
                    | ((hash[offset + 1] & 0xFF) << 16)
                    | ((hash[offset + 2] & 0xFF) << 8)
                    | (hash[offset + 3] & 0xFF);
            return String.format("%06d", binario % 1_000_000);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Falha ao gerar codigo TOTP", e);
        }
    }

    private String url(String valor) {
        return URLEncoder.encode(valor, StandardCharsets.UTF_8).replace("+", "%20");
    }

    private String codificarBase32(byte[] dados) {
        StringBuilder sb = new StringBuilder();
        int buffer = 0, bits = 0;
        for (byte b : dados) {
            buffer = (buffer << 8) | (b & 0xFF);
            bits += 8;
            while (bits >= 5) {
                sb.append(BASE32.charAt((buffer >> (bits - 5)) & 31));
                bits -= 5;
            }
            buffer &= (1 << bits) - 1;
        }
        if (bits > 0) {
            sb.append(BASE32.charAt((buffer << (5 - bits)) & 31));
        }
        return sb.toString();
    }

    private byte[] decodificarBase32(String texto) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        int buffer = 0, bits = 0;
        for (char c : texto.toUpperCase().toCharArray()) {
            int valor = BASE32.indexOf(c);
            if (valor < 0) continue;
            buffer = (buffer << 5) | valor;
            bits += 5;
            if (bits >= 8) {
                out.write((buffer >> (bits - 8)) & 0xFF);
                bits -= 8;
            }
            buffer &= (1 << bits) - 1;
        }
        return out.toByteArray();
    }
}

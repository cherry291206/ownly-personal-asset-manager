package com.ownly.backend.security;

import com.ownly.backend.config.AppProperties;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;

@Service
public class AesGcmEncryptionService {

    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int GCM_IV_LENGTH = 12;
    private static final int GCM_TAG_BITS = 128;

    private final AppProperties props;
    private final SecureRandom secureRandom = new SecureRandom();
    private SecretKey secretKey;

    public AesGcmEncryptionService(AppProperties props) {
        this.props = props;
    }

    @PostConstruct
    void init() {
        String base64Key = props.getSecurity().getEncryptionKeyBase64();
        if (base64Key == null || base64Key.isBlank()) {
            throw new IllegalStateException("OWNLY_ENCRYPTION_KEY environment variable must be configured.");
        }
        byte[] keyBytes = Base64.getDecoder().decode(base64Key);
        if (keyBytes.length != 32) {
            throw new IllegalStateException("OWNLY_ENCRYPTION_KEY must decode to exactly 32 bytes for AES-256-GCM.");
        }
        this.secretKey = new SecretKeySpec(keyBytes, "AES");
    }

    public record EncryptedBytes(byte[] ciphertext, String ivBase64) {}

    public record EncryptedText(String ciphertextBase64, String ivBase64) {}

    public EncryptedBytes encryptBytes(byte[] plaintext) {
        try {
            byte[] iv = new byte[GCM_IV_LENGTH];
            secureRandom.nextBytes(iv);
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, new GCMParameterSpec(GCM_TAG_BITS, iv));
            byte[] ciphertext = cipher.doFinal(plaintext);
            return new EncryptedBytes(ciphertext, Base64.getEncoder().encodeToString(iv));
        } catch (Exception ex) {
            throw new IllegalStateException("Encryption failed", ex);
        }
    }

    public byte[] decryptBytes(byte[] ciphertext, String ivBase64) {
        try {
            byte[] iv = Base64.getDecoder().decode(ivBase64);
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, secretKey, new GCMParameterSpec(GCM_TAG_BITS, iv));
            return cipher.doFinal(ciphertext);
        } catch (Exception ex) {
            throw new IllegalStateException("Decryption failed", ex);
        }
    }

    public EncryptedText encryptString(String plaintext) {
        EncryptedBytes encrypted = encryptBytes(plaintext.getBytes(StandardCharsets.UTF_8));
        return new EncryptedText(Base64.getEncoder().encodeToString(encrypted.ciphertext()), encrypted.ivBase64());
    }

    public String decryptString(String ciphertextBase64, String ivBase64) {
        byte[] decrypted = decryptBytes(Base64.getDecoder().decode(ciphertextBase64), ivBase64);
        return new String(decrypted, StandardCharsets.UTF_8);
    }

    public static String maskSensitiveNumber(String rawNumber) {
        if (rawNumber == null || rawNumber.isBlank()) {
            return null;
        }
        String trimmed = rawNumber.trim();
        if (trimmed.length() <= 4) {
            return "XXXX";
        }
        int visible = 4;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < trimmed.length() - visible; i++) {
            char c = trimmed.charAt(i);
            sb.append(Character.isLetterOrDigit(c) ? 'X' : c);
        }
        sb.append(trimmed.substring(trimmed.length() - visible));
        return sb.toString();
    }
}

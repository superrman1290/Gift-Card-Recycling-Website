package com.shouka.recoveryorder.security;

import com.shouka.common.config.AppProperties;
import com.shouka.common.encryption.SensitiveDataCipher;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Component;

@Component
public class CardDataProtector {

    private static final byte[] DERIVATION_CONTEXT =
            "shouka:card-number-hmac-key:v1".getBytes(StandardCharsets.UTF_8);

    private final SensitiveDataCipher cipher;
    private final SecretKeySpec hashKey;

    public CardDataProtector(SensitiveDataCipher cipher, AppProperties properties) {
        this.cipher = cipher;
        byte[] masterKey = Base64.getDecoder().decode(properties.crypto().key());
        this.hashKey = new SecretKeySpec(deriveKey(masterKey), "HmacSHA256");
    }

    public String normalizeCardNo(String cardNo) {
        return cardNo.replaceAll("[\\s-]", "").toUpperCase(Locale.ROOT);
    }

    public String normalizeCardPassword(String cardPassword) {
        return cardPassword.trim();
    }

    public String hashCardNo(String normalizedCardNo) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(hashKey);
            return HexFormat.of().formatHex(mac.doFinal(normalizedCardNo.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("HMAC-SHA256 is unavailable", exception);
        }
    }

    public String encryptCardNo(String normalizedCardNo) {
        return cipher.encrypt(normalizedCardNo);
    }

    public String encryptCardPassword(String normalizedCardPassword) {
        return cipher.encrypt(normalizedCardPassword);
    }

    public String maskCardNo(String normalizedCardNo) {
        if (normalizedCardNo.length() < 8) {
            return "****";
        }
        return normalizedCardNo.substring(0, 4)
                + " **** **** "
                + normalizedCardNo.substring(normalizedCardNo.length() - 4);
    }

    private byte[] deriveKey(byte[] masterKey) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(masterKey, "HmacSHA256"));
            return mac.doFinal(DERIVATION_CONTEXT);
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("Unable to derive card hash key", exception);
        }
    }
}

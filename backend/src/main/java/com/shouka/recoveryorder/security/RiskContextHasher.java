package com.shouka.recoveryorder.security;

import com.shouka.common.config.AppProperties;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Component;

@Component
public class RiskContextHasher {
    private static final byte[] DERIVATION_CONTEXT =
            "shouka:risk-context-hmac-key:v1".getBytes(StandardCharsets.UTF_8);

    private final SecretKeySpec hashKey;

    public RiskContextHasher(AppProperties properties) {
        byte[] masterKey = Base64.getDecoder().decode(properties.crypto().key());
        this.hashKey = new SecretKeySpec(hmac(masterKey, DERIVATION_CONTEXT), "HmacSHA256");
    }

    public String hashIpAddress(String ipAddress) {
        return hash("ip", normalize(ipAddress));
    }

    public String hashDeviceFingerprint(String deviceFingerprint) {
        return hash("device", normalize(deviceFingerprint));
    }

    private String hash(String type, String value) {
        if (value == null) {
            return null;
        }
        byte[] payload = (type + ":" + value).getBytes(StandardCharsets.UTF_8);
        return HexFormat.of().formatHex(hmac(hashKey.getEncoded(), payload));
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim().toLowerCase(Locale.ROOT);
    }

    private static byte[] hmac(byte[] key, byte[] value) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key, "HmacSHA256"));
            return mac.doFinal(value);
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("HMAC-SHA256 is unavailable", exception);
        }
    }
}

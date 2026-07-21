package com.shouka.recoveryorder.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.shouka.common.config.AppProperties;
import com.shouka.common.encryption.SensitiveDataCipher;
import org.junit.jupiter.api.Test;

class CardDataProtectorTest {

    private static final String KEY = "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=";

    @Test
    void normalizesHashesEncryptsAndMasksWithoutPlaintextLeakage() {
        AppProperties properties = properties();
        SensitiveDataCipher cipher = new SensitiveDataCipher(properties);
        CardDataProtector protector = new CardDataProtector(cipher, properties);

        String normalized = protector.normalizeCardNo("6214-0000 1234-5678");
        String hash = protector.hashCardNo(normalized);
        String encrypted = protector.encryptCardNo(normalized);

        assertThat(normalized).isEqualTo("6214000012345678");
        assertThat(hash).hasSize(64).isEqualTo(protector.hashCardNo(normalized));
        assertThat(hash).isNotEqualTo(protector.hashCardNo("6214000012345679"));
        assertThat(encrypted).doesNotContain(normalized);
        assertThat(cipher.decrypt(encrypted)).isEqualTo(normalized);
        assertThat(protector.maskCardNo(normalized)).isEqualTo("6214 **** **** 5678");
    }

    private AppProperties properties() {
        return new AppProperties(
                new AppProperties.Auth(KEY, 30, 7, 5, "246810", 5, 15),
                new AppProperties.Crypto(KEY, "test-v1"),
                new AppProperties.BootstrapAdmin(false, "", ""),
                new AppProperties.EnterpriseApi(300, 10, 60));
    }
}

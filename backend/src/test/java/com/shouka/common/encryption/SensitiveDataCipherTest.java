package com.shouka.common.encryption;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.shouka.common.config.AppProperties;
import java.util.Base64;
import org.junit.jupiter.api.Test;

class SensitiveDataCipherTest {

    @Test
    void encryptsWithRandomIvAndDecryptsOriginalValue() {
        SensitiveDataCipher cipher = new SensitiveDataCipher(properties());

        String first = cipher.encrypt("440101199001011234");
        String second = cipher.encrypt("440101199001011234");

        assertThat(first).startsWith("v1:").isNotEqualTo(second);
        assertThat(cipher.decrypt(first)).isEqualTo("440101199001011234");
        assertThat(cipher.decrypt(second)).isEqualTo("440101199001011234");
    }

    @Test
    void rejectsTamperedCiphertext() {
        SensitiveDataCipher cipher = new SensitiveDataCipher(properties());
        String encrypted = cipher.encrypt("user@example.com");
        char replacement = encrypted.charAt(3) == 'A' ? 'B' : 'A';
        String tampered = encrypted.substring(0, 3) + replacement + encrypted.substring(4);

        assertThatThrownBy(() -> cipher.decrypt(tampered))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Invalid encrypted payload");
    }

    private AppProperties properties() {
        byte[] key = new byte[32];
        java.util.Arrays.fill(key, (byte) 11);
        String encodedKey = Base64.getEncoder().encodeToString(key);
        return new AppProperties(
                new AppProperties.Auth(encodedKey, 30, 7, 5, "246810", 5, 15),
                new AppProperties.Crypto(encodedKey, "v1"),
                new AppProperties.BootstrapAdmin(false, "", ""),
                new AppProperties.EnterpriseApi(300, 10, 60));
    }
}

package com.shouka.enterprise.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class EnterpriseApiSignatureServiceTest {
    private final EnterpriseApiSignatureService service = new EnterpriseApiSignatureService();

    @Test
    void signsTheDocumentedCanonicalRequestWithHmacSha256() {
        byte[] body = "{\"batchNo\":\"B001\"}".getBytes(StandardCharsets.UTF_8);

        String signature = service.sign("sks_test_secret", "POST",
                "/api/v1/open/enterprise/batches", "1784527200", "98fdd327", body);

        assertThat(service.bodyHash(body))
                .isEqualTo("a5d831b26787baa863bbe5e4075bc4b95bb02097caa9965d3cee0260673c48e4");
        assertThat(signature)
                .isEqualTo("b4e830713f9d8eb8bc289dabb9be11a151898d8db92b95eba13f2177521f7209");
        assertThat(service.matches(signature, signature.toUpperCase())).isTrue();
        assertThat(service.matches(signature, signature.substring(2))).isFalse();
    }
}

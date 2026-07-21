package com.shouka.recoveryorder.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.shouka.recoveryorder.domain.VerificationResultCode;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class MockCardVerificationProviderTest {
    private final MockCardVerificationProvider provider = new MockCardVerificationProvider();

    @Test
    void supportsAllDeterministicVerificationOutcomes() {
        assertThat(verify("NORMAL").resultCode()).isEqualTo(VerificationResultCode.SUCCESS);
        assertThat(verify("MOCK_FAIL").resultCode()).isEqualTo(VerificationResultCode.INVALID_CARD);
        assertThat(verify("MOCK_USED").resultCode()).isEqualTo(VerificationResultCode.USED);
        assertThat(verify("MOCK_BALANCE").resultCode()).isEqualTo(VerificationResultCode.INSUFFICIENT_BALANCE);
        assertThat(verify("MOCK_SYSTEM").resultCode()).isEqualTo(VerificationResultCode.SYSTEM_ERROR);
        assertThat(verify("MOCK_SYSTEM").retryable()).isTrue();
    }

    private CardVerificationProvider.VerificationProviderResult verify(String password) {
        return provider.verify("JD_ECARD", "9900000012345678", password, new BigDecimal("100.00"));
    }
}

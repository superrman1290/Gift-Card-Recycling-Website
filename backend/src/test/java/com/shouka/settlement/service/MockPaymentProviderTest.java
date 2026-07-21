package com.shouka.settlement.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.shouka.settlement.service.PaymentProvider.PaymentProviderRequest;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class MockPaymentProviderTest {
    private final MockPaymentProvider provider = new MockPaymentProvider();

    @Test
    void returnsDeterministicSuccessDeclineAndSystemError() {
        assertThat(provider.pay(request("payment-success-001")))
                .extracting(result -> result.successful(), result -> result.providerStatus())
                .containsExactly(true, "PAID");
        assertThat(provider.pay(request("payment-MOCK_FAIL-001")))
                .extracting(result -> result.successful(), result -> result.failureCode())
                .containsExactly(false, "MOCK_PAYMENT_DECLINED");
        assertThat(provider.pay(request("payment-MOCK_SYSTEM-001")))
                .extracting(result -> result.successful(), result -> result.failureCode())
                .containsExactly(false, "MOCK_SYSTEM_ERROR");
    }

    private PaymentProviderRequest request(String idempotencyKey) {
        return new PaymentProviderRequest(
                "PY001", "ST001", new BigDecimal("94.00"), "ALIPAY", idempotencyKey);
    }
}

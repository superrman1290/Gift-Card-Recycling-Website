package com.shouka.settlement.service;

import java.math.BigDecimal;

public interface PaymentProvider {
    PaymentProviderResult pay(PaymentProviderRequest request);

    record PaymentProviderRequest(
            String paymentNo,
            String settlementNo,
            BigDecimal amount,
            String paymentAccountType,
            String idempotencyKey) {
    }

    record PaymentProviderResult(
            boolean successful,
            String providerStatus,
            String providerTransactionNo,
            BigDecimal actualAmount,
            String failureCode,
            String failureReason) {
    }
}

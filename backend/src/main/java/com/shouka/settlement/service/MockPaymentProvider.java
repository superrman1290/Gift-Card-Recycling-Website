package com.shouka.settlement.service;

import java.util.Locale;
import org.springframework.stereotype.Component;

@Component
public class MockPaymentProvider implements PaymentProvider {
    @Override
    public PaymentProviderResult pay(PaymentProviderRequest request) {
        String marker = request.idempotencyKey().toUpperCase(Locale.ROOT);
        if (marker.contains("MOCK_SYSTEM")) {
            return new PaymentProviderResult(
                    false, "SYSTEM_ERROR", null, null,
                    "MOCK_SYSTEM_ERROR", "模拟支付系统异常");
        }
        if (marker.contains("MOCK_FAIL") || marker.contains("MOCK_DECLINED")) {
            return new PaymentProviderResult(
                    false, "DECLINED", null, null,
                    "MOCK_PAYMENT_DECLINED", "模拟支付被拒绝");
        }
        return new PaymentProviderResult(
                true, "PAID", "MOCK-PAY-" + request.paymentNo(),
                request.amount(), null, null);
    }
}

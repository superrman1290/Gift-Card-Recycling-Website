package com.shouka.recoveryorder.service;

import com.shouka.recoveryorder.domain.VerificationResultCode;
import java.math.BigDecimal;
import java.util.Locale;
import org.springframework.stereotype.Component;

/** Deterministic provider for local acceptance; markers are read only in memory and never logged. */
@Component
public class MockCardVerificationProvider implements CardVerificationProvider {
    @Override
    public VerificationProviderResult verify(
            String productCode,
            String cardNo,
            String cardPassword,
            BigDecimal faceValue) {
        String marker = (cardNo + " " + cardPassword).toUpperCase(Locale.ROOT);
        if (marker.contains("MOCK_SYSTEM") || marker.contains("SYSTEM_ERROR")) {
            return new VerificationProviderResult(
                    VerificationResultCode.SYSTEM_ERROR, "MOCK_SYSTEM_ERROR", true, null, "模拟服务异常");
        }
        if (marker.contains("MOCK_USED") || marker.contains("USED")) {
            return new VerificationProviderResult(
                    VerificationResultCode.USED, "USED", false, "MOCK-USED", "卡券已被使用");
        }
        if (marker.contains("MOCK_BALANCE") || marker.contains("BALANCE")) {
            return new VerificationProviderResult(
                    VerificationResultCode.INSUFFICIENT_BALANCE, "INSUFFICIENT_BALANCE", false,
                    "MOCK-BALANCE", "卡券余额不足");
        }
        if (marker.contains("MOCK_FAIL") || marker.contains("INVALID")) {
            return new VerificationProviderResult(
                    VerificationResultCode.INVALID_CARD, "INVALID_CARD", false, "MOCK-INVALID", "卡号或卡密无效");
        }
        return new VerificationProviderResult(
                VerificationResultCode.SUCCESS, "VERIFIED", false,
                "MOCK-" + productCode + "-" + faceValue.toPlainString(), "模拟验卡成功");
    }
}

package com.shouka.recoveryorder.service;

import com.shouka.recoveryorder.domain.VerificationResultCode;
import java.math.BigDecimal;

public interface CardVerificationProvider {
    VerificationProviderResult verify(
            String productCode,
            String cardNo,
            String cardPassword,
            BigDecimal faceValue);

    record VerificationProviderResult(
            VerificationResultCode resultCode,
            String providerStatus,
            boolean retryable,
            String providerReference,
            String remark) { }
}

package com.shouka.recoveryorder.messaging;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record VerificationTaskMessage(
        String messageId,
        Long taskId,
        String taskNo,
        Long orderId,
        Long orderCardId,
        String cardProductCode,
        String encryptedCardNo,
        String encryptedCardPassword,
        BigDecimal declaredFaceValue,
        LocalDateTime createdAt) {
}

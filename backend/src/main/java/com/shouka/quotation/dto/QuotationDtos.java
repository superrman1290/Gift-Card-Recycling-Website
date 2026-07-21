package com.shouka.quotation.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;

public final class QuotationDtos {

    private QuotationDtos() {
    }

    public record RecoveryRateUpsertRequest(
            @NotNull @DecimalMin(value = "0.000001")
            @DecimalMax(value = "1.000000")
            @Digits(integer = 1, fraction = 6)
            BigDecimal recoveryRate,
            boolean enabled,
            @NotBlank @Size(max = 255) String changeReason) {
    }

    public record RecoveryRateResponse(
            Long id,
            Long productId,
            String productName,
            Long denominationId,
            BigDecimal faceValue,
            BigDecimal recoveryRate,
            boolean enabled,
            LocalDateTime updatedAt) {
    }

    public record RecoveryRateHistoryResponse(
            Long id,
            Long recoveryRateId,
            Long productId,
            String productName,
            Long denominationId,
            BigDecimal faceValue,
            BigDecimal oldRate,
            BigDecimal newRate,
            Long changedBy,
            String changeReason,
            LocalDateTime createdAt) {
    }

    public record QuoteRequest(
            @NotNull @Positive Long cardProductId,
            @NotNull @DecimalMin(value = "0.01")
            @Digits(integer = 16, fraction = 2)
            BigDecimal faceValue,
            @Min(1) @Max(100) int quantity) {
    }

    public record QuoteResponse(
            Long quoteId,
            String quoteNo,
            Long cardProductId,
            String cardProductCode,
            String cardProductName,
            String imageUrl,
            BigDecimal faceValue,
            int quantity,
            BigDecimal recoveryRate,
            BigDecimal estimatedAmount,
            OffsetDateTime expiresAt,
            boolean valid) {
    }
}

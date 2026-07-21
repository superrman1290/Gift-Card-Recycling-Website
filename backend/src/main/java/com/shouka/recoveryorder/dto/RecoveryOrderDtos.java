package com.shouka.recoveryorder.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class RecoveryOrderDtos {

    private RecoveryOrderDtos() {
    }

    public record CardSubmissionRequest(
            @NotBlank @Size(min = 6, max = 128)
            @Pattern(regexp = "^[^\\p{Cc}\\p{Cf}]+$") String cardNo,
            @NotBlank @Size(min = 4, max = 256)
            @Pattern(regexp = "^[^\\p{Cc}\\p{Cf}]+$") String cardPassword,
            @NotNull @DecimalMin("0.01") @Digits(integer = 16, fraction = 2)
            BigDecimal faceValue) {
    }

    public record CreateOrderRequest(
            @NotNull @Positive Long quoteId,
            @NotNull @Positive Long cardProductId,
            @NotEmpty @Size(max = 100) List<@Valid CardSubmissionRequest> cards,
            @NotNull @Positive Long paymentAccountId,
            @NotBlank
            @Pattern(regexp = "PERSONAL_PURCHASE|EMPLOYEE_BENEFIT|GIFT|ENTERPRISE_INVENTORY|OTHER")
            String sourceType,
            @Size(max = 500) String sourceDescription,
            @NotBlank @Size(min = 8, max = 128)
            @Pattern(regexp = "^[A-Za-z0-9._:-]+$")
            String idempotencyKey) {

        public CreateOrderRequest {
            cards = cards == null ? List.of() : List.copyOf(cards);
        }
    }

    public record OrderCardResponse(
            Long id,
            String cardNoMasked,
            String cardPasswordMasked,
            BigDecimal faceValue,
            String status,
            String verificationTaskStatus,
            LocalDateTime createdAt) {
    }

    public record OrderStatusHistoryResponse(
            Long id,
            String oldStatus,
            String newStatus,
            String operationType,
            String operatorType,
            Long operatorId,
            String remark,
            String requestId,
            LocalDateTime createdAt) {
    }

    public record OrderListItemResponse(
            Long id,
            String orderNo,
            Long userId,
            Long quoteId,
            Long cardProductId,
            String cardProductCode,
            String cardProductName,
            String imageUrl,
            BigDecimal faceValue,
            int quantity,
            BigDecimal totalFaceValue,
            BigDecimal recoveryRate,
            BigDecimal estimatedAmount,
            String sourceType,
            String status,
            LocalDateTime submittedAt) {
    }

    public record OrderDetailResponse(
            Long id,
            String orderNo,
            Long userId,
            Long quoteId,
            Long cardProductId,
            String cardProductCode,
            String cardProductName,
            String imageUrl,
            BigDecimal faceValue,
            int quantity,
            BigDecimal totalFaceValue,
            BigDecimal recoveryRate,
            BigDecimal estimatedAmount,
            Long paymentAccountId,
            String paymentAccountType,
            String paymentAccountMasked,
            String sourceType,
            String sourceDescription,
            String status,
            LocalDateTime submittedAt,
            List<OrderCardResponse> cards,
            List<OrderStatusHistoryResponse> statusHistory) {

        public OrderDetailResponse {
            cards = List.copyOf(cards);
            statusHistory = List.copyOf(statusHistory);
        }
    }

    public record OrderQuery(
            String status,
            Long productId,
            Long userId,
            @Min(1) long page,
            @Min(1) @Max(100) long pageSize) {
    }
}

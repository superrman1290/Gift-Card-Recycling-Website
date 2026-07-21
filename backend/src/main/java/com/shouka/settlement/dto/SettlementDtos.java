package com.shouka.settlement.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class SettlementDtos {
    private SettlementDtos() {
    }

    public record CreateSettlementRequest(
            @NotNull @Positive Long orderId) {
    }

    public record CreatePaymentRequest(
            @NotBlank @Size(min = 8, max = 128)
            @Pattern(regexp = "^[A-Za-z0-9._:-]+$") String idempotencyKey) {
    }

    public record SettlementHistoryResponse(
            Long id,
            String oldStatus,
            String newStatus,
            String operationType,
            String operatorType,
            Long operatorId,
            String remark,
            LocalDateTime createdAt) {
    }

    public record PaymentHistoryResponse(
            Long id,
            String oldStatus,
            String newStatus,
            String providerStatus,
            String failureCode,
            String remark,
            LocalDateTime createdAt) {
    }

    public record PaymentResponse(
            Long id,
            String paymentNo,
            Long settlementId,
            String idempotencyKey,
            BigDecimal amount,
            String provider,
            String status,
            String providerTransactionNo,
            String providerStatus,
            String failureCode,
            String failureReason,
            LocalDateTime requestedAt,
            LocalDateTime completedAt,
            List<PaymentHistoryResponse> history) {
        public PaymentResponse {
            history = List.copyOf(history);
        }
    }

    public record FinancialTransactionResponse(
            Long id,
            String transactionNo,
            String transactionType,
            String direction,
            BigDecimal amount,
            String status,
            String providerTransactionNo,
            LocalDateTime occurredAt) {
    }

    public record ReconciliationResponse(
            Long id,
            String reconciliationNo,
            Long settlementId,
            String settlementNo,
            Long orderId,
            String orderNo,
            BigDecimal expectedAmount,
            BigDecimal actualAmount,
            BigDecimal differenceAmount,
            String status,
            LocalDateTime checkedAt,
            String remark) {
    }

    public record SettlementListItemResponse(
            Long id,
            String settlementNo,
            Long orderId,
            String orderNo,
            Long userId,
            BigDecimal amount,
            String paymentAccountType,
            String paymentAccountMasked,
            String status,
            String failureCode,
            String failureReason,
            LocalDateTime paidAt,
            LocalDateTime createdAt) {
    }

    public record SettlementDetailResponse(
            Long id,
            String settlementNo,
            Long orderId,
            String orderNo,
            Long userId,
            BigDecimal amount,
            Long paymentAccountId,
            String paymentAccountType,
            String paymentAccountMasked,
            String status,
            String failureCode,
            String failureReason,
            LocalDateTime paidAt,
            LocalDateTime createdAt,
            PaymentResponse latestPayment,
            FinancialTransactionResponse financialTransaction,
            ReconciliationResponse reconciliation,
            long inventoryCount,
            long availableInventoryCount,
            List<SettlementHistoryResponse> history) {
        public SettlementDetailResponse {
            history = List.copyOf(history);
        }
    }
}

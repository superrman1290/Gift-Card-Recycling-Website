package com.shouka.recoveryorder.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import java.util.List;

public final class RiskDtos {
    private RiskDtos() { }

    public record RiskQuery(
            String status,
            String riskLevel,
            long page,
            long pageSize) { }

    public record RiskReviewRequest(
            @NotBlank @Pattern(regexp = "APPROVED|REJECTED|FROZEN") String result,
            @Size(max = 500) String remark) { }

    public record RiskRuleHitResponse(
            Long id,
            String ruleCode,
            String riskLevel,
            String evidence,
            LocalDateTime createdAt) { }

    public record RiskReviewResponse(
            Long id,
            Long orderId,
            String orderNo,
            String cardProductName,
            java.math.BigDecimal estimatedAmount,
            String riskLevel,
            String status,
            String decision,
            Integer score,
            Long reviewerId,
            String remark,
            LocalDateTime createdAt,
            LocalDateTime reviewedAt,
            List<RiskRuleHitResponse> hits) {
        public RiskReviewResponse {
            hits = List.copyOf(hits);
        }
    }

    public record AppealRequest(
            @NotBlank @Size(max = 500) String reason) { }

    public record AppealReviewRequest(
            @NotBlank @Pattern(regexp = "APPROVED|REJECTED|CLOSED") String result,
            @Size(max = 500) String remark) { }

    public record AppealResponse(
            Long id,
            Long orderId,
            Long userId,
            String reason,
            String status,
            Long reviewerId,
            LocalDateTime reviewedAt,
            String result,
            String remark,
            LocalDateTime createdAt) { }

    public record VerificationTaskResponse(
            Long id,
            String taskNo,
            String messageId,
            Long orderId,
            String orderNo,
            Long orderCardId,
            String cardNoMasked,
            String status,
            Integer publishAttempts,
            Integer consumeAttempts,
            String lastResultCode,
            String lastError,
            LocalDateTime nextRetryAt,
            LocalDateTime deadLetteredAt,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) { }
}

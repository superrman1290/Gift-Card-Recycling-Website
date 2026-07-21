package com.shouka.enterprise.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class EnterpriseDtos {
    private EnterpriseDtos() { }

    public record EnterpriseRegisterRequest(
            @NotBlank @Pattern(regexp = "^1[3-9]\\d{9}$") String mobile,
            @NotBlank @Pattern(regexp = "^\\d{6}$") String smsCode,
            @NotBlank @Pattern(regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).{8,64}$") String password,
            @Size(max = 64) String nickname,
            @NotBlank @Size(max = 160) String enterpriseName,
            @NotBlank @Pattern(regexp = "^[0-9A-Z]{18}$") String unifiedSocialCreditCode,
            @NotBlank @Size(max = 64) String contactName) { }

    public record EnterpriseProfileResponse(
            Long id, String enterpriseNo, String name, String unifiedSocialCreditCode,
            String contactName, String contactMobile, String status, String rejectReason,
            LocalDateTime submittedAt, LocalDateTime reviewedAt, String memberRole) { }

    public record EnterpriseReviewRequest(
            @NotBlank @Pattern(regexp = "APPROVED|REJECTED") String decision,
            @Size(max = 255) String reason) { }

    public record MemberCreateRequest(
            @NotBlank @Pattern(regexp = "^1[3-9]\\d{9}$") String mobile,
            @NotBlank @Pattern(regexp = "ENTERPRISE_ADMIN|ENTERPRISE_MEMBER") String roleCode) { }

    public record MemberStatusRequest(
            @NotBlank @Pattern(regexp = "ACTIVE|DISABLED") String status) { }

    public record MemberResponse(
            Long id, Long userId, String mobile, String nickname, String roleCode,
            String status, LocalDateTime createdAt) { }

    public record BatchCardRequest(
            @NotBlank @Size(max = 64) String cardProductCode,
            @NotBlank @Size(min = 6, max = 128) String cardNo,
            @NotBlank @Size(min = 4, max = 256) String cardPassword,
            @DecimalMin("0.01") BigDecimal faceValue) { }

    public record BatchCreateRequest(
            Long enterpriseId,
            @NotBlank @Size(max = 80) String batchNo,
            @NotBlank @Size(max = 128) String idempotencyKey,
            @NotEmpty @Size(max = 1000) List<@Valid BatchCardRequest> cards) { }

    public record BatchItemResponse(
            Long id, int rowNo, String productCode, String cardNoMasked, BigDecimal faceValue,
            BigDecimal recoveryRate, BigDecimal estimatedAmount, String status, String failureReason) { }

    public record BatchResponse(
            Long id, Long enterpriseId, String batchNo, String idempotencyKey, String sourceType,
            String status, int totalCount, int successCount, int failedCount,
            BigDecimal totalFaceValue, BigDecimal estimatedAmount, LocalDateTime submittedAt,
            List<BatchItemResponse> items) { }

    public record BatchQuoteItemRequest(
            @NotBlank @Size(max = 64) String cardProductCode,
            @DecimalMin("0.01") BigDecimal faceValue,
            @Min(1) @Max(1000) int quantity) { }

    public record BatchQuoteRequest(@NotEmpty @Size(max = 100) List<@Valid BatchQuoteItemRequest> items) { }

    public record BatchQuoteItemResponse(
            String cardProductCode, BigDecimal faceValue, int quantity,
            BigDecimal recoveryRate, BigDecimal estimatedAmount, String failureReason) { }

    public record BatchQuoteResponse(
            int totalQuantity, BigDecimal totalFaceValue, BigDecimal estimatedAmount,
            List<BatchQuoteItemResponse> items) { }

    public record ApiKeyCreateRequest(@NotBlank @Size(max = 100) String name) { }

    public record ApiKeyResponse(
            Long id, String name, String appKey, String secretMasked, String status,
            LocalDateTime lastUsedAt, LocalDateTime createdAt) { }

    public record ApiKeyCreatedResponse(ApiKeyResponse apiKey, String apiSecret) { }

    public record IpWhitelistCreateRequest(
            @NotBlank @Pattern(regexp = "^[0-9a-fA-F:.]{2,64}$") String ipAddress,
            @Size(max = 160) String remark) { }

    public record IpWhitelistResponse(
            Long id, String ipAddress, String remark, LocalDateTime createdAt) { }

    public record EnterpriseSettlementResponse(
            Long id, Long batchId, String batchNo, String settlementNo,
            BigDecimal amount, String status, LocalDateTime createdAt) { }

    public record ApiRequestLogResponse(
            Long id, String appKey, String requestMethod, String requestPath, String requestIp,
            String requestId, int responseStatus, String resultCode, long durationMs,
            LocalDateTime createdAt) { }

    public record EnterpriseOverviewResponse(
            EnterpriseProfileResponse profile, long memberCount, long batchCount,
            long apiKeyCount, BigDecimal pendingSettlementAmount) { }
}

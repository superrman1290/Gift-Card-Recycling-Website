package com.shouka.admin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class AdminOperationsDtos {
    private AdminOperationsDtos() {}

    public record StatisticsResponse(
            long registeredUsers, long verifiedUsers, long enterprises, long orders,
            BigDecimal transactionAmount, BigDecimal paidAmount, BigDecimal verificationSuccessRate,
            BigDecimal verificationFailureRate, long riskInterceptions, long inventoryCount,
            BigDecimal inventoryFaceValue, BigDecimal estimatedMargin, List<ProductRankingResponse> productRanking) {}

    public record ProductRankingResponse(Long productId, String productCode, String productName,
                                         long orderCount, BigDecimal transactionAmount) {}

    public record AdminUserResponse(Long id, String mobile, String nickname, String status,
                                    List<String> roles, String identityStatus, LocalDateTime createdAt) {}

    public record TicketRequest(Long userId, Long orderId, @NotBlank @Size(max = 200) String subject,
                                @NotBlank @Size(max = 2000) String content) {}
    public record TicketUpdateRequest(@NotBlank String status, @Size(max = 2000) String resolution) {}
    public record TicketResponse(Long id, String ticketNo, Long userId, Long orderId, String subject,
                                 String content, String status, Long assigneeId, String resolution,
                                 LocalDateTime createdAt, LocalDateTime resolvedAt) {}

    public record BlacklistRequest(@NotBlank String targetType, @NotBlank @Size(max = 256) String targetValue,
                                   @NotBlank @Size(max = 500) String reason) {}
    public record BlacklistUpdateRequest(@NotBlank String status) {}
    public record BlacklistResponse(Long id, String targetType, String targetValue, String reason,
                                    String status, Long createdBy, LocalDateTime createdAt, LocalDateTime liftedAt) {}

    public record LogResponse(Long id, Long operatorId, String operationType, String resourceType,
                              String resourceId, String detail, String requestId, String remoteIp,
                              LocalDateTime createdAt) {}

    public record SensitiveViewRequest(@NotNull Boolean confirmed, @NotBlank @Size(max = 500) String reason) {}
    public record SensitiveCardResponse(Long cardId, Long orderId, String cardNo, String cardPassword) {}
}

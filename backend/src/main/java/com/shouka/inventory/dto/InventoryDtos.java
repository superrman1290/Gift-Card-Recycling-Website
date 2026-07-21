package com.shouka.inventory.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class InventoryDtos {
    private InventoryDtos() {
    }

    public record InventoryStatusRequest(
            @NotBlank @Pattern(regexp = "AVAILABLE|LOCKED|SOLD|INVALID|EXPIRED") String status,
            @Size(max = 500) String remark) {
    }

    public record InventoryHistoryResponse(
            Long id,
            String oldStatus,
            String newStatus,
            String operationType,
            String operatorType,
            Long operatorId,
            String remark,
            LocalDateTime createdAt) {
    }

    public record InventoryResponse(
            Long id,
            String inventoryNo,
            Long orderId,
            String orderNo,
            Long orderCardId,
            String cardNoMasked,
            Long productId,
            String productCode,
            String productName,
            BigDecimal faceValue,
            BigDecimal acquisitionCost,
            String status,
            LocalDateTime acquiredAt,
            LocalDateTime lockedAt,
            LocalDateTime soldAt,
            LocalDateTime invalidAt,
            LocalDateTime expiredAt,
            LocalDateTime updatedAt,
            List<InventoryHistoryResponse> history) {
        public InventoryResponse {
            history = List.copyOf(history);
        }
    }
}

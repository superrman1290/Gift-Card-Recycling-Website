package com.shouka.cardcatalog.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;

public final class CatalogDtos {

    private CatalogDtos() {
    }

    public record CategoryUpsertRequest(
            @NotBlank
            @Pattern(regexp = "^[A-Z][A-Z0-9_]{1,63}$", message = "分类编码必须为大写字母、数字或下划线")
            String code,
            @NotBlank @Size(max = 64) String name,
            @Size(max = 255) String description,
            @Min(0) int sortOrder,
            boolean enabled) {
    }

    public record ProductUpsertRequest(
            @NotNull @Positive Long categoryId,
            @NotBlank
            @Pattern(regexp = "^[A-Z][A-Z0-9_]{1,63}$", message = "卡种编码必须为大写字母、数字或下划线")
            String code,
            @NotBlank @Size(max = 100) String name,
            @NotBlank @Size(max = 100) String issuer,
            @Size(max = 500) String description,
            @Size(max = 255) String imageUrl,
            @Size(max = 500) String redemptionInstructions,
            @Min(0) int sortOrder,
            boolean enabled) {
    }

    public record DenominationUpsertRequest(
            @NotNull @DecimalMin(value = "0.01")
            @Digits(integer = 16, fraction = 2)
            BigDecimal faceValue,
            @Min(0) int sortOrder,
            boolean enabled) {
    }

    public record EnabledRequest(boolean enabled) {
    }

    public record CategoryResponse(
            Long id,
            String code,
            String name,
            String description,
            int sortOrder,
            boolean enabled,
            long productCount) {
    }

    public record DenominationResponse(
            Long id,
            Long productId,
            BigDecimal faceValue,
            int sortOrder,
            boolean enabled,
            Long recoveryRateId,
            BigDecimal recoveryRate,
            boolean recoveryRateEnabled) {
    }

    public record ProductResponse(
            Long id,
            Long categoryId,
            String categoryName,
            String code,
            String name,
            String issuer,
            String description,
            String imageUrl,
            String redemptionInstructions,
            int sortOrder,
            boolean enabled,
            List<DenominationResponse> denominations) {

        public ProductResponse {
            denominations = List.copyOf(denominations);
        }
    }
}

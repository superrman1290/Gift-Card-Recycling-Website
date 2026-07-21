package com.shouka.quotation.service;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;

public interface QuoteCache {

    Optional<CachedQuote> get(Long quoteId);

    void put(CachedQuote quote, Duration ttl);

    void evict(Long quoteId);

    record CachedQuote(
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
            LocalDateTime expiresAt,
            String status) {
    }
}

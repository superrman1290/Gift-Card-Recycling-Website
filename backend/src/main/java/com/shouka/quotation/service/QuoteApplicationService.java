package com.shouka.quotation.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.shouka.cardcatalog.mapper.CardCategoryMapper;
import com.shouka.cardcatalog.mapper.CardDenominationMapper;
import com.shouka.cardcatalog.mapper.CardProductMapper;
import com.shouka.cardcatalog.model.CardCategoryEntity;
import com.shouka.cardcatalog.model.CardDenominationEntity;
import com.shouka.cardcatalog.model.CardProductEntity;
import com.shouka.common.exception.BusinessException;
import com.shouka.common.exception.ErrorCode;
import com.shouka.quotation.config.QuoteProperties;
import com.shouka.quotation.dto.QuotationDtos.QuoteRequest;
import com.shouka.quotation.dto.QuotationDtos.QuoteResponse;
import com.shouka.quotation.mapper.CardQuoteMapper;
import com.shouka.quotation.mapper.RecoveryRateMapper;
import com.shouka.quotation.model.CardQuoteEntity;
import com.shouka.quotation.model.RecoveryRateEntity;
import com.shouka.quotation.service.QuoteCache.CachedQuote;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class QuoteApplicationService {

    private static final ZoneOffset BUSINESS_ZONE_OFFSET = ZoneOffset.ofHours(8);
    private static final DateTimeFormatter QUOTE_TIME_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final CardProductMapper productMapper;
    private final CardCategoryMapper categoryMapper;
    private final CardDenominationMapper denominationMapper;
    private final RecoveryRateMapper rateMapper;
    private final CardQuoteMapper quoteMapper;
    private final QuoteCache quoteCache;
    private final QuoteProperties properties;
    private final Clock clock;

    public QuoteApplicationService(
            CardProductMapper productMapper,
            CardCategoryMapper categoryMapper,
            CardDenominationMapper denominationMapper,
            RecoveryRateMapper rateMapper,
            CardQuoteMapper quoteMapper,
            QuoteCache quoteCache,
            QuoteProperties properties,
            Clock clock) {
        this.productMapper = productMapper;
        this.categoryMapper = categoryMapper;
        this.denominationMapper = denominationMapper;
        this.rateMapper = rateMapper;
        this.quoteMapper = quoteMapper;
        this.quoteCache = quoteCache;
        this.properties = properties;
        this.clock = clock;
    }

    /** Calculates an immutable two-decimal quote and caches it for its configured lifetime. */
    @Transactional
    public QuoteResponse create(Long userId, QuoteRequest request) {
        CardProductEntity product = requireAvailableProduct(request.cardProductId());
        CardDenominationEntity denomination = requireAvailableDenomination(
                product.getId(), request.faceValue());
        RecoveryRateEntity rate = requireAvailableRate(denomination.getId());
        LocalDateTime now = now();
        LocalDateTime expiresAt = now.plusMinutes(properties.expireMinutes());
        BigDecimal amount = denomination.getFaceValue()
                .multiply(rate.getRecoveryRate())
                .multiply(BigDecimal.valueOf(request.quantity()))
                .setScale(2, RoundingMode.HALF_UP);

        CardQuoteEntity entity = new CardQuoteEntity();
        entity.setQuoteNo(newQuoteNo(now));
        entity.setUserId(userId);
        entity.setProductId(product.getId());
        entity.setDenominationId(denomination.getId());
        entity.setFaceValue(denomination.getFaceValue());
        entity.setQuantity(request.quantity());
        entity.setRecoveryRate(rate.getRecoveryRate());
        entity.setEstimatedAmount(amount);
        entity.setExpiresAt(expiresAt);
        entity.setStatus("ACTIVE");
        entity.setUpdatedAt(now);
        quoteMapper.insert(entity);

        CachedQuote cached = toCachedQuote(entity, product);
        quoteCache.put(cached, Duration.ofMinutes(properties.expireMinutes()));
        return toResponse(cached, true);
    }

    /** Returns a cached quote when present and falls back to its immutable database record. */
    public QuoteResponse get(Long quoteId) {
        java.util.Optional<CachedQuote> cached = quoteCache.get(quoteId);
        if (cached.isPresent()) {
            CachedQuote value = cached.get();
            return toResponse(value, isValid(value.status(), value.expiresAt()));
        }

        CardQuoteEntity entity = requireQuote(quoteId);
        CardProductEntity product = productMapper.selectById(entity.getProductId());
        if (product == null) {
            throw new BusinessException(ErrorCode.CARD_PRODUCT_NOT_FOUND);
        }
        boolean valid = isValid(entity.getStatus(), entity.getExpiresAt());
        CachedQuote value = toCachedQuote(entity, product);
        if (valid) {
            quoteCache.put(value, Duration.between(clock.instant(),
                    entity.getExpiresAt().toInstant(BUSINESS_ZONE_OFFSET)));
        }
        return toResponse(value, valid);
    }

    /** Loads a quote for order creation and rejects inactive or expired records. */
    public CardQuoteEntity requireUsable(Long quoteId) {
        CardQuoteEntity entity = requireQuote(quoteId);
        if (!isValid(entity.getStatus(), entity.getExpiresAt())) {
            throw new BusinessException(ErrorCode.QUOTE_EXPIRED);
        }
        return entity;
    }

    private CardProductEntity requireAvailableProduct(Long productId) {
        CardProductEntity product = productMapper.selectById(productId);
        if (product == null) {
            throw new BusinessException(ErrorCode.CARD_PRODUCT_NOT_FOUND);
        }
        CardCategoryEntity category = categoryMapper.selectById(product.getCategoryId());
        if (!isEnabled(product.getEnabled()) || category == null || !isEnabled(category.getEnabled())) {
            throw new BusinessException(ErrorCode.CARD_PRODUCT_UNAVAILABLE);
        }
        return product;
    }

    private CardDenominationEntity requireAvailableDenomination(Long productId, BigDecimal faceValue) {
        BigDecimal normalizedFaceValue = faceValue.setScale(2, RoundingMode.UNNECESSARY);
        CardDenominationEntity denomination = denominationMapper.selectOne(
                new LambdaQueryWrapper<CardDenominationEntity>()
                        .eq(CardDenominationEntity::getProductId, productId)
                        .eq(CardDenominationEntity::getFaceValue, normalizedFaceValue));
        if (denomination == null || !isEnabled(denomination.getEnabled())) {
            throw new BusinessException(ErrorCode.CARD_PRODUCT_UNAVAILABLE);
        }
        return denomination;
    }

    private RecoveryRateEntity requireAvailableRate(Long denominationId) {
        RecoveryRateEntity rate = rateMapper.selectOne(new LambdaQueryWrapper<RecoveryRateEntity>()
                .eq(RecoveryRateEntity::getDenominationId, denominationId));
        if (rate == null || !isEnabled(rate.getEnabled())) {
            throw new BusinessException(ErrorCode.RECOVERY_RATE_UNAVAILABLE);
        }
        return rate;
    }

    private CardQuoteEntity requireQuote(Long quoteId) {
        CardQuoteEntity entity = quoteMapper.selectById(quoteId);
        if (entity == null) {
            throw new BusinessException(ErrorCode.QUOTE_NOT_FOUND);
        }
        return entity;
    }

    private CachedQuote toCachedQuote(CardQuoteEntity entity, CardProductEntity product) {
        return new CachedQuote(
                entity.getId(),
                entity.getQuoteNo(),
                product.getId(),
                product.getCode(),
                product.getName(),
                product.getImageUrl(),
                entity.getFaceValue(),
                entity.getQuantity(),
                entity.getRecoveryRate(),
                entity.getEstimatedAmount(),
                entity.getExpiresAt(),
                entity.getStatus());
    }

    private QuoteResponse toResponse(CachedQuote quote, boolean valid) {
        return new QuoteResponse(
                quote.quoteId(),
                quote.quoteNo(),
                quote.cardProductId(),
                quote.cardProductCode(),
                quote.cardProductName(),
                quote.imageUrl(),
                quote.faceValue(),
                quote.quantity(),
                quote.recoveryRate(),
                quote.estimatedAmount(),
                quote.expiresAt().atOffset(BUSINESS_ZONE_OFFSET),
                valid);
    }

    private boolean isValid(String status, LocalDateTime expiresAt) {
        return "ACTIVE".equals(status) && expiresAt.isAfter(now());
    }

    private boolean isEnabled(Integer value) {
        return Integer.valueOf(1).equals(value);
    }

    private String newQuoteNo(LocalDateTime now) {
        return "QT" + QUOTE_TIME_FORMAT.format(now)
                + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase(java.util.Locale.ROOT);
    }

    private LocalDateTime now() {
        return LocalDateTime.ofInstant(clock.instant(), BUSINESS_ZONE_OFFSET);
    }
}

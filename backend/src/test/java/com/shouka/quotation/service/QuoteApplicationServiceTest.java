package com.shouka.quotation.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
import com.shouka.quotation.mapper.CardQuoteMapper;
import com.shouka.quotation.mapper.RecoveryRateMapper;
import com.shouka.quotation.model.CardQuoteEntity;
import com.shouka.quotation.model.RecoveryRateEntity;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class QuoteApplicationServiceTest {

    private static final Instant NOW = Instant.parse("2026-07-21T08:00:00Z");

    @Mock
    private CardProductMapper productMapper;
    @Mock
    private CardCategoryMapper categoryMapper;
    @Mock
    private CardDenominationMapper denominationMapper;
    @Mock
    private RecoveryRateMapper rateMapper;
    @Mock
    private CardQuoteMapper quoteMapper;
    @Mock
    private QuoteCache quoteCache;

    private QuoteApplicationService service;

    @BeforeEach
    void setUp() {
        service = new QuoteApplicationService(
                productMapper,
                categoryMapper,
                denominationMapper,
                rateMapper,
                quoteMapper,
                quoteCache,
                new QuoteProperties(5),
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void calculatesTwoDecimalAmountAndCachesQuoteForFiveMinutes() {
        CardProductEntity product = product(11L, 3L, 1);
        CardCategoryEntity category = category(3L, 1);
        CardDenominationEntity denomination = denomination(21L, 11L, "100.00", 1);
        RecoveryRateEntity rate = rate(31L, 11L, 21L, "0.940000", 1);
        when(productMapper.selectById(11L)).thenReturn(product);
        when(categoryMapper.selectById(3L)).thenReturn(category);
        when(denominationMapper.selectOne(any())).thenReturn(denomination);
        when(rateMapper.selectOne(any())).thenReturn(rate);
        when(quoteMapper.insert(any(CardQuoteEntity.class))).thenAnswer(invocation -> {
            CardQuoteEntity entity = invocation.getArgument(0);
            entity.setId(41L);
            return 1;
        });

        var response = service.create(7L, new QuoteRequest(11L, new BigDecimal("100.00"), 3));

        assertThat(response.estimatedAmount()).isEqualByComparingTo("282.00");
        assertThat(response.recoveryRate()).isEqualByComparingTo("0.940000");
        assertThat(response.expiresAt()).isEqualTo(OffsetDateTime.parse("2026-07-21T16:05:00+08:00"));
        assertThat(response.valid()).isTrue();
        ArgumentCaptor<QuoteCache.CachedQuote> cached = ArgumentCaptor.forClass(QuoteCache.CachedQuote.class);
        verify(quoteCache).put(cached.capture(), eq(Duration.ofMinutes(5)));
        assertThat(cached.getValue().estimatedAmount()).isEqualByComparingTo("282.00");
    }

    @Test
    void rejectsExpiredQuoteBeforeOrderCreation() {
        CardQuoteEntity quote = new CardQuoteEntity();
        quote.setId(41L);
        quote.setStatus("ACTIVE");
        quote.setExpiresAt(LocalDateTime.ofInstant(NOW.minusSeconds(1), ZoneOffset.ofHours(8)));
        when(quoteMapper.selectById(41L)).thenReturn(quote);

        assertThatThrownBy(() -> service.requireUsable(41L))
                .isInstanceOfSatisfying(BusinessException.class,
                        exception -> assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.QUOTE_EXPIRED));
    }

    private CardProductEntity product(Long id, Long categoryId, int enabled) {
        CardProductEntity entity = new CardProductEntity();
        entity.setId(id);
        entity.setCategoryId(categoryId);
        entity.setCode("TEST_CARD");
        entity.setName("测试卡");
        entity.setImageUrl("/images/cards/test.webp");
        entity.setEnabled(enabled);
        return entity;
    }

    private CardCategoryEntity category(Long id, int enabled) {
        CardCategoryEntity entity = new CardCategoryEntity();
        entity.setId(id);
        entity.setEnabled(enabled);
        return entity;
    }

    private CardDenominationEntity denomination(
            Long id, Long productId, String faceValue, int enabled) {
        CardDenominationEntity entity = new CardDenominationEntity();
        entity.setId(id);
        entity.setProductId(productId);
        entity.setFaceValue(new BigDecimal(faceValue));
        entity.setEnabled(enabled);
        return entity;
    }

    private RecoveryRateEntity rate(
            Long id, Long productId, Long denominationId, String value, int enabled) {
        RecoveryRateEntity entity = new RecoveryRateEntity();
        entity.setId(id);
        entity.setProductId(productId);
        entity.setDenominationId(denominationId);
        entity.setRecoveryRate(new BigDecimal(value));
        entity.setEnabled(enabled);
        return entity;
    }
}

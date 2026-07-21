package com.shouka.enterprise.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.shouka.cardcatalog.mapper.CardDenominationMapper;
import com.shouka.cardcatalog.mapper.CardProductMapper;
import com.shouka.cardcatalog.model.CardDenominationEntity;
import com.shouka.cardcatalog.model.CardProductEntity;
import com.shouka.enterprise.dto.EnterpriseDtos.BatchQuoteItemRequest;
import com.shouka.enterprise.dto.EnterpriseDtos.BatchQuoteItemResponse;
import com.shouka.enterprise.dto.EnterpriseDtos.BatchQuoteRequest;
import com.shouka.enterprise.dto.EnterpriseDtos.BatchQuoteResponse;
import com.shouka.quotation.mapper.RecoveryRateMapper;
import com.shouka.quotation.model.RecoveryRateEntity;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class EnterpriseBatchPricingService {
    private final CardProductMapper productMapper;
    private final CardDenominationMapper denominationMapper;
    private final RecoveryRateMapper rateMapper;

    public EnterpriseBatchPricingService(
            CardProductMapper productMapper, CardDenominationMapper denominationMapper,
            RecoveryRateMapper rateMapper) {
        this.productMapper = productMapper;
        this.denominationMapper = denominationMapper;
        this.rateMapper = rateMapper;
    }

    public BatchQuoteResponse quote(BatchQuoteRequest request) {
        List<BatchQuoteItemResponse> items = new ArrayList<>();
        BigDecimal totalFace = BigDecimal.ZERO.setScale(2);
        BigDecimal totalAmount = BigDecimal.ZERO.setScale(2);
        int totalQuantity = 0;
        for (BatchQuoteItemRequest item : request.items()) {
            Pricing pricing = price(item.cardProductCode(), item.faceValue());
            BigDecimal itemFace = item.faceValue().setScale(2, RoundingMode.UNNECESSARY)
                    .multiply(BigDecimal.valueOf(item.quantity()));
            BigDecimal amount = pricing.available()
                    ? itemFace.multiply(pricing.recoveryRate()).setScale(2, RoundingMode.HALF_UP) : null;
            items.add(new BatchQuoteItemResponse(item.cardProductCode(), item.faceValue(), item.quantity(),
                    pricing.recoveryRate(), amount, pricing.failureReason()));
            totalQuantity += item.quantity();
            totalFace = totalFace.add(itemFace);
            if (amount != null) totalAmount = totalAmount.add(amount);
        }
        return new BatchQuoteResponse(totalQuantity, totalFace, totalAmount, items);
    }

    public Pricing price(String productCode, BigDecimal faceValue) {
        CardProductEntity product = productMapper.selectOne(new LambdaQueryWrapper<CardProductEntity>()
                .eq(CardProductEntity::getCode, productCode.trim().toUpperCase(java.util.Locale.ROOT)));
        if (product == null || !Integer.valueOf(1).equals(product.getEnabled())) {
            return Pricing.failure("卡种不存在或已停用");
        }
        BigDecimal normalized;
        try {
            normalized = faceValue.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException exception) {
            return Pricing.failure("面值最多保留两位小数");
        }
        CardDenominationEntity denomination = denominationMapper.selectOne(
                new LambdaQueryWrapper<CardDenominationEntity>()
                        .eq(CardDenominationEntity::getProductId, product.getId())
                        .eq(CardDenominationEntity::getFaceValue, normalized)
                        .eq(CardDenominationEntity::getEnabled, 1));
        if (denomination == null) return Pricing.failure("该卡种面值不可回收");
        RecoveryRateEntity rate = rateMapper.selectOne(new LambdaQueryWrapper<RecoveryRateEntity>()
                .eq(RecoveryRateEntity::getDenominationId, denomination.getId())
                .eq(RecoveryRateEntity::getEnabled, 1));
        if (rate == null) return Pricing.failure("该卡种面值未配置回收率");
        return new Pricing(product.getId(), rate.getRecoveryRate(), null);
    }

    public record Pricing(Long productId, BigDecimal recoveryRate, String failureReason) {
        public static Pricing failure(String reason) { return new Pricing(null, null, reason); }
        public boolean available() { return failureReason == null; }
    }
}

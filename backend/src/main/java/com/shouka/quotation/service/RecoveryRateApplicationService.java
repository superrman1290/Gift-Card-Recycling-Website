package com.shouka.quotation.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.shouka.cardcatalog.mapper.CardDenominationMapper;
import com.shouka.cardcatalog.mapper.CardProductMapper;
import com.shouka.cardcatalog.model.CardDenominationEntity;
import com.shouka.cardcatalog.model.CardProductEntity;
import com.shouka.common.exception.BusinessException;
import com.shouka.common.exception.ErrorCode;
import com.shouka.quotation.dto.QuotationDtos.RecoveryRateHistoryResponse;
import com.shouka.quotation.dto.QuotationDtos.RecoveryRateResponse;
import com.shouka.quotation.dto.QuotationDtos.RecoveryRateUpsertRequest;
import com.shouka.quotation.mapper.RecoveryRateHistoryMapper;
import com.shouka.quotation.mapper.RecoveryRateMapper;
import com.shouka.quotation.model.RecoveryRateEntity;
import com.shouka.quotation.model.RecoveryRateHistoryEntity;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RecoveryRateApplicationService {

    private static final ZoneOffset BUSINESS_ZONE_OFFSET = ZoneOffset.ofHours(8);

    private final RecoveryRateMapper rateMapper;
    private final RecoveryRateHistoryMapper historyMapper;
    private final CardDenominationMapper denominationMapper;
    private final CardProductMapper productMapper;
    private final Clock clock;

    public RecoveryRateApplicationService(
            RecoveryRateMapper rateMapper,
            RecoveryRateHistoryMapper historyMapper,
            CardDenominationMapper denominationMapper,
            CardProductMapper productMapper,
            Clock clock) {
        this.rateMapper = rateMapper;
        this.historyMapper = historyMapper;
        this.denominationMapper = denominationMapper;
        this.productMapper = productMapper;
        this.clock = clock;
    }

    /** Lists current recovery-rate configuration, optionally scoped to one product. */
    public List<RecoveryRateResponse> list(Long productId) {
        return rateMapper.selectList(new LambdaQueryWrapper<RecoveryRateEntity>()
                        .eq(productId != null, RecoveryRateEntity::getProductId, productId)
                        .orderByAsc(RecoveryRateEntity::getProductId)
                        .orderByAsc(RecoveryRateEntity::getDenominationId))
                .stream()
                .map(this::toResponse)
                .toList();
    }

    /** Creates or updates a denomination rate and appends an immutable audit record. */
    @Transactional
    public RecoveryRateResponse upsert(
            Long denominationId,
            Long changedBy,
            RecoveryRateUpsertRequest request) {
        CardDenominationEntity denomination = requireDenomination(denominationId);
        CardProductEntity product = requireProduct(denomination.getProductId());
        RecoveryRateEntity entity = rateMapper.selectOne(new LambdaQueryWrapper<RecoveryRateEntity>()
                .eq(RecoveryRateEntity::getDenominationId, denominationId));
        java.math.BigDecimal oldRate = entity == null ? null : entity.getRecoveryRate();
        if (entity == null) {
            entity = new RecoveryRateEntity();
            entity.setProductId(product.getId());
            entity.setDenominationId(denominationId);
        }
        entity.setRecoveryRate(request.recoveryRate().setScale(6, RoundingMode.UNNECESSARY));
        entity.setEnabled(request.enabled() ? 1 : 0);
        entity.setUpdatedBy(changedBy);
        entity.setUpdatedAt(now());
        if (entity.getId() == null) {
            rateMapper.insert(entity);
        } else {
            rateMapper.updateById(entity);
        }

        RecoveryRateHistoryEntity history = new RecoveryRateHistoryEntity();
        history.setRecoveryRateId(entity.getId());
        history.setProductId(product.getId());
        history.setDenominationId(denominationId);
        history.setOldRate(oldRate);
        history.setNewRate(entity.getRecoveryRate());
        history.setChangedBy(changedBy);
        history.setChangeReason(request.changeReason().trim());
        history.setCreatedAt(now());
        historyMapper.insert(history);
        return toResponse(entity, product, denomination);
    }

    /** Lists immutable recovery-rate changes in reverse chronological order. */
    public List<RecoveryRateHistoryResponse> history(Long productId) {
        return historyMapper.selectList(new LambdaQueryWrapper<RecoveryRateHistoryEntity>()
                        .eq(productId != null, RecoveryRateHistoryEntity::getProductId, productId)
                        .orderByDesc(RecoveryRateHistoryEntity::getCreatedAt)
                        .orderByDesc(RecoveryRateHistoryEntity::getId))
                .stream()
                .map(this::toHistoryResponse)
                .toList();
    }

    private RecoveryRateResponse toResponse(RecoveryRateEntity entity) {
        CardDenominationEntity denomination = requireDenomination(entity.getDenominationId());
        return toResponse(entity, requireProduct(entity.getProductId()), denomination);
    }

    private RecoveryRateResponse toResponse(
            RecoveryRateEntity entity,
            CardProductEntity product,
            CardDenominationEntity denomination) {
        return new RecoveryRateResponse(
                entity.getId(),
                product.getId(),
                product.getName(),
                denomination.getId(),
                denomination.getFaceValue(),
                entity.getRecoveryRate(),
                Integer.valueOf(1).equals(entity.getEnabled()),
                entity.getUpdatedAt());
    }

    private RecoveryRateHistoryResponse toHistoryResponse(RecoveryRateHistoryEntity entity) {
        CardProductEntity product = requireProduct(entity.getProductId());
        CardDenominationEntity denomination = requireDenomination(entity.getDenominationId());
        return new RecoveryRateHistoryResponse(
                entity.getId(),
                entity.getRecoveryRateId(),
                product.getId(),
                product.getName(),
                denomination.getId(),
                denomination.getFaceValue(),
                entity.getOldRate(),
                entity.getNewRate(),
                entity.getChangedBy(),
                entity.getChangeReason(),
                entity.getCreatedAt());
    }

    private CardDenominationEntity requireDenomination(Long denominationId) {
        CardDenominationEntity entity = denominationMapper.selectById(denominationId);
        if (entity == null) {
            throw new BusinessException(ErrorCode.CARD_DENOMINATION_NOT_FOUND);
        }
        return entity;
    }

    private CardProductEntity requireProduct(Long productId) {
        CardProductEntity entity = productMapper.selectById(productId);
        if (entity == null) {
            throw new BusinessException(ErrorCode.CARD_PRODUCT_NOT_FOUND);
        }
        return entity;
    }

    private LocalDateTime now() {
        return LocalDateTime.ofInstant(clock.instant(), BUSINESS_ZONE_OFFSET);
    }
}

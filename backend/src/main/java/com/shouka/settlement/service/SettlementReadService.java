package com.shouka.settlement.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.shouka.common.exception.BusinessException;
import com.shouka.common.exception.ErrorCode;
import com.shouka.common.response.PageResponse;
import com.shouka.inventory.domain.InventoryStatus;
import com.shouka.inventory.mapper.CardInventoryMapper;
import com.shouka.inventory.model.CardInventoryEntity;
import com.shouka.recoveryorder.mapper.RecoveryOrderMapper;
import com.shouka.recoveryorder.model.RecoveryOrderEntity;
import com.shouka.settlement.domain.SettlementStatus;
import com.shouka.settlement.dto.SettlementDtos.FinancialTransactionResponse;
import com.shouka.settlement.dto.SettlementDtos.PaymentHistoryResponse;
import com.shouka.settlement.dto.SettlementDtos.PaymentResponse;
import com.shouka.settlement.dto.SettlementDtos.ReconciliationResponse;
import com.shouka.settlement.dto.SettlementDtos.SettlementDetailResponse;
import com.shouka.settlement.dto.SettlementDtos.SettlementHistoryResponse;
import com.shouka.settlement.dto.SettlementDtos.SettlementListItemResponse;
import com.shouka.settlement.mapper.FinancialTransactionMapper;
import com.shouka.settlement.mapper.PaymentRequestMapper;
import com.shouka.settlement.mapper.PaymentStatusHistoryMapper;
import com.shouka.settlement.mapper.ReconciliationRecordMapper;
import com.shouka.settlement.mapper.SettlementOrderMapper;
import com.shouka.settlement.mapper.SettlementStatusHistoryMapper;
import com.shouka.settlement.model.FinancialTransactionEntity;
import com.shouka.settlement.model.PaymentRequestEntity;
import com.shouka.settlement.model.PaymentStatusHistoryEntity;
import com.shouka.settlement.model.ReconciliationRecordEntity;
import com.shouka.settlement.model.SettlementOrderEntity;
import com.shouka.settlement.model.SettlementStatusHistoryEntity;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class SettlementReadService {
    private final SettlementOrderMapper settlementMapper;
    private final SettlementStatusHistoryMapper settlementHistoryMapper;
    private final PaymentRequestMapper paymentMapper;
    private final PaymentStatusHistoryMapper paymentHistoryMapper;
    private final FinancialTransactionMapper financialMapper;
    private final ReconciliationRecordMapper reconciliationMapper;
    private final CardInventoryMapper inventoryMapper;
    private final RecoveryOrderMapper orderMapper;

    public SettlementReadService(
            SettlementOrderMapper settlementMapper,
            SettlementStatusHistoryMapper settlementHistoryMapper,
            PaymentRequestMapper paymentMapper,
            PaymentStatusHistoryMapper paymentHistoryMapper,
            FinancialTransactionMapper financialMapper,
            ReconciliationRecordMapper reconciliationMapper,
            CardInventoryMapper inventoryMapper,
            RecoveryOrderMapper orderMapper) {
        this.settlementMapper = settlementMapper;
        this.settlementHistoryMapper = settlementHistoryMapper;
        this.paymentMapper = paymentMapper;
        this.paymentHistoryMapper = paymentHistoryMapper;
        this.financialMapper = financialMapper;
        this.reconciliationMapper = reconciliationMapper;
        this.inventoryMapper = inventoryMapper;
        this.orderMapper = orderMapper;
    }

    /** Lists settlement records using optional administrative filters. */
    public PageResponse<SettlementListItemResponse> list(
            String status, Long orderId, Long userId, long page, long pageSize) {
        validateStatus(status);
        Page<SettlementOrderEntity> result = settlementMapper.selectPage(
                Page.of(page, pageSize),
                new LambdaQueryWrapper<SettlementOrderEntity>()
                        .eq(status != null && !status.isBlank(), SettlementOrderEntity::getStatus, status)
                        .eq(orderId != null, SettlementOrderEntity::getOrderId, orderId)
                        .eq(userId != null, SettlementOrderEntity::getUserId, userId)
                        .orderByDesc(SettlementOrderEntity::getCreatedAt)
                        .orderByDesc(SettlementOrderEntity::getId));
        return new PageResponse<>(result.getRecords().stream().map(this::toListItem).toList(),
                result.getCurrent(), result.getSize(), result.getTotal());
    }

    /** Returns one administrative settlement detail. */
    public SettlementDetailResponse get(Long settlementId) {
        SettlementOrderEntity settlement = settlementMapper.selectById(settlementId);
        if (settlement == null) {
            throw new BusinessException(ErrorCode.SETTLEMENT_NOT_FOUND);
        }
        return toDetail(settlement);
    }

    /** Returns the settlement result for an owned order. */
    public SettlementDetailResponse getForUser(Long userId, Long orderId) {
        SettlementOrderEntity settlement = settlementMapper.selectOne(
                new LambdaQueryWrapper<SettlementOrderEntity>()
                        .eq(SettlementOrderEntity::getOrderId, orderId)
                        .eq(SettlementOrderEntity::getUserId, userId));
        if (settlement == null) {
            throw new BusinessException(ErrorCode.SETTLEMENT_NOT_FOUND);
        }
        return toDetail(settlement);
    }

    /** Lists automatic reconciliation results. */
    public PageResponse<ReconciliationResponse> listReconciliations(
            String status, long page, long pageSize) {
        Page<ReconciliationRecordEntity> result = reconciliationMapper.selectPage(
                Page.of(page, pageSize),
                new LambdaQueryWrapper<ReconciliationRecordEntity>()
                        .eq(status != null && !status.isBlank(),
                                ReconciliationRecordEntity::getStatus, status)
                        .orderByDesc(ReconciliationRecordEntity::getCheckedAt)
                        .orderByDesc(ReconciliationRecordEntity::getId));
        return new PageResponse<>(result.getRecords().stream()
                .map(this::toReconciliation).toList(),
                result.getCurrent(), result.getSize(), result.getTotal());
    }

    private SettlementListItemResponse toListItem(SettlementOrderEntity settlement) {
        RecoveryOrderEntity order = orderMapper.selectById(settlement.getOrderId());
        return new SettlementListItemResponse(
                settlement.getId(), settlement.getSettlementNo(), settlement.getOrderId(),
                order == null ? null : order.getOrderNo(), settlement.getUserId(),
                settlement.getAmount(), settlement.getPaymentAccountType(),
                settlement.getPaymentAccountMasked(), settlement.getStatus(),
                settlement.getFailureCode(), settlement.getFailureReason(),
                settlement.getPaidAt(), settlement.getCreatedAt());
    }

    private SettlementDetailResponse toDetail(SettlementOrderEntity settlement) {
        RecoveryOrderEntity order = orderMapper.selectById(settlement.getOrderId());
        PaymentRequestEntity payment = paymentMapper.selectOne(
                new LambdaQueryWrapper<PaymentRequestEntity>()
                        .eq(PaymentRequestEntity::getSettlementId, settlement.getId())
                        .orderByDesc(PaymentRequestEntity::getId)
                        .last("LIMIT 1"));
        FinancialTransactionEntity financial = financialMapper.selectOne(
                new LambdaQueryWrapper<FinancialTransactionEntity>()
                        .eq(FinancialTransactionEntity::getSettlementId, settlement.getId())
                        .last("LIMIT 1"));
        ReconciliationRecordEntity reconciliation = reconciliationMapper.selectOne(
                new LambdaQueryWrapper<ReconciliationRecordEntity>()
                        .eq(ReconciliationRecordEntity::getSettlementId, settlement.getId()));
        long inventoryCount = inventoryMapper.selectCount(
                new LambdaQueryWrapper<CardInventoryEntity>()
                        .eq(CardInventoryEntity::getOrderId, settlement.getOrderId()));
        long availableCount = inventoryMapper.selectCount(
                new LambdaQueryWrapper<CardInventoryEntity>()
                        .eq(CardInventoryEntity::getOrderId, settlement.getOrderId())
                        .eq(CardInventoryEntity::getStatus, InventoryStatus.AVAILABLE.name()));
        List<SettlementHistoryResponse> history = settlementHistoryMapper.selectList(
                        new LambdaQueryWrapper<SettlementStatusHistoryEntity>()
                                .eq(SettlementStatusHistoryEntity::getSettlementId, settlement.getId())
                                .orderByAsc(SettlementStatusHistoryEntity::getCreatedAt)
                                .orderByAsc(SettlementStatusHistoryEntity::getId))
                .stream().map(item -> new SettlementHistoryResponse(
                        item.getId(), item.getOldStatus(), item.getNewStatus(),
                        item.getOperationType(), item.getOperatorType(), item.getOperatorId(),
                        item.getRemark(), item.getCreatedAt())).toList();
        return new SettlementDetailResponse(
                settlement.getId(), settlement.getSettlementNo(), settlement.getOrderId(),
                order == null ? null : order.getOrderNo(), settlement.getUserId(),
                settlement.getAmount(), settlement.getPaymentAccountId(),
                settlement.getPaymentAccountType(), settlement.getPaymentAccountMasked(),
                settlement.getStatus(), settlement.getFailureCode(), settlement.getFailureReason(),
                settlement.getPaidAt(), settlement.getCreatedAt(),
                payment == null ? null : toPayment(payment),
                financial == null ? null : toFinancial(financial),
                reconciliation == null ? null : toReconciliation(reconciliation),
                inventoryCount, availableCount, history);
    }

    private PaymentResponse toPayment(PaymentRequestEntity payment) {
        List<PaymentHistoryResponse> history = paymentHistoryMapper.selectList(
                        new LambdaQueryWrapper<PaymentStatusHistoryEntity>()
                                .eq(PaymentStatusHistoryEntity::getPaymentRequestId, payment.getId())
                                .orderByAsc(PaymentStatusHistoryEntity::getCreatedAt)
                                .orderByAsc(PaymentStatusHistoryEntity::getId))
                .stream().map(item -> new PaymentHistoryResponse(
                        item.getId(), item.getOldStatus(), item.getNewStatus(),
                        item.getProviderStatus(), item.getFailureCode(),
                        item.getRemark(), item.getCreatedAt())).toList();
        return new PaymentResponse(
                payment.getId(), payment.getPaymentNo(), payment.getSettlementId(),
                payment.getIdempotencyKey(), payment.getAmount(), payment.getProvider(),
                payment.getStatus(), payment.getProviderTransactionNo(), payment.getProviderStatus(),
                payment.getFailureCode(), payment.getFailureReason(), payment.getRequestedAt(),
                payment.getCompletedAt(), history);
    }

    private FinancialTransactionResponse toFinancial(FinancialTransactionEntity financial) {
        return new FinancialTransactionResponse(
                financial.getId(), financial.getTransactionNo(), financial.getTransactionType(),
                financial.getDirection(), financial.getAmount(), financial.getStatus(),
                financial.getProviderTransactionNo(), financial.getOccurredAt());
    }

    private ReconciliationResponse toReconciliation(ReconciliationRecordEntity reconciliation) {
        SettlementOrderEntity settlement = settlementMapper.selectById(reconciliation.getSettlementId());
        RecoveryOrderEntity order = settlement == null
                ? null : orderMapper.selectById(settlement.getOrderId());
        return new ReconciliationResponse(
                reconciliation.getId(), reconciliation.getReconciliationNo(),
                reconciliation.getSettlementId(), settlement == null ? null : settlement.getSettlementNo(),
                settlement == null ? null : settlement.getOrderId(), order == null ? null : order.getOrderNo(),
                reconciliation.getExpectedAmount(), reconciliation.getActualAmount(),
                reconciliation.getDifferenceAmount(), reconciliation.getStatus(),
                reconciliation.getCheckedAt(), reconciliation.getRemark());
    }

    private void validateStatus(String status) {
        if (status == null || status.isBlank()) {
            return;
        }
        try {
            SettlementStatus.valueOf(status);
        } catch (IllegalArgumentException exception) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "结算状态不正确");
        }
    }
}

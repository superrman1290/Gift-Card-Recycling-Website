package com.shouka.settlement.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.shouka.common.exception.BusinessException;
import com.shouka.common.exception.ErrorCode;
import com.shouka.common.util.Hashes;
import com.shouka.inventory.service.InventoryApplicationService;
import com.shouka.recoveryorder.domain.OrderStatus;
import com.shouka.recoveryorder.mapper.RecoveryOrderMapper;
import com.shouka.recoveryorder.mapper.RiskReviewMapper;
import com.shouka.recoveryorder.model.RecoveryOrderEntity;
import com.shouka.recoveryorder.model.RiskReviewEntity;
import com.shouka.recoveryorder.service.RecoveryOrderStatusService;
import com.shouka.settlement.domain.PaymentStatus;
import com.shouka.settlement.domain.ReconciliationStatus;
import com.shouka.settlement.domain.SettlementStatus;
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
import com.shouka.settlement.service.PaymentProvider.PaymentProviderRequest;
import com.shouka.settlement.service.PaymentProvider.PaymentProviderResult;
import com.shouka.user.mapper.PaymentAccountMapper;
import com.shouka.user.model.PaymentAccountEntity;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SettlementTransactionService {
    private static final String PAYMENT_PROVIDER = "MOCK";
    private static final ZoneOffset BUSINESS_ZONE_OFFSET = ZoneOffset.ofHours(8);
    private static final DateTimeFormatter NUMBER_TIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final Set<String> APPROVED_RISK_STATUSES = Set.of("AUTO_APPROVED", "APPROVED");

    private final SettlementOrderMapper settlementMapper;
    private final SettlementStatusHistoryMapper settlementHistoryMapper;
    private final PaymentRequestMapper paymentMapper;
    private final PaymentStatusHistoryMapper paymentHistoryMapper;
    private final FinancialTransactionMapper financialMapper;
    private final ReconciliationRecordMapper reconciliationMapper;
    private final RecoveryOrderMapper orderMapper;
    private final RiskReviewMapper riskReviewMapper;
    private final PaymentAccountMapper paymentAccountMapper;
    private final RecoveryOrderStatusService orderStatusService;
    private final InventoryApplicationService inventoryService;
    private final Clock clock;

    public SettlementTransactionService(
            SettlementOrderMapper settlementMapper,
            SettlementStatusHistoryMapper settlementHistoryMapper,
            PaymentRequestMapper paymentMapper,
            PaymentStatusHistoryMapper paymentHistoryMapper,
            FinancialTransactionMapper financialMapper,
            ReconciliationRecordMapper reconciliationMapper,
            RecoveryOrderMapper orderMapper,
            RiskReviewMapper riskReviewMapper,
            PaymentAccountMapper paymentAccountMapper,
            RecoveryOrderStatusService orderStatusService,
            InventoryApplicationService inventoryService,
            Clock clock) {
        this.settlementMapper = settlementMapper;
        this.settlementHistoryMapper = settlementHistoryMapper;
        this.paymentMapper = paymentMapper;
        this.paymentHistoryMapper = paymentHistoryMapper;
        this.financialMapper = financialMapper;
        this.reconciliationMapper = reconciliationMapper;
        this.orderMapper = orderMapper;
        this.riskReviewMapper = riskReviewMapper;
        this.paymentAccountMapper = paymentAccountMapper;
        this.orderStatusService = orderStatusService;
        this.inventoryService = inventoryService;
        this.clock = clock;
    }

    /** Creates one settlement for a verified and risk-approved order. */
    @Transactional
    public Long createSettlement(Long orderId, Long operatorId) {
        RecoveryOrderEntity order = orderMapper.selectByIdForUpdate(orderId);
        if (order == null) {
            throw new BusinessException(ErrorCode.ORDER_NOT_FOUND);
        }
        SettlementOrderEntity existing = settlementMapper.selectOne(
                new LambdaQueryWrapper<SettlementOrderEntity>()
                        .eq(SettlementOrderEntity::getOrderId, orderId));
        if (existing != null) {
            return existing.getId();
        }
        if (!OrderStatus.VERIFIED.name().equals(order.getStatus())) {
            throw new BusinessException(ErrorCode.SETTLEMENT_STATUS_CONFLICT);
        }
        RiskReviewEntity riskReview = riskReviewMapper.selectOne(
                new LambdaQueryWrapper<RiskReviewEntity>()
                        .eq(RiskReviewEntity::getOrderId, orderId));
        if (riskReview == null || !APPROVED_RISK_STATUSES.contains(riskReview.getStatus())) {
            throw new BusinessException(ErrorCode.SETTLEMENT_STATUS_CONFLICT);
        }
        PaymentAccountEntity paymentAccount =
                paymentAccountMapper.selectByIdIncludingDeleted(order.getPaymentAccountId());
        if (paymentAccount == null) {
            throw new BusinessException(ErrorCode.PAYMENT_ACCOUNT_NOT_FOUND);
        }
        LocalDateTime now = now();
        SettlementOrderEntity settlement = new SettlementOrderEntity();
        settlement.setSettlementNo(newBusinessNo("ST", now));
        settlement.setOrderId(orderId);
        settlement.setUserId(order.getUserId());
        settlement.setPaymentAccountId(order.getPaymentAccountId());
        settlement.setPaymentAccountType(paymentAccount.getAccountType());
        settlement.setPaymentAccountMasked(paymentAccount.getAccountNoMasked());
        settlement.setAmount(order.getEstimatedAmount());
        settlement.setStatus(SettlementStatus.PENDING.name());
        settlement.setUpdatedAt(now);
        settlementMapper.insert(settlement);
        insertSettlementHistory(settlement.getId(), null, SettlementStatus.PENDING,
                "SETTLEMENT_CREATED", "ADMIN", operatorId, "为已验卡订单创建结算单", now);
        orderStatusService.transition(orderId, OrderStatus.SETTLING,
                "ADMIN", operatorId, "SETTLEMENT_CREATED", "订单进入结算处理");
        return settlement.getId();
    }

    /** Prepares or resumes one idempotent payment without calling the provider in a transaction. */
    @Transactional
    public PaymentPreparation preparePayment(
            Long settlementId, String idempotencyKey, Long operatorId) {
        SettlementOrderEntity settlement = requireSettlementForUpdate(settlementId);
        String requestHash = paymentRequestHash(settlement);

        PaymentRequestEntity existing = paymentMapper.selectOne(
                new LambdaQueryWrapper<PaymentRequestEntity>()
                        .eq(PaymentRequestEntity::getSettlementId, settlementId)
                        .eq(PaymentRequestEntity::getIdempotencyKey, idempotencyKey));
        if (existing != null) {
            if (!requestHash.equals(existing.getRequestHash())) {
                throw new BusinessException(ErrorCode.PAYMENT_IDEMPOTENCY_CONFLICT);
            }
            return preparation(existing, settlement,
                    PaymentStatus.PROCESSING.name().equals(existing.getStatus()));
        }

        PaymentRequestEntity succeeded = paymentMapper.selectOne(
                new LambdaQueryWrapper<PaymentRequestEntity>()
                        .eq(PaymentRequestEntity::getSettlementId, settlementId)
                        .eq(PaymentRequestEntity::getStatus, PaymentStatus.SUCCEEDED.name())
                        .last("LIMIT 1"));
        if (succeeded != null) {
            return preparation(succeeded, settlement, false);
        }
        if (SettlementStatus.PROCESSING.name().equals(settlement.getStatus())
                || SettlementStatus.SUCCEEDED.name().equals(settlement.getStatus())) {
            throw new BusinessException(ErrorCode.SETTLEMENT_STATUS_CONFLICT);
        }

        RecoveryOrderEntity order = orderMapper.selectByIdForUpdate(settlement.getOrderId());
        if (order == null) {
            throw new BusinessException(ErrorCode.ORDER_NOT_FOUND);
        }
        if (OrderStatus.PAYMENT_FAILED.name().equals(order.getStatus())) {
            orderStatusService.transition(order.getId(), OrderStatus.SETTLING,
                    "ADMIN", operatorId, "PAYMENT_RETRY_STARTED", "重新发起支付");
        } else if (!OrderStatus.SETTLING.name().equals(order.getStatus())) {
            throw new BusinessException(ErrorCode.SETTLEMENT_STATUS_CONFLICT);
        }

        LocalDateTime now = now();
        PaymentRequestEntity payment = new PaymentRequestEntity();
        payment.setPaymentNo(newBusinessNo("PY", now));
        payment.setSettlementId(settlementId);
        payment.setOrderId(settlement.getOrderId());
        payment.setUserId(settlement.getUserId());
        payment.setIdempotencyKey(idempotencyKey);
        payment.setRequestHash(requestHash);
        payment.setAmount(settlement.getAmount());
        payment.setProvider(PAYMENT_PROVIDER);
        payment.setStatus(PaymentStatus.PROCESSING.name());
        payment.setRequestedAt(now);
        payment.setUpdatedAt(now);
        paymentMapper.insert(payment);
        insertPaymentHistory(payment.getId(), null, PaymentStatus.PROCESSING,
                null, null, "模拟支付请求已创建", now);
        transitionSettlement(settlement, SettlementStatus.PROCESSING,
                "PAYMENT_REQUESTED", "ADMIN", operatorId, "等待模拟支付结果", now);
        return preparation(payment, settlement, true);
    }

    /** Finalizes provider output, financial records, reconciliation and inventory atomically. */
    @Transactional
    public void completePayment(
            Long paymentRequestId, PaymentProviderResult result, Long operatorId) {
        PaymentRequestEntity payment = paymentMapper.selectByIdForUpdate(paymentRequestId);
        if (payment == null) {
            throw new BusinessException(ErrorCode.PAYMENT_REQUEST_NOT_FOUND);
        }
        if (!PaymentStatus.PROCESSING.name().equals(payment.getStatus())) {
            return;
        }
        SettlementOrderEntity settlement = requireSettlementForUpdate(payment.getSettlementId());
        LocalDateTime now = now();
        if (result.successful()) {
            completeSuccessfulPayment(payment, settlement, result, operatorId, now);
        } else {
            completeFailedPayment(payment, settlement, result, operatorId, now);
        }
    }

    private void completeSuccessfulPayment(
            PaymentRequestEntity payment,
            SettlementOrderEntity settlement,
            PaymentProviderResult result,
            Long operatorId,
            LocalDateTime now) {
        payment.setStatus(PaymentStatus.SUCCEEDED.name());
        payment.setProviderStatus(result.providerStatus());
        payment.setProviderTransactionNo(result.providerTransactionNo());
        payment.setFailureCode(null);
        payment.setFailureReason(null);
        payment.setCompletedAt(now);
        payment.setUpdatedAt(now);
        paymentMapper.updateById(payment);
        insertPaymentHistory(payment.getId(), PaymentStatus.PROCESSING, PaymentStatus.SUCCEEDED,
                result.providerStatus(), null, "模拟支付成功", now);

        settlement.setPaidAt(now);
        settlement.setFailureCode(null);
        settlement.setFailureReason(null);
        transitionSettlement(settlement, SettlementStatus.SUCCEEDED,
                "PAYMENT_SUCCEEDED", "SYSTEM", operatorId, "模拟支付成功", now);
        orderStatusService.transition(settlement.getOrderId(), OrderStatus.PAID,
                "SYSTEM", operatorId, "PAYMENT_SUCCEEDED", "结算款已支付");
        insertFinancialTransaction(settlement, payment, result, now);
        insertReconciliation(settlement, payment, result, now);
        inventoryService.stockPaidOrder(settlement.getOrderId(), settlement.getAmount());
    }

    private void completeFailedPayment(
            PaymentRequestEntity payment,
            SettlementOrderEntity settlement,
            PaymentProviderResult result,
            Long operatorId,
            LocalDateTime now) {
        payment.setStatus(PaymentStatus.FAILED.name());
        payment.setProviderStatus(result.providerStatus());
        payment.setFailureCode(result.failureCode());
        payment.setFailureReason(result.failureReason());
        payment.setCompletedAt(now);
        payment.setUpdatedAt(now);
        paymentMapper.updateById(payment);
        insertPaymentHistory(payment.getId(), PaymentStatus.PROCESSING, PaymentStatus.FAILED,
                result.providerStatus(), result.failureCode(), result.failureReason(), now);

        settlement.setFailureCode(result.failureCode());
        settlement.setFailureReason(result.failureReason());
        transitionSettlement(settlement, SettlementStatus.FAILED,
                "PAYMENT_FAILED", "SYSTEM", operatorId, result.failureReason(), now);
        orderStatusService.transition(settlement.getOrderId(), OrderStatus.PAYMENT_FAILED,
                "SYSTEM", operatorId, "PAYMENT_FAILED", result.failureReason());
    }

    private void insertFinancialTransaction(
            SettlementOrderEntity settlement,
            PaymentRequestEntity payment,
            PaymentProviderResult result,
            LocalDateTime now) {
        long existing = financialMapper.selectCount(
                new LambdaQueryWrapper<FinancialTransactionEntity>()
                        .eq(FinancialTransactionEntity::getPaymentRequestId, payment.getId()));
        if (existing > 0) {
            return;
        }
        FinancialTransactionEntity transaction = new FinancialTransactionEntity();
        transaction.setTransactionNo(newBusinessNo("FT", now));
        transaction.setSettlementId(settlement.getId());
        transaction.setPaymentRequestId(payment.getId());
        transaction.setOrderId(settlement.getOrderId());
        transaction.setUserId(settlement.getUserId());
        transaction.setTransactionType("RECOVERY_PAYOUT");
        transaction.setDirection("OUTFLOW");
        transaction.setAmount(settlement.getAmount());
        transaction.setStatus("POSTED");
        transaction.setProviderTransactionNo(result.providerTransactionNo());
        transaction.setOccurredAt(now);
        transaction.setCreatedAt(now);
        financialMapper.insert(transaction);
    }

    private void insertReconciliation(
            SettlementOrderEntity settlement,
            PaymentRequestEntity payment,
            PaymentProviderResult result,
            LocalDateTime now) {
        long existing = reconciliationMapper.selectCount(
                new LambdaQueryWrapper<ReconciliationRecordEntity>()
                        .eq(ReconciliationRecordEntity::getSettlementId, settlement.getId()));
        if (existing > 0) {
            return;
        }
        BigDecimal actualAmount = result.actualAmount() == null
                ? BigDecimal.ZERO.setScale(2) : result.actualAmount();
        BigDecimal difference = actualAmount.subtract(settlement.getAmount());
        ReconciliationStatus status = difference.compareTo(BigDecimal.ZERO) == 0
                ? ReconciliationStatus.MATCHED : ReconciliationStatus.MISMATCH;
        ReconciliationRecordEntity reconciliation = new ReconciliationRecordEntity();
        reconciliation.setReconciliationNo(newBusinessNo("RC", now));
        reconciliation.setSettlementId(settlement.getId());
        reconciliation.setPaymentRequestId(payment.getId());
        reconciliation.setExpectedAmount(settlement.getAmount());
        reconciliation.setActualAmount(actualAmount);
        reconciliation.setDifferenceAmount(difference);
        reconciliation.setStatus(status.name());
        reconciliation.setCheckedAt(now);
        reconciliation.setRemark(status == ReconciliationStatus.MATCHED
                ? "支付金额与订单结算金额一致"
                : "支付金额与订单结算金额不一致");
        reconciliation.setCreatedAt(now);
        reconciliationMapper.insert(reconciliation);
    }

    private PaymentPreparation preparation(
            PaymentRequestEntity payment,
            SettlementOrderEntity settlement,
            boolean invokeProvider) {
        PaymentProviderRequest providerRequest = invokeProvider
                ? new PaymentProviderRequest(
                        payment.getPaymentNo(), settlement.getSettlementNo(),
                        payment.getAmount(), settlement.getPaymentAccountType(),
                        payment.getIdempotencyKey())
                : null;
        return new PaymentPreparation(payment.getId(), invokeProvider, providerRequest);
    }

    private SettlementOrderEntity requireSettlementForUpdate(Long settlementId) {
        SettlementOrderEntity settlement = settlementMapper.selectByIdForUpdate(settlementId);
        if (settlement == null) {
            throw new BusinessException(ErrorCode.SETTLEMENT_NOT_FOUND);
        }
        return settlement;
    }

    private void transitionSettlement(
            SettlementOrderEntity settlement,
            SettlementStatus target,
            String operationType,
            String operatorType,
            Long operatorId,
            String remark,
            LocalDateTime now) {
        SettlementStatus current = SettlementStatus.valueOf(settlement.getStatus());
        if (current == target) {
            return;
        }
        settlement.setStatus(target.name());
        settlement.setUpdatedAt(now);
        settlementMapper.updateById(settlement);
        insertSettlementHistory(settlement.getId(), current, target,
                operationType, operatorType, operatorId, remark, now);
    }

    private void insertSettlementHistory(
            Long settlementId,
            SettlementStatus oldStatus,
            SettlementStatus newStatus,
            String operationType,
            String operatorType,
            Long operatorId,
            String remark,
            LocalDateTime now) {
        SettlementStatusHistoryEntity history = new SettlementStatusHistoryEntity();
        history.setSettlementId(settlementId);
        history.setOldStatus(oldStatus == null ? null : oldStatus.name());
        history.setNewStatus(newStatus.name());
        history.setOperationType(operationType);
        history.setOperatorType(operatorType);
        history.setOperatorId(operatorId);
        history.setRemark(remark);
        history.setCreatedAt(now);
        settlementHistoryMapper.insert(history);
    }

    private void insertPaymentHistory(
            Long paymentRequestId,
            PaymentStatus oldStatus,
            PaymentStatus newStatus,
            String providerStatus,
            String failureCode,
            String remark,
            LocalDateTime now) {
        PaymentStatusHistoryEntity history = new PaymentStatusHistoryEntity();
        history.setPaymentRequestId(paymentRequestId);
        history.setOldStatus(oldStatus == null ? null : oldStatus.name());
        history.setNewStatus(newStatus.name());
        history.setProviderStatus(providerStatus);
        history.setFailureCode(failureCode);
        history.setRemark(remark);
        history.setCreatedAt(now);
        paymentHistoryMapper.insert(history);
    }

    private String paymentRequestHash(SettlementOrderEntity settlement) {
        return Hashes.sha256(settlement.getId() + "|"
                + settlement.getAmount().toPlainString() + "|" + PAYMENT_PROVIDER);
    }

    private String newBusinessNo(String prefix, LocalDateTime now) {
        return prefix + NUMBER_TIME_FORMAT.format(now)
                + UUID.randomUUID().toString().replace("-", "")
                        .substring(0, 12).toUpperCase(Locale.ROOT);
    }

    private LocalDateTime now() {
        return LocalDateTime.ofInstant(clock.instant(), BUSINESS_ZONE_OFFSET);
    }

    public record PaymentPreparation(
            Long paymentRequestId,
            boolean invokeProvider,
            PaymentProviderRequest providerRequest) {
    }
}

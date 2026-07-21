package com.shouka.settlement.service;

import com.shouka.common.response.PageResponse;
import com.shouka.settlement.dto.SettlementDtos.ReconciliationResponse;
import com.shouka.settlement.dto.SettlementDtos.SettlementDetailResponse;
import com.shouka.settlement.dto.SettlementDtos.SettlementListItemResponse;
import com.shouka.settlement.service.PaymentProvider.PaymentProviderResult;
import com.shouka.settlement.service.SettlementTransactionService.PaymentPreparation;
import org.springframework.stereotype.Service;

@Service
public class SettlementApplicationService {
    private final SettlementTransactionService transactionService;
    private final SettlementReadService readService;
    private final PaymentProvider paymentProvider;

    public SettlementApplicationService(
            SettlementTransactionService transactionService,
            SettlementReadService readService,
            PaymentProvider paymentProvider) {
        this.transactionService = transactionService;
        this.readService = readService;
        this.paymentProvider = paymentProvider;
    }

    /** Creates or returns the unique settlement for an eligible order. */
    public SettlementDetailResponse createSettlement(Long orderId, Long operatorId) {
        Long settlementId = transactionService.createSettlement(orderId, operatorId);
        return readService.get(settlementId);
    }

    /** Executes an idempotent mock payment outside the database transaction. */
    public SettlementDetailResponse pay(
            Long settlementId, String idempotencyKey, Long operatorId) {
        PaymentPreparation preparation = transactionService.preparePayment(
                settlementId, idempotencyKey, operatorId);
        if (preparation.invokeProvider()) {
            PaymentProviderResult result;
            try {
                result = paymentProvider.pay(preparation.providerRequest());
            } catch (RuntimeException exception) {
                result = new PaymentProviderResult(
                        false, "SYSTEM_ERROR", null, null,
                        exception.getClass().getSimpleName(), "模拟支付调用异常");
            }
            transactionService.completePayment(
                    preparation.paymentRequestId(), result, operatorId);
        }
        return readService.get(settlementId);
    }

    /** Lists settlement records for administrative operations. */
    public PageResponse<SettlementListItemResponse> list(
            String status, Long orderId, Long userId, long page, long pageSize) {
        return readService.list(status, orderId, userId, page, pageSize);
    }

    /** Returns one administrative settlement detail. */
    public SettlementDetailResponse get(Long settlementId) {
        return readService.get(settlementId);
    }

    /** Returns the settlement result for one owned order. */
    public SettlementDetailResponse getForUser(Long userId, Long orderId) {
        return readService.getForUser(userId, orderId);
    }

    /** Lists automatic reconciliation outcomes. */
    public PageResponse<ReconciliationResponse> listReconciliations(
            String status, long page, long pageSize) {
        return readService.listReconciliations(status, page, pageSize);
    }
}

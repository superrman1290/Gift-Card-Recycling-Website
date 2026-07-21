package com.shouka.recoveryorder.service;

import com.shouka.common.response.PageResponse;
import com.shouka.recoveryorder.dto.RecoveryOrderDtos.CreateOrderRequest;
import com.shouka.recoveryorder.dto.RecoveryOrderDtos.OrderDetailResponse;
import com.shouka.recoveryorder.dto.RecoveryOrderDtos.OrderListItemResponse;
import com.shouka.recoveryorder.dto.RecoveryOrderDtos.OrderQuery;
import com.shouka.recoveryorder.service.RecoveryOrderTransactionService.CreationOutcome;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

@Service
public class RecoveryOrderApplicationService {

    private final RecoveryOrderTransactionService transactionService;
    private final RecoveryOrderReadService readService;
    private final VerificationTaskDispatchService dispatchService;

    public RecoveryOrderApplicationService(
            RecoveryOrderTransactionService transactionService,
            RecoveryOrderReadService readService,
            VerificationTaskDispatchService dispatchService) {
        this.transactionService = transactionService;
        this.readService = readService;
        this.dispatchService = dispatchService;
    }

    /** Creates or replays an idempotent order, then dispatches any persisted pending tasks. */
    public OrderDetailResponse create(
            Long userId, CreateOrderRequest request, OrderSubmissionContext context) {
        CreationOutcome outcome;
        try {
            outcome = transactionService.create(userId, request, context);
        } catch (DuplicateKeyException exception) {
            outcome = transactionService.resolveAfterConflict(userId, request);
        }
        dispatchService.dispatchPending(outcome.orderId());
        return readService.getForUser(userId, outcome.orderId());
    }

    public record OrderSubmissionContext(String ipAddress, String deviceFingerprint) {
    }

    /** Lists the current user's orders with pagination and an optional status filter. */
    public PageResponse<OrderListItemResponse> listForUser(
            Long userId, String status, long page, long pageSize) {
        return readService.listForUser(userId, status, page, pageSize);
    }

    /** Returns an owned order detail with masked cards and status history. */
    public OrderDetailResponse getForUser(Long userId, Long orderId) {
        return readService.getForUser(userId, orderId);
    }

    /** Lists platform orders for authorized operations staff. */
    public PageResponse<OrderListItemResponse> listForAdmin(OrderQuery query) {
        return readService.listForAdmin(query);
    }

    /** Returns an administrative order detail while retaining the same masking policy. */
    public OrderDetailResponse getForAdmin(Long orderId) {
        return readService.getForAdmin(orderId);
    }
}

package com.shouka.recoveryorder.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.shouka.cardcatalog.mapper.CardProductMapper;
import com.shouka.cardcatalog.model.CardProductEntity;
import com.shouka.common.exception.BusinessException;
import com.shouka.common.exception.ErrorCode;
import com.shouka.common.response.PageResponse;
import com.shouka.recoveryorder.domain.OrderStatus;
import com.shouka.recoveryorder.dto.RecoveryOrderDtos.OrderCardResponse;
import com.shouka.recoveryorder.dto.RecoveryOrderDtos.OrderDetailResponse;
import com.shouka.recoveryorder.dto.RecoveryOrderDtos.OrderListItemResponse;
import com.shouka.recoveryorder.dto.RecoveryOrderDtos.OrderQuery;
import com.shouka.recoveryorder.dto.RecoveryOrderDtos.OrderStatusHistoryResponse;
import com.shouka.recoveryorder.mapper.CardVerifyTaskMapper;
import com.shouka.recoveryorder.mapper.OrderStatusHistoryMapper;
import com.shouka.recoveryorder.mapper.RecoveryOrderCardMapper;
import com.shouka.recoveryorder.mapper.RecoveryOrderMapper;
import com.shouka.recoveryorder.model.CardVerifyTaskEntity;
import com.shouka.recoveryorder.model.OrderStatusHistoryEntity;
import com.shouka.recoveryorder.model.RecoveryOrderCardEntity;
import com.shouka.recoveryorder.model.RecoveryOrderEntity;
import com.shouka.user.mapper.PaymentAccountMapper;
import com.shouka.user.model.PaymentAccountEntity;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
public class RecoveryOrderReadService {

    private static final String MASKED_PASSWORD = "**** **** **** ****";

    private final RecoveryOrderMapper orderMapper;
    private final RecoveryOrderCardMapper cardMapper;
    private final OrderStatusHistoryMapper historyMapper;
    private final CardVerifyTaskMapper taskMapper;
    private final CardProductMapper productMapper;
    private final PaymentAccountMapper paymentAccountMapper;

    public RecoveryOrderReadService(
            RecoveryOrderMapper orderMapper,
            RecoveryOrderCardMapper cardMapper,
            OrderStatusHistoryMapper historyMapper,
            CardVerifyTaskMapper taskMapper,
            CardProductMapper productMapper,
            PaymentAccountMapper paymentAccountMapper) {
        this.orderMapper = orderMapper;
        this.cardMapper = cardMapper;
        this.historyMapper = historyMapper;
        this.taskMapper = taskMapper;
        this.productMapper = productMapper;
        this.paymentAccountMapper = paymentAccountMapper;
    }

    /** Returns one page of the current user's orders with no card secrets. */
    public PageResponse<OrderListItemResponse> listForUser(Long userId, String status, long page, long pageSize) {
        return list(new OrderQuery(status, null, userId, page, pageSize), true);
    }

    /** Returns one page of platform orders using optional administrative filters. */
    public PageResponse<OrderListItemResponse> listForAdmin(OrderQuery query) {
        return list(query, false);
    }

    /** Returns an owned order with masked cards and immutable status history. */
    public OrderDetailResponse getForUser(Long userId, Long orderId) {
        RecoveryOrderEntity order = orderMapper.selectOne(new LambdaQueryWrapper<RecoveryOrderEntity>()
                .eq(RecoveryOrderEntity::getId, orderId)
                .eq(RecoveryOrderEntity::getUserId, userId));
        if (order == null) {
            throw new BusinessException(ErrorCode.ORDER_NOT_FOUND);
        }
        return toDetail(order);
    }

    /** Returns any platform order to an authorized administrator without exposing full card data. */
    public OrderDetailResponse getForAdmin(Long orderId) {
        RecoveryOrderEntity order = orderMapper.selectById(orderId);
        if (order == null) {
            throw new BusinessException(ErrorCode.ORDER_NOT_FOUND);
        }
        return toDetail(order);
    }

    private PageResponse<OrderListItemResponse> list(OrderQuery query, boolean forceUserFilter) {
        validateStatus(query.status());
        Page<RecoveryOrderEntity> result = orderMapper.selectPage(
                Page.of(query.page(), query.pageSize()),
                new LambdaQueryWrapper<RecoveryOrderEntity>()
                        .eq(query.status() != null && !query.status().isBlank(),
                                RecoveryOrderEntity::getStatus, query.status())
                        .eq(query.productId() != null, RecoveryOrderEntity::getProductId, query.productId())
                        .eq(forceUserFilter || query.userId() != null,
                                RecoveryOrderEntity::getUserId, query.userId())
                        .orderByDesc(RecoveryOrderEntity::getSubmittedAt)
                        .orderByDesc(RecoveryOrderEntity::getId));
        return new PageResponse<>(
                result.getRecords().stream().map(this::toListItem).toList(),
                result.getCurrent(),
                result.getSize(),
                result.getTotal());
    }

    private OrderListItemResponse toListItem(RecoveryOrderEntity order) {
        CardProductEntity product = requireProduct(order.getProductId());
        return new OrderListItemResponse(
                order.getId(),
                order.getOrderNo(),
                order.getUserId(),
                order.getQuoteId(),
                product.getId(),
                product.getCode(),
                product.getName(),
                product.getImageUrl(),
                order.getFaceValue(),
                order.getQuantity(),
                order.getTotalFaceValue(),
                order.getRecoveryRate(),
                order.getEstimatedAmount(),
                order.getSourceType(),
                order.getStatus(),
                order.getSubmittedAt());
    }

    private OrderDetailResponse toDetail(RecoveryOrderEntity order) {
        CardProductEntity product = requireProduct(order.getProductId());
        PaymentAccountEntity payment = paymentAccountMapper.selectById(order.getPaymentAccountId());
        List<RecoveryOrderCardEntity> cards = cardMapper.selectList(
                new LambdaQueryWrapper<RecoveryOrderCardEntity>()
                        .eq(RecoveryOrderCardEntity::getOrderId, order.getId())
                        .orderByAsc(RecoveryOrderCardEntity::getId));
        List<CardVerifyTaskEntity> tasks = taskMapper.selectList(
                new LambdaQueryWrapper<CardVerifyTaskEntity>()
                        .eq(CardVerifyTaskEntity::getOrderId, order.getId()));
        Map<Long, CardVerifyTaskEntity> taskByCard = tasks.stream().collect(Collectors.toMap(
                CardVerifyTaskEntity::getOrderCardId,
                Function.identity()));
        List<OrderCardResponse> cardResponses = cards.stream().map(card -> {
            CardVerifyTaskEntity task = taskByCard.get(card.getId());
            return new OrderCardResponse(
                    card.getId(),
                    card.getCardNoMasked(),
                    MASKED_PASSWORD,
                    card.getFaceValue(),
                    card.getStatus(),
                    task == null ? "NOT_CREATED" : task.getStatus(),
                    card.getCreatedAt());
        }).toList();
        List<OrderStatusHistoryResponse> history = historyMapper.selectList(
                        new LambdaQueryWrapper<OrderStatusHistoryEntity>()
                                .eq(OrderStatusHistoryEntity::getOrderId, order.getId())
                                .orderByAsc(OrderStatusHistoryEntity::getCreatedAt)
                                .orderByAsc(OrderStatusHistoryEntity::getId))
                .stream()
                .map(item -> new OrderStatusHistoryResponse(
                        item.getId(), item.getOldStatus(), item.getNewStatus(), item.getOperationType(),
                        item.getOperatorType(), item.getOperatorId(), item.getRemark(),
                        item.getRequestId(), item.getCreatedAt()))
                .toList();
        return new OrderDetailResponse(
                order.getId(),
                order.getOrderNo(),
                order.getUserId(),
                order.getQuoteId(),
                product.getId(),
                product.getCode(),
                product.getName(),
                product.getImageUrl(),
                order.getFaceValue(),
                order.getQuantity(),
                order.getTotalFaceValue(),
                order.getRecoveryRate(),
                order.getEstimatedAmount(),
                order.getPaymentAccountId(),
                payment == null ? null : payment.getAccountType(),
                payment == null ? null : payment.getAccountNoMasked(),
                order.getSourceType(),
                order.getSourceDescription(),
                order.getStatus(),
                order.getSubmittedAt(),
                cardResponses,
                history);
    }

    private CardProductEntity requireProduct(Long productId) {
        CardProductEntity product = productMapper.selectById(productId);
        if (product == null) {
            throw new BusinessException(ErrorCode.CARD_PRODUCT_NOT_FOUND);
        }
        return product;
    }

    private void validateStatus(String status) {
        if (status == null || status.isBlank()) {
            return;
        }
        try {
            OrderStatus.valueOf(status);
        } catch (IllegalArgumentException exception) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "订单状态不正确");
        }
    }
}

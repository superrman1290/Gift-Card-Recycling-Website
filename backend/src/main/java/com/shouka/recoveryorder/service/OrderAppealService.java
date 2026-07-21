package com.shouka.recoveryorder.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.shouka.common.exception.BusinessException;
import com.shouka.common.exception.ErrorCode;
import com.shouka.common.response.PageResponse;
import com.shouka.recoveryorder.domain.OrderStatus;
import com.shouka.recoveryorder.dto.RiskDtos.AppealRequest;
import com.shouka.recoveryorder.dto.RiskDtos.AppealResponse;
import com.shouka.recoveryorder.dto.RiskDtos.AppealReviewRequest;
import com.shouka.recoveryorder.mapper.OrderAppealMapper;
import com.shouka.recoveryorder.mapper.RecoveryOrderMapper;
import com.shouka.recoveryorder.mapper.RiskReviewMapper;
import com.shouka.recoveryorder.model.OrderAppealEntity;
import com.shouka.recoveryorder.model.RecoveryOrderEntity;
import com.shouka.recoveryorder.model.RiskReviewEntity;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderAppealService {
    private static final ZoneOffset BUSINESS_ZONE_OFFSET = ZoneOffset.ofHours(8);

    private final OrderAppealMapper appealMapper;
    private final RecoveryOrderMapper orderMapper;
    private final RiskReviewMapper riskReviewMapper;
    private final RecoveryOrderStatusService statusService;
    private final Clock clock;

    public OrderAppealService(
            OrderAppealMapper appealMapper,
            RecoveryOrderMapper orderMapper,
            RiskReviewMapper riskReviewMapper,
            RecoveryOrderStatusService statusService,
            Clock clock) {
        this.appealMapper = appealMapper;
        this.orderMapper = orderMapper;
        this.riskReviewMapper = riskReviewMapper;
        this.statusService = statusService;
        this.clock = clock;
    }

    /** Atomically creates one appeal and moves the owned frozen order to appealing. */
    @Transactional
    public AppealResponse submit(Long userId, Long orderId, AppealRequest request) {
        RecoveryOrderEntity order = orderMapper.selectByIdForUpdate(orderId);
        if (order == null || !userId.equals(order.getUserId())) {
            throw new BusinessException(ErrorCode.ORDER_NOT_FOUND);
        }
        if (!OrderStatus.FROZEN.name().equals(order.getStatus())) {
            throw new BusinessException(ErrorCode.APPEAL_STATUS_CONFLICT);
        }
        long pending = appealMapper.selectCount(new LambdaQueryWrapper<OrderAppealEntity>()
                .eq(OrderAppealEntity::getOrderId, orderId)
                .eq(OrderAppealEntity::getStatus, "PENDING"));
        if (pending > 0) {
            throw new BusinessException(ErrorCode.APPEAL_STATUS_CONFLICT);
        }
        LocalDateTime now = now();
        OrderAppealEntity appeal = new OrderAppealEntity();
        appeal.setOrderId(orderId);
        appeal.setUserId(userId);
        appeal.setReason(request.reason().trim());
        appeal.setStatus("PENDING");
        appeal.setCreatedAt(now);
        appeal.setUpdatedAt(now);
        appealMapper.insert(appeal);
        statusService.transition(orderId, OrderStatus.APPEALING,
                "USER", userId, "ORDER_APPEAL_SUBMITTED", "用户提交冻结订单申诉");
        return toResponse(appeal);
    }

    public AppealResponse getForUser(Long userId, Long orderId) {
        OrderAppealEntity appeal = appealMapper.selectOne(new LambdaQueryWrapper<OrderAppealEntity>()
                .eq(OrderAppealEntity::getUserId, userId)
                .eq(OrderAppealEntity::getOrderId, orderId)
                .orderByDesc(OrderAppealEntity::getCreatedAt)
                .last("LIMIT 1"));
        if (appeal == null) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND);
        }
        return toResponse(appeal);
    }

    public PageResponse<AppealResponse> listForAdmin(String status, long page, long pageSize) {
        Page<OrderAppealEntity> result = appealMapper.selectPage(
                Page.of(page, pageSize),
                new LambdaQueryWrapper<OrderAppealEntity>()
                        .eq(status != null && !status.isBlank(), OrderAppealEntity::getStatus, status)
                        .orderByDesc(OrderAppealEntity::getCreatedAt));
        return new PageResponse<>(result.getRecords().stream().map(this::toResponse).toList(),
                result.getCurrent(), result.getSize(), result.getTotal());
    }

    /** Atomically records one serialized appeal decision and its order transition. */
    @Transactional
    public AppealResponse review(Long appealId, Long reviewerId, AppealReviewRequest request) {
        OrderAppealEntity appeal = appealMapper.selectByIdForUpdate(appealId);
        if (appeal == null) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND);
        }
        if (!"PENDING".equals(appeal.getStatus())) {
            throw new BusinessException(ErrorCode.APPEAL_STATUS_CONFLICT);
        }
        RecoveryOrderEntity order = orderMapper.selectById(appeal.getOrderId());
        if (order == null || !OrderStatus.APPEALING.name().equals(order.getStatus())) {
            throw new BusinessException(ErrorCode.ORDER_STATUS_CONFLICT);
        }
        LocalDateTime now = now();
        appeal.setStatus("RESOLVED");
        appeal.setResult(request.result());
        appeal.setReviewerId(reviewerId);
        appeal.setReviewedAt(now);
        appeal.setRemark(trimToNull(request.remark()));
        appeal.setUpdatedAt(now);
        appealMapper.updateById(appeal);

        switch (request.result()) {
            case "APPROVED" -> reopenRiskReview(appeal, reviewerId, request.remark());
            case "REJECTED" -> statusService.transition(appeal.getOrderId(), OrderStatus.REJECTED,
                    "ADMIN", reviewerId, "ORDER_APPEAL_REJECTED", defaultRemark(request.remark(), "订单申诉未通过"));
            case "CLOSED" -> statusService.transition(appeal.getOrderId(), OrderStatus.CLOSED,
                    "ADMIN", reviewerId, "ORDER_APPEAL_CLOSED", defaultRemark(request.remark(), "订单申诉关闭"));
            default -> throw new BusinessException(ErrorCode.BAD_REQUEST);
        }
        return toResponse(appeal);
    }

    private void reopenRiskReview(OrderAppealEntity appeal, Long reviewerId, String remark) {
        RiskReviewEntity review = riskReviewMapper.selectOne(new LambdaQueryWrapper<RiskReviewEntity>()
                .eq(RiskReviewEntity::getOrderId, appeal.getOrderId()));
        if (review == null) {
            throw new BusinessException(ErrorCode.RISK_REVIEW_CONFLICT);
        }
        review.setStatus("PENDING");
        review.setDecision(null);
        review.setReviewerId(null);
        review.setReviewedAt(null);
        review.setRemark("申诉通过，重新进入人工风控审核");
        review.setUpdatedAt(now());
        riskReviewMapper.updateById(review);
        statusService.transition(appeal.getOrderId(), OrderStatus.RISK_REVIEWING,
                "ADMIN", reviewerId, "ORDER_APPEAL_APPROVED", defaultRemark(remark, "申诉通过，重新审核"));
    }

    private AppealResponse toResponse(OrderAppealEntity appeal) {
        return new AppealResponse(
                appeal.getId(), appeal.getOrderId(), appeal.getUserId(), appeal.getReason(),
                appeal.getStatus(), appeal.getReviewerId(), appeal.getReviewedAt(),
                appeal.getResult(), appeal.getRemark(), appeal.getCreatedAt());
    }

    private String defaultRemark(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value.trim();
    }

    private String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private LocalDateTime now() {
        return LocalDateTime.ofInstant(clock.instant(), BUSINESS_ZONE_OFFSET);
    }
}

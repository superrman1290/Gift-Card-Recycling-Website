package com.shouka.recoveryorder.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.shouka.cardcatalog.mapper.CardProductMapper;
import com.shouka.cardcatalog.model.CardProductEntity;
import com.shouka.common.exception.BusinessException;
import com.shouka.common.exception.ErrorCode;
import com.shouka.common.response.PageResponse;
import com.shouka.recoveryorder.domain.OrderStatus;
import com.shouka.recoveryorder.dto.RiskDtos.RiskQuery;
import com.shouka.recoveryorder.dto.RiskDtos.RiskReviewRequest;
import com.shouka.recoveryorder.dto.RiskDtos.RiskReviewResponse;
import com.shouka.recoveryorder.dto.RiskDtos.RiskRuleHitResponse;
import com.shouka.recoveryorder.mapper.CardVerifyTaskMapper;
import com.shouka.recoveryorder.mapper.RecoveryOrderCardMapper;
import com.shouka.recoveryorder.mapper.RecoveryOrderMapper;
import com.shouka.recoveryorder.mapper.RiskReviewMapper;
import com.shouka.recoveryorder.mapper.RiskRuleHitMapper;
import com.shouka.recoveryorder.model.CardVerifyTaskEntity;
import com.shouka.recoveryorder.model.RecoveryOrderCardEntity;
import com.shouka.recoveryorder.model.RecoveryOrderEntity;
import com.shouka.recoveryorder.model.RiskReviewEntity;
import com.shouka.recoveryorder.model.RiskRuleHitEntity;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class RiskReviewService {
    private static final ZoneOffset BUSINESS_ZONE_OFFSET = ZoneOffset.ofHours(8);

    private final RiskReviewMapper reviewMapper;
    private final RiskRuleHitMapper hitMapper;
    private final RecoveryOrderMapper orderMapper;
    private final RecoveryOrderCardMapper cardMapper;
    private final CardVerifyTaskMapper taskMapper;
    private final CardProductMapper productMapper;
    private final RecoveryOrderStatusService statusService;
    private final VerificationTaskDispatchService dispatchService;
    private final TransactionTemplate transactionTemplate;
    private final Clock clock;

    public RiskReviewService(
            RiskReviewMapper reviewMapper,
            RiskRuleHitMapper hitMapper,
            RecoveryOrderMapper orderMapper,
            RecoveryOrderCardMapper cardMapper,
            CardVerifyTaskMapper taskMapper,
            CardProductMapper productMapper,
            RecoveryOrderStatusService statusService,
            VerificationTaskDispatchService dispatchService,
            PlatformTransactionManager transactionManager,
            Clock clock) {
        this.reviewMapper = reviewMapper;
        this.hitMapper = hitMapper;
        this.orderMapper = orderMapper;
        this.cardMapper = cardMapper;
        this.taskMapper = taskMapper;
        this.productMapper = productMapper;
        this.statusService = statusService;
        this.dispatchService = dispatchService;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
        this.clock = clock;
    }

    public PageResponse<RiskReviewResponse> list(RiskQuery query) {
        Page<RiskReviewEntity> page = reviewMapper.selectPage(
                Page.of(query.page(), query.pageSize()),
                new LambdaQueryWrapper<RiskReviewEntity>()
                        .eq(query.status() != null && !query.status().isBlank(),
                                RiskReviewEntity::getStatus, query.status())
                        .eq(query.riskLevel() != null && !query.riskLevel().isBlank(),
                                RiskReviewEntity::getRiskLevel, query.riskLevel())
                        .orderByDesc(RiskReviewEntity::getCreatedAt));
        return new PageResponse<>(
                page.getRecords().stream().map(this::toResponse).toList(),
                page.getCurrent(), page.getSize(), page.getTotal());
    }

    public RiskReviewResponse get(Long reviewId) {
        return toResponse(requireReview(reviewId));
    }

    /** Applies one serialized manual decision and publishes released tasks after commit. */
    public RiskReviewResponse review(Long reviewId, Long reviewerId, RiskReviewRequest request) {
        RiskReviewEntity review = transactionTemplate.execute(
                status -> applyDecision(reviewId, reviewerId, request));
        if (review == null) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR);
        }
        if ("APPROVED".equals(request.result())) {
            dispatchService.dispatchPending(review.getOrderId());
        }
        return toResponse(review);
    }

    private RiskReviewEntity applyDecision(
            Long reviewId, Long reviewerId, RiskReviewRequest request) {
        RiskReviewEntity review = requireReviewForUpdate(reviewId);
        RecoveryOrderEntity order = orderMapper.selectByIdForUpdate(review.getOrderId());
        if (order == null) {
            throw new BusinessException(ErrorCode.ORDER_NOT_FOUND);
        }
        if (!"PENDING".equals(review.getStatus())) {
            if ("APPROVED".equals(review.getStatus())
                    && "APPROVED".equals(request.result())
                    && OrderStatus.VERIFYING.name().equals(order.getStatus())) {
                return review;
            }
            throw new BusinessException(ErrorCode.RISK_REVIEW_CONFLICT);
        }
        if (!OrderStatus.RISK_REVIEWING.name().equals(order.getStatus())) {
            throw new BusinessException(ErrorCode.ORDER_STATUS_CONFLICT);
        }

        LocalDateTime now = now();
        review.setStatus(request.result());
        review.setDecision(request.result());
        review.setReviewerId(reviewerId);
        review.setReviewedAt(now);
        review.setRemark(trimToNull(request.remark()));
        review.setUpdatedAt(now);
        reviewMapper.updateById(review);

        switch (request.result()) {
            case "APPROVED" -> {
                statusService.transition(review.getOrderId(), OrderStatus.VERIFYING,
                        "ADMIN", reviewerId, "RISK_REVIEW_APPROVED", defaultRemark(request.remark(), "人工风控审核通过"));
                dispatchService.prepareRiskHoldRelease(review.getOrderId());
            }
            case "REJECTED" -> {
                statusService.transition(review.getOrderId(), OrderStatus.REJECTED,
                        "ADMIN", reviewerId, "RISK_REVIEW_REJECTED", defaultRemark(request.remark(), "人工风控审核拒绝"));
                stopTasks(review.getOrderId(), "RISK_REJECTED", "REJECTED");
            }
            case "FROZEN" -> {
                statusService.transition(review.getOrderId(), OrderStatus.FROZEN,
                        "ADMIN", reviewerId, "RISK_REVIEW_FROZEN", defaultRemark(request.remark(), "订单已由风控冻结"));
                stopTasks(review.getOrderId(), "RISK_HOLD", "PENDING");
            }
            default -> throw new BusinessException(ErrorCode.BAD_REQUEST);
        }
        return review;
    }

    private void stopTasks(Long orderId, String taskStatus, String cardStatus) {
        List<CardVerifyTaskEntity> tasks = taskMapper.selectList(new LambdaQueryWrapper<CardVerifyTaskEntity>()
                .eq(CardVerifyTaskEntity::getOrderId, orderId)
                .notIn(CardVerifyTaskEntity::getStatus, "SUCCEEDED", "FAILED", "DEAD"));
        for (CardVerifyTaskEntity task : tasks) {
            task.setStatus(taskStatus);
            task.setUpdatedAt(now());
            taskMapper.updateById(task);
        }
        List<RecoveryOrderCardEntity> cards = cardMapper.selectList(
                new LambdaQueryWrapper<RecoveryOrderCardEntity>()
                        .eq(RecoveryOrderCardEntity::getOrderId, orderId));
        for (RecoveryOrderCardEntity card : cards) {
            card.setStatus(cardStatus);
            card.setUpdatedAt(now());
            cardMapper.updateById(card);
        }
    }

    private RiskReviewEntity requireReview(Long reviewId) {
        RiskReviewEntity review = reviewMapper.selectById(reviewId);
        if (review == null) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND);
        }
        return review;
    }

    private RiskReviewEntity requireReviewForUpdate(Long reviewId) {
        RiskReviewEntity review = reviewMapper.selectByIdForUpdate(reviewId);
        if (review == null) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND);
        }
        return review;
    }

    private RiskReviewResponse toResponse(RiskReviewEntity review) {
        RecoveryOrderEntity order = orderMapper.selectById(review.getOrderId());
        if (order == null) {
            throw new BusinessException(ErrorCode.ORDER_NOT_FOUND);
        }
        CardProductEntity product = productMapper.selectById(order.getProductId());
        List<RiskRuleHitResponse> hits = hitMapper.selectList(
                        new LambdaQueryWrapper<RiskRuleHitEntity>()
                                .eq(RiskRuleHitEntity::getRiskReviewId, review.getId())
                                .orderByAsc(RiskRuleHitEntity::getId))
                .stream()
                .map(hit -> new RiskRuleHitResponse(
                        hit.getId(), hit.getRuleCode(), hit.getRiskLevel(),
                        hit.getEvidence(), hit.getCreatedAt()))
                .toList();
        return new RiskReviewResponse(
                review.getId(), order.getId(), order.getOrderNo(),
                product == null ? null : product.getName(), order.getEstimatedAmount(),
                review.getRiskLevel(), review.getStatus(), review.getDecision(), review.getScore(),
                review.getReviewerId(), review.getRemark(), review.getCreatedAt(), review.getReviewedAt(), hits);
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

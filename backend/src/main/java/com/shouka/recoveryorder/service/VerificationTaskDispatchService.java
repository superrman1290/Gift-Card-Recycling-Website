package com.shouka.recoveryorder.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.shouka.cardcatalog.mapper.CardProductMapper;
import com.shouka.cardcatalog.model.CardProductEntity;
import com.shouka.common.exception.BusinessException;
import com.shouka.common.exception.ErrorCode;
import com.shouka.recoveryorder.mapper.CardVerifyTaskMapper;
import com.shouka.recoveryorder.mapper.RecoveryOrderCardMapper;
import com.shouka.recoveryorder.messaging.VerificationTaskMessage;
import com.shouka.recoveryorder.model.CardVerifyTaskEntity;
import com.shouka.recoveryorder.model.RecoveryOrderCardEntity;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class VerificationTaskDispatchService {

    private static final ZoneOffset BUSINESS_ZONE_OFFSET = ZoneOffset.ofHours(8);

    private final CardVerifyTaskMapper taskMapper;
    private final RecoveryOrderCardMapper cardMapper;
    private final CardProductMapper productMapper;
    private final VerificationTaskPublisher publisher;
    private final Clock clock;

    public VerificationTaskDispatchService(
            CardVerifyTaskMapper taskMapper,
            RecoveryOrderCardMapper cardMapper,
            CardProductMapper productMapper,
            VerificationTaskPublisher publisher,
            Clock clock) {
        this.taskMapper = taskMapper;
        this.cardMapper = cardMapper;
        this.productMapper = productMapper;
        this.publisher = publisher;
        this.clock = clock;
    }

    /** Publishes only pending persisted tasks so idempotent retries never create a second task. */
    public void dispatchPending(Long orderId) {
        List<CardVerifyTaskEntity> tasks = taskMapper.selectList(
                new LambdaQueryWrapper<CardVerifyTaskEntity>()
                        .eq(CardVerifyTaskEntity::getOrderId, orderId)
                        .eq(CardVerifyTaskEntity::getStatus, "PENDING")
                        .orderByAsc(CardVerifyTaskEntity::getId));
        for (CardVerifyTaskEntity task : tasks) {
            publish(task);
        }
    }

    /** Marks risk-held tasks pending inside the decision transaction. */
    public void prepareRiskHoldRelease(Long orderId) {
        List<CardVerifyTaskEntity> tasks = taskMapper.selectList(
                new LambdaQueryWrapper<CardVerifyTaskEntity>()
                        .eq(CardVerifyTaskEntity::getOrderId, orderId)
                        .eq(CardVerifyTaskEntity::getStatus, "RISK_HOLD")
                        .orderByAsc(CardVerifyTaskEntity::getId));
        for (CardVerifyTaskEntity task : tasks) {
            task.setStatus("PENDING");
            task.setLastError(null);
            task.setUpdatedAt(now());
            taskMapper.updateById(task);
        }
    }

    private void publish(CardVerifyTaskEntity task) {
        RecoveryOrderCardEntity card = cardMapper.selectById(task.getOrderCardId());
        CardProductEntity product = card == null ? null : productMapper.selectById(card.getProductId());
        if (card == null || product == null) {
            markFailed(task, "TASK_DATA_MISSING");
            throw new BusinessException(ErrorCode.VERIFICATION_TASK_PUBLISH_FAILED);
        }
        VerificationTaskMessage message = new VerificationTaskMessage(
                task.getMessageId(),
                task.getId(),
                task.getTaskNo(),
                task.getOrderId(),
                task.getOrderCardId(),
                product.getCode(),
                card.getCardNoEncrypted(),
                card.getCardPasswordEncrypted(),
                card.getFaceValue(),
                task.getCreatedAt());
        try {
            publisher.publish(message);
            task.setStatus("PUBLISHED");
            task.setPublishAttempts(valueOrZero(task.getPublishAttempts()) + 1);
            task.setPublishedAt(now());
            task.setLastError(null);
            task.setUpdatedAt(now());
            taskMapper.updateById(task);
        } catch (RuntimeException exception) {
            markFailed(task, exception.getClass().getSimpleName());
            throw new BusinessException(ErrorCode.VERIFICATION_TASK_PUBLISH_FAILED);
        }
    }

    private void markFailed(CardVerifyTaskEntity task, String errorCode) {
        task.setPublishAttempts(valueOrZero(task.getPublishAttempts()) + 1);
        task.setLastError(errorCode);
        task.setUpdatedAt(now());
        taskMapper.updateById(task);
    }

    private int valueOrZero(Integer value) {
        return value == null ? 0 : value;
    }

    private LocalDateTime now() {
        return LocalDateTime.ofInstant(clock.instant(), BUSINESS_ZONE_OFFSET);
    }
}

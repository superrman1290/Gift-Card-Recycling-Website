package com.shouka.recoveryorder.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.shouka.common.encryption.SensitiveDataCipher;
import com.shouka.common.exception.BusinessException;
import com.shouka.common.exception.ErrorCode;
import com.shouka.recoveryorder.config.VerificationMessagingConfig;
import com.shouka.recoveryorder.domain.OrderStatus;
import com.shouka.recoveryorder.domain.VerificationResultCode;
import com.shouka.recoveryorder.mapper.CardVerifyRecordMapper;
import com.shouka.recoveryorder.mapper.CardVerifyTaskMapper;
import com.shouka.recoveryorder.mapper.RecoveryOrderCardMapper;
import com.shouka.recoveryorder.mapper.RecoveryOrderMapper;
import com.shouka.recoveryorder.messaging.VerificationTaskMessage;
import com.shouka.recoveryorder.model.CardVerifyRecordEntity;
import com.shouka.recoveryorder.model.CardVerifyTaskEntity;
import com.shouka.recoveryorder.model.RecoveryOrderCardEntity;
import com.shouka.recoveryorder.model.RecoveryOrderEntity;
import com.shouka.recoveryorder.service.CardVerificationProvider.VerificationProviderResult;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Set;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class VerificationExecutionService {
    private static final ZoneOffset BUSINESS_ZONE_OFFSET = ZoneOffset.ofHours(8);
    private static final Set<String> TERMINAL_TASK_STATUSES = Set.of(
            "SUCCEEDED", "FAILED", "DEAD", "RISK_REJECTED");

    private final CardVerifyTaskMapper taskMapper;
    private final CardVerifyRecordMapper recordMapper;
    private final RecoveryOrderCardMapper cardMapper;
    private final RecoveryOrderMapper orderMapper;
    private final RiskEvaluationService riskService;
    private final RecoveryOrderStatusService statusService;
    private final SensitiveDataCipher cipher;
    private final CardVerificationProvider provider;
    private final RabbitTemplate rabbitTemplate;
    private final int maxAttempts;
    private final Clock clock;

    public VerificationExecutionService(
            CardVerifyTaskMapper taskMapper,
            CardVerifyRecordMapper recordMapper,
            RecoveryOrderCardMapper cardMapper,
            RecoveryOrderMapper orderMapper,
            RiskEvaluationService riskService,
            RecoveryOrderStatusService statusService,
            SensitiveDataCipher cipher,
            CardVerificationProvider provider,
            RabbitTemplate rabbitTemplate,
            @Value("${app.verification.max-attempts:3}") int maxAttempts,
            Clock clock) {
        this.taskMapper = taskMapper;
        this.recordMapper = recordMapper;
        this.cardMapper = cardMapper;
        this.orderMapper = orderMapper;
        this.riskService = riskService;
        this.statusService = statusService;
        this.cipher = cipher;
        this.provider = provider;
        this.rabbitTemplate = rabbitTemplate;
        this.maxAttempts = maxAttempts;
        this.clock = clock;
    }

    @Transactional
    public void consume(VerificationTaskMessage message) {
        CardVerifyTaskEntity task = taskMapper.selectByMessageIdForUpdate(message.messageId());
        if (task == null || TERMINAL_TASK_STATUSES.contains(task.getStatus())) {
            return;
        }
        if (!task.getId().equals(message.taskId())
                || !task.getOrderId().equals(message.orderId())
                || !task.getOrderCardId().equals(message.orderCardId())) {
            throw new BusinessException(ErrorCode.VERIFICATION_MESSAGE_MISMATCH);
        }

        RecoveryOrderEntity lockedOrder = orderMapper.selectByIdForUpdate(task.getOrderId());
        if (lockedOrder == null) {
            throw new BusinessException(ErrorCode.ORDER_NOT_FOUND);
        }

        RiskEvaluationService.RiskOutcome risk = riskService.evaluate(task.getOrderId());
        if (risk.held()) {
            task.setStatus("RISK_HOLD");
            task.setLastResultCode("RISK_PENDING");
            task.setUpdatedAt(now());
            taskMapper.updateById(task);
            return;
        }

        RecoveryOrderCardEntity card = cardMapper.selectById(task.getOrderCardId());
        if (card == null) {
            throw new BusinessException(ErrorCode.ORDER_NOT_FOUND);
        }
        int completedAttempts = valueOrZero(task.getConsumeAttempts());
        while (completedAttempts < maxAttempts) {
            int attempt = completedAttempts + 1;
            task.setStatus("CONSUMING");
            task.setConsumeAttempts(attempt);
            task.setLastConsumedAt(now());
            task.setNextRetryAt(null);
            task.setUpdatedAt(now());
            taskMapper.updateById(task);

            VerificationProviderResult result = verify(message, card);
            insertRecord(task, result, attempt);
            task.setLastResultCode(result.resultCode().name());
            task.setLastError(result.retryable() ? result.providerStatus() : null);
            if (result.resultCode() == VerificationResultCode.SUCCESS) {
                completeSuccess(task, card);
                return;
            }
            if (!result.retryable()) {
                completeFailure(task, card, result.resultCode());
                return;
            }
            completedAttempts = attempt;
            task.setStatus("RETRYING");
            task.setNextRetryAt(now().plusSeconds(attempt));
            task.setUpdatedAt(now());
            taskMapper.updateById(task);
        }
        moveToDeadLetter(task, card, message);
    }

    private VerificationProviderResult verify(
            VerificationTaskMessage message, RecoveryOrderCardEntity card) {
        try {
            return provider.verify(
                    message.cardProductCode(),
                    cipher.decrypt(card.getCardNoEncrypted()),
                    cipher.decrypt(card.getCardPasswordEncrypted()),
                    card.getFaceValue());
        } catch (RuntimeException exception) {
            return new VerificationProviderResult(
                    VerificationResultCode.SYSTEM_ERROR,
                    exception.getClass().getSimpleName(),
                    true,
                    null,
                    "模拟验卡服务异常");
        }
    }

    private void insertRecord(
            CardVerifyTaskEntity task, VerificationProviderResult result, int attempt) {
        CardVerifyRecordEntity record = new CardVerifyRecordEntity();
        record.setTaskId(task.getId());
        record.setMessageId(task.getMessageId());
        record.setOrderId(task.getOrderId());
        record.setOrderCardId(task.getOrderCardId());
        record.setAttemptNo(attempt);
        record.setResultCode(result.resultCode().name());
        record.setProviderStatus(result.providerStatus());
        record.setRetryable(result.retryable());
        record.setProviderReference(result.providerReference());
        record.setRemark(result.remark());
        record.setCreatedAt(now());
        recordMapper.insert(record);
    }

    private void completeSuccess(CardVerifyTaskEntity task, RecoveryOrderCardEntity card) {
        task.setStatus("SUCCEEDED");
        task.setNextRetryAt(null);
        task.setLastError(null);
        task.setUpdatedAt(now());
        taskMapper.updateById(task);
        card.setStatus("VERIFIED");
        card.setUpdatedAt(now());
        cardMapper.updateById(card);

        long unfinishedCards = cardMapper.selectCount(new LambdaQueryWrapper<RecoveryOrderCardEntity>()
                .eq(RecoveryOrderCardEntity::getOrderId, task.getOrderId())
                .ne(RecoveryOrderCardEntity::getStatus, "VERIFIED"));
        if (unfinishedCards == 0) {
            RecoveryOrderEntity order = orderMapper.selectById(task.getOrderId());
            if (order != null && OrderStatus.VERIFYING.name().equals(order.getStatus())) {
                statusService.transition(task.getOrderId(), OrderStatus.VERIFIED,
                        "SYSTEM", null, "CARD_VERIFICATION_COMPLETED", "全部卡券验卡成功");
            }
        }
    }

    private void completeFailure(
            CardVerifyTaskEntity task,
            RecoveryOrderCardEntity card,
            VerificationResultCode resultCode) {
        task.setStatus("FAILED");
        task.setNextRetryAt(null);
        task.setUpdatedAt(now());
        taskMapper.updateById(task);
        card.setStatus("VERIFY_FAILED");
        card.setUpdatedAt(now());
        cardMapper.updateById(card);
        failOrderIfVerifying(task.getOrderId(), "验卡失败：" + resultCode.name());
    }

    private void moveToDeadLetter(
            CardVerifyTaskEntity task,
            RecoveryOrderCardEntity card,
            VerificationTaskMessage message) {
        task.setStatus("DEAD");
        task.setDeadLetteredAt(now());
        task.setNextRetryAt(null);
        task.setUpdatedAt(now());
        taskMapper.updateById(task);
        card.setStatus("VERIFY_FAILED");
        card.setUpdatedAt(now());
        cardMapper.updateById(card);
        failOrderIfVerifying(task.getOrderId(), "验卡系统异常超过最大重试次数");
        rabbitTemplate.convertAndSend(
                VerificationMessagingConfig.DEAD_EXCHANGE,
                VerificationMessagingConfig.DEAD_ROUTING_KEY,
                message,
                amqpMessage -> {
                    amqpMessage.getMessageProperties().setMessageId(message.messageId());
                    amqpMessage.getMessageProperties().setHeader("deadReason", "MAX_ATTEMPTS_EXCEEDED");
                    amqpMessage.getMessageProperties().setHeader("attempts", task.getConsumeAttempts());
                    return amqpMessage;
                });
    }

    private void failOrderIfVerifying(Long orderId, String remark) {
        RecoveryOrderEntity order = orderMapper.selectById(orderId);
        if (order != null && OrderStatus.VERIFYING.name().equals(order.getStatus())) {
            statusService.transition(orderId, OrderStatus.VERIFY_FAILED,
                    "SYSTEM", null, "CARD_VERIFICATION_FAILED", remark);
        }
    }

    private int valueOrZero(Integer value) {
        return value == null ? 0 : value;
    }

    private LocalDateTime now() {
        return LocalDateTime.ofInstant(clock.instant(), BUSINESS_ZONE_OFFSET);
    }
}

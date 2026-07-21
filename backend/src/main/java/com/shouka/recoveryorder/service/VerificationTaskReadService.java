package com.shouka.recoveryorder.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.shouka.common.response.PageResponse;
import com.shouka.recoveryorder.dto.RiskDtos.VerificationTaskResponse;
import com.shouka.recoveryorder.mapper.CardVerifyTaskMapper;
import com.shouka.recoveryorder.mapper.RecoveryOrderCardMapper;
import com.shouka.recoveryorder.mapper.RecoveryOrderMapper;
import com.shouka.recoveryorder.model.CardVerifyTaskEntity;
import com.shouka.recoveryorder.model.RecoveryOrderCardEntity;
import com.shouka.recoveryorder.model.RecoveryOrderEntity;
import org.springframework.stereotype.Service;

@Service
public class VerificationTaskReadService {
    private final CardVerifyTaskMapper taskMapper;
    private final RecoveryOrderMapper orderMapper;
    private final RecoveryOrderCardMapper cardMapper;

    public VerificationTaskReadService(
            CardVerifyTaskMapper taskMapper,
            RecoveryOrderMapper orderMapper,
            RecoveryOrderCardMapper cardMapper) {
        this.taskMapper = taskMapper;
        this.orderMapper = orderMapper;
        this.cardMapper = cardMapper;
    }

    public PageResponse<VerificationTaskResponse> list(String status, long page, long pageSize) {
        Page<CardVerifyTaskEntity> result = taskMapper.selectPage(
                Page.of(page, pageSize),
                new LambdaQueryWrapper<CardVerifyTaskEntity>()
                        .eq(status != null && !status.isBlank(), CardVerifyTaskEntity::getStatus, status)
                        .orderByDesc(CardVerifyTaskEntity::getUpdatedAt)
                        .orderByDesc(CardVerifyTaskEntity::getId));
        return new PageResponse<>(result.getRecords().stream().map(this::toResponse).toList(),
                result.getCurrent(), result.getSize(), result.getTotal());
    }

    private VerificationTaskResponse toResponse(CardVerifyTaskEntity task) {
        RecoveryOrderEntity order = orderMapper.selectById(task.getOrderId());
        RecoveryOrderCardEntity card = cardMapper.selectById(task.getOrderCardId());
        return new VerificationTaskResponse(
                task.getId(), task.getTaskNo(), task.getMessageId(), task.getOrderId(),
                order == null ? null : order.getOrderNo(), task.getOrderCardId(),
                card == null ? null : card.getCardNoMasked(), task.getStatus(),
                task.getPublishAttempts(), task.getConsumeAttempts(), task.getLastResultCode(),
                task.getLastError(), task.getNextRetryAt(), task.getDeadLetteredAt(),
                task.getCreatedAt(), task.getUpdatedAt());
    }
}

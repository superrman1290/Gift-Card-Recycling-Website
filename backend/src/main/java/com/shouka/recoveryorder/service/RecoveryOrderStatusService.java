package com.shouka.recoveryorder.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.shouka.common.exception.BusinessException;
import com.shouka.common.exception.ErrorCode;
import com.shouka.common.util.RequestIds;
import com.shouka.recoveryorder.domain.OrderStatus;
import com.shouka.recoveryorder.domain.OrderStatusMachine;
import com.shouka.recoveryorder.mapper.OrderStatusHistoryMapper;
import com.shouka.recoveryorder.mapper.RecoveryOrderMapper;
import com.shouka.recoveryorder.model.OrderStatusHistoryEntity;
import com.shouka.recoveryorder.model.RecoveryOrderEntity;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RecoveryOrderStatusService {
    private static final ZoneOffset BUSINESS_ZONE_OFFSET = ZoneOffset.ofHours(8);

    private final RecoveryOrderMapper orderMapper;
    private final OrderStatusHistoryMapper historyMapper;
    private final OrderStatusMachine statusMachine;
    private final Clock clock;

    public RecoveryOrderStatusService(
            RecoveryOrderMapper orderMapper,
            OrderStatusHistoryMapper historyMapper,
            OrderStatusMachine statusMachine,
            Clock clock) {
        this.orderMapper = orderMapper;
        this.historyMapper = historyMapper;
        this.statusMachine = statusMachine;
        this.clock = clock;
    }

    @Transactional
    public RecoveryOrderEntity transition(
            Long orderId,
            OrderStatus target,
            String operatorType,
            Long operatorId,
            String operationType,
            String remark) {
        RecoveryOrderEntity order = orderMapper.selectById(orderId);
        if (order == null) {
            throw new BusinessException(ErrorCode.ORDER_NOT_FOUND);
        }
        OrderStatus current = OrderStatus.valueOf(order.getStatus());
        if (current == target) {
            return order;
        }
        statusMachine.requireTransition(current, target);
        LocalDateTime now = now();
        order.setStatus(target.name());
        order.setUpdatedAt(now);
        orderMapper.updateById(order);

        OrderStatusHistoryEntity history = new OrderStatusHistoryEntity();
        history.setOrderId(orderId);
        history.setOldStatus(current.name());
        history.setNewStatus(target.name());
        history.setOperationType(operationType);
        history.setOperatorType(operatorType);
        history.setOperatorId(operatorId);
        history.setRemark(remark);
        history.setRequestId(RequestIds.current());
        history.setCreatedAt(now);
        historyMapper.insert(history);
        return order;
    }

    public RecoveryOrderEntity find(Long orderId) {
        RecoveryOrderEntity order = orderMapper.selectOne(new LambdaQueryWrapper<RecoveryOrderEntity>()
                .eq(RecoveryOrderEntity::getId, orderId));
        if (order == null) {
            throw new BusinessException(ErrorCode.ORDER_NOT_FOUND);
        }
        return order;
    }

    private LocalDateTime now() {
        return LocalDateTime.ofInstant(clock.instant(), BUSINESS_ZONE_OFFSET);
    }
}

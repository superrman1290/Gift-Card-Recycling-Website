package com.shouka.recoveryorder.domain;

import com.shouka.common.exception.BusinessException;
import com.shouka.common.exception.ErrorCode;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class OrderStatusMachine {

    private final Map<OrderStatus, EnumSet<OrderStatus>> transitions = new EnumMap<>(OrderStatus.class);

    public OrderStatusMachine() {
        allow(OrderStatus.DRAFT, OrderStatus.QUOTED, OrderStatus.CLOSED);
        allow(OrderStatus.QUOTED, OrderStatus.SUBMITTED, OrderStatus.CLOSED);
        allow(OrderStatus.SUBMITTED, OrderStatus.RISK_REVIEWING, OrderStatus.FROZEN, OrderStatus.CLOSED);
        allow(OrderStatus.RISK_REVIEWING, OrderStatus.VERIFYING, OrderStatus.REJECTED, OrderStatus.FROZEN);
        allow(OrderStatus.VERIFYING, OrderStatus.VERIFIED, OrderStatus.VERIFY_FAILED, OrderStatus.FROZEN);
        allow(OrderStatus.VERIFIED, OrderStatus.SETTLING, OrderStatus.FROZEN);
        allow(OrderStatus.SETTLING, OrderStatus.PAID, OrderStatus.PAYMENT_FAILED);
        allow(OrderStatus.PAYMENT_FAILED, OrderStatus.SETTLING, OrderStatus.CLOSED);
        allow(OrderStatus.PAID, OrderStatus.INVENTORIED);
        allow(OrderStatus.INVENTORIED, OrderStatus.COMPLETED);
        allow(OrderStatus.FROZEN, OrderStatus.APPEALING, OrderStatus.CLOSED);
        allow(OrderStatus.APPEALING, OrderStatus.RISK_REVIEWING, OrderStatus.REJECTED, OrderStatus.CLOSED);
    }

    /** Validates the only state allowed when a user submits a new order. */
    public void requireInitial(OrderStatus target) {
        if (target != OrderStatus.SUBMITTED) {
            throw new BusinessException(ErrorCode.ORDER_STATUS_CONFLICT);
        }
    }

    /** Rejects status changes that do not follow the explicit order lifecycle. */
    public void requireTransition(OrderStatus current, OrderStatus target) {
        if (!transitions.getOrDefault(current, EnumSet.noneOf(OrderStatus.class)).contains(target)) {
            throw new BusinessException(ErrorCode.ORDER_STATUS_CONFLICT);
        }
    }

    private void allow(OrderStatus current, OrderStatus... targets) {
        transitions.put(current, EnumSet.of(targets[0], targets));
    }
}

package com.shouka.recoveryorder.domain;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThatCode;

import com.shouka.common.exception.BusinessException;
import com.shouka.common.exception.ErrorCode;
import org.junit.jupiter.api.Test;

class OrderStatusMachineTest {

    private final OrderStatusMachine machine = new OrderStatusMachine();

    @Test
    void acceptsNormalAndExceptionalTransitions() {
        assertThatCode(() -> machine.requireInitial(OrderStatus.SUBMITTED)).doesNotThrowAnyException();
        assertThatCode(() -> machine.requireTransition(OrderStatus.SUBMITTED, OrderStatus.RISK_REVIEWING))
                .doesNotThrowAnyException();
        assertThatCode(() -> machine.requireTransition(OrderStatus.VERIFYING, OrderStatus.VERIFY_FAILED))
                .doesNotThrowAnyException();
        assertThatCode(() -> machine.requireTransition(OrderStatus.FROZEN, OrderStatus.APPEALING))
                .doesNotThrowAnyException();
    }

    @Test
    void rejectsSkippedAndTerminalTransitions() {
        assertConflict(() -> machine.requireTransition(OrderStatus.SUBMITTED, OrderStatus.PAID));
        assertConflict(() -> machine.requireTransition(OrderStatus.COMPLETED, OrderStatus.SETTLING));
        assertConflict(() -> machine.requireInitial(OrderStatus.DRAFT));
    }

    private void assertConflict(org.assertj.core.api.ThrowableAssert.ThrowingCallable callable) {
        assertThatThrownBy(callable)
                .isInstanceOfSatisfying(BusinessException.class,
                        exception -> org.assertj.core.api.Assertions.assertThat(exception.getErrorCode())
                                .isEqualTo(ErrorCode.ORDER_STATUS_CONFLICT));
    }
}

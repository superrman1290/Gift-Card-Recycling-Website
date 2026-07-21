package com.shouka.recoveryorder.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.shouka.recoveryorder.dto.RecoveryOrderDtos.CardSubmissionRequest;
import com.shouka.recoveryorder.dto.RecoveryOrderDtos.CreateOrderRequest;
import com.shouka.recoveryorder.dto.RecoveryOrderDtos.OrderDetailResponse;
import com.shouka.recoveryorder.service.RecoveryOrderTransactionService.CreationOutcome;
import com.shouka.recoveryorder.service.RecoveryOrderApplicationService.OrderSubmissionContext;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;

@ExtendWith(MockitoExtension.class)
class RecoveryOrderApplicationServiceTest {

    private static final OrderSubmissionContext CONTEXT =
            new OrderSubmissionContext("192.0.2.10", "unit-test-device");

    @Mock
    private RecoveryOrderTransactionService transactionService;
    @Mock
    private RecoveryOrderReadService readService;
    @Mock
    private VerificationTaskDispatchService dispatchService;

    private RecoveryOrderApplicationService service;

    @BeforeEach
    void setUp() {
        service = new RecoveryOrderApplicationService(transactionService, readService, dispatchService);
    }

    @Test
    void persistsThenDispatchesAndReturnsMaskedDetail() {
        CreateOrderRequest request = request();
        OrderDetailResponse expected = detail(51L);
        when(transactionService.create(7L, request, CONTEXT)).thenReturn(new CreationOutcome(51L, true));
        when(readService.getForUser(7L, 51L)).thenReturn(expected);

        assertThat(service.create(7L, request, CONTEXT)).isSameAs(expected);
        verify(dispatchService).dispatchPending(51L);
    }

    @Test
    void resolvesConcurrentIdempotencyWinnerAndOnlyDispatchesItsPersistedTask() {
        CreateOrderRequest request = request();
        OrderDetailResponse expected = detail(52L);
        when(transactionService.create(7L, request, CONTEXT))
                .thenThrow(new DuplicateKeyException("duplicate"));
        when(transactionService.resolveAfterConflict(7L, request)).thenReturn(new CreationOutcome(52L, false));
        when(readService.getForUser(7L, 52L)).thenReturn(expected);

        assertThat(service.create(7L, request, CONTEXT).id()).isEqualTo(52L);
        verify(dispatchService).dispatchPending(52L);
    }

    private CreateOrderRequest request() {
        return new CreateOrderRequest(
                11L,
                21L,
                List.of(new CardSubmissionRequest("6214000012345678", "PASS-1234", new BigDecimal("100.00"))),
                31L,
                "GIFT",
                "Unit test",
                "order-unit-test-001");
    }

    private OrderDetailResponse detail(Long id) {
        return new OrderDetailResponse(
                id, "RO001", 7L, 11L, 21L, "TEST", "Test card", null,
                new BigDecimal("100.00"), 1, new BigDecimal("100.00"),
                new BigDecimal("0.900000"), new BigDecimal("90.00"),
                31L, "ALIPAY", "use****.com", "GIFT", "Unit test", "SUBMITTED", null,
                List.of(), List.of());
    }
}

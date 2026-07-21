package com.shouka.settlement.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.shouka.settlement.dto.SettlementDtos.SettlementDetailResponse;
import com.shouka.settlement.service.PaymentProvider.PaymentProviderRequest;
import com.shouka.settlement.service.PaymentProvider.PaymentProviderResult;
import com.shouka.settlement.service.SettlementTransactionService.PaymentPreparation;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SettlementApplicationServiceTest {
    @Mock private SettlementTransactionService transactionService;
    @Mock private SettlementReadService readService;
    @Mock private PaymentProvider provider;

    @Test
    void callsProviderOutsidePreparationAndFinalizesResult() {
        PaymentProviderRequest providerRequest = new PaymentProviderRequest(
                "PY001", "ST001", new BigDecimal("94.00"), "ALIPAY", "payment-key-001");
        PaymentProviderResult providerResult = new PaymentProviderResult(
                true, "PAID", "MOCK-PY001", new BigDecimal("94.00"), null, null);
        SettlementDetailResponse expected = detail();
        when(transactionService.preparePayment(11L, "payment-key-001", 7L))
                .thenReturn(new PaymentPreparation(21L, true, providerRequest));
        when(provider.pay(providerRequest)).thenReturn(providerResult);
        when(readService.get(11L)).thenReturn(expected);
        SettlementApplicationService service = service();

        assertThat(service.pay(11L, "payment-key-001", 7L)).isSameAs(expected);
        verify(transactionService).completePayment(21L, providerResult, 7L);
    }

    @Test
    void returnsPersistedResultWithoutCallingProviderForTerminalReplay() {
        SettlementDetailResponse expected = detail();
        when(transactionService.preparePayment(11L, "payment-key-001", 7L))
                .thenReturn(new PaymentPreparation(21L, false, null));
        when(readService.get(11L)).thenReturn(expected);

        assertThat(service().pay(11L, "payment-key-001", 7L)).isSameAs(expected);
        verifyNoInteractions(provider);
    }

    private SettlementApplicationService service() {
        return new SettlementApplicationService(transactionService, readService, provider);
    }

    private SettlementDetailResponse detail() {
        return new SettlementDetailResponse(
                11L, "ST001", 31L, "RO001", 41L, new BigDecimal("94.00"),
                51L, "ALIPAY", "qa****.com", "SUCCEEDED", null, null,
                null, null, null, null, null, 1, 1, List.of());
    }
}

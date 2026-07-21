package com.shouka.recoveryorder.service;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.shouka.common.encryption.SensitiveDataCipher;
import com.shouka.recoveryorder.mapper.CardVerifyRecordMapper;
import com.shouka.recoveryorder.mapper.CardVerifyTaskMapper;
import com.shouka.recoveryorder.mapper.RecoveryOrderCardMapper;
import com.shouka.recoveryorder.mapper.RecoveryOrderMapper;
import com.shouka.recoveryorder.messaging.VerificationTaskMessage;
import com.shouka.recoveryorder.model.CardVerifyTaskEntity;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

@ExtendWith(MockitoExtension.class)
class VerificationExecutionServiceTest {
    @Mock private CardVerifyTaskMapper taskMapper;
    @Mock private CardVerifyRecordMapper recordMapper;
    @Mock private RecoveryOrderCardMapper cardMapper;
    @Mock private RecoveryOrderMapper orderMapper;
    @Mock private RiskEvaluationService riskService;
    @Mock private RecoveryOrderStatusService statusService;
    @Mock private SensitiveDataCipher cipher;
    @Mock private CardVerificationProvider provider;
    @Mock private RabbitTemplate rabbitTemplate;

    @Test
    void ignoresDuplicateMessageForTerminalTask() {
        VerificationTaskMessage message = new VerificationTaskMessage(
                "message-1", 11L, "task-1", 21L, 31L, "JD_ECARD",
                "encrypted-card", "encrypted-password", new BigDecimal("100.00"),
                LocalDateTime.of(2026, 7, 21, 20, 0));
        CardVerifyTaskEntity task = new CardVerifyTaskEntity();
        task.setStatus("SUCCEEDED");
        when(taskMapper.selectByMessageIdForUpdate("message-1")).thenReturn(task);

        service().consume(message);

        verifyNoInteractions(
                recordMapper, cardMapper, orderMapper, riskService,
                statusService, cipher, provider, rabbitTemplate);
    }

    private VerificationExecutionService service() {
        return new VerificationExecutionService(
                taskMapper, recordMapper, cardMapper, orderMapper, riskService,
                statusService, cipher, provider, rabbitTemplate, 3,
                Clock.fixed(Instant.parse("2026-07-21T12:00:00Z"), ZoneOffset.UTC));
    }
}

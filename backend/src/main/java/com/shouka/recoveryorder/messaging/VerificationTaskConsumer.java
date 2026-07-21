package com.shouka.recoveryorder.messaging;

import com.shouka.recoveryorder.config.VerificationMessagingConfig;
import com.shouka.recoveryorder.service.VerificationExecutionService;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class VerificationTaskConsumer {
    private final VerificationExecutionService executionService;

    public VerificationTaskConsumer(VerificationExecutionService executionService) {
        this.executionService = executionService;
    }

    @RabbitListener(queues = VerificationMessagingConfig.QUEUE)
    public void consume(VerificationTaskMessage message) {
        executionService.consume(message);
    }
}

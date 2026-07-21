package com.shouka.recoveryorder.messaging;

import com.shouka.recoveryorder.config.VerificationMessagingConfig;
import com.shouka.recoveryorder.service.VerificationTaskPublisher;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class RabbitVerificationTaskPublisher implements VerificationTaskPublisher {

    private final RabbitTemplate rabbitTemplate;

    public RabbitVerificationTaskPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    @Override
    public void publish(VerificationTaskMessage message) {
        rabbitTemplate.convertAndSend(
                VerificationMessagingConfig.EXCHANGE,
                VerificationMessagingConfig.ROUTING_KEY,
                message,
                amqpMessage -> {
                    amqpMessage.getMessageProperties().setMessageId(message.messageId());
                    amqpMessage.getMessageProperties().setHeader("eventType", "CARD_VERIFY_REQUESTED");
                    return amqpMessage;
                });
    }
}

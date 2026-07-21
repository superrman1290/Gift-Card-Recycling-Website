package com.shouka.recoveryorder;

import com.shouka.recoveryorder.service.VerificationTaskPublisher;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import static org.mockito.Mockito.mock;

@TestConfiguration
public class RecoveryOrderTestConfiguration {

    @Bean
    InMemoryVerificationTaskPublisher inMemoryVerificationTaskPublisher() {
        return new InMemoryVerificationTaskPublisher();
    }

    @Bean
    @Primary
    VerificationTaskPublisher testVerificationTaskPublisher(
            InMemoryVerificationTaskPublisher publisher) {
        return publisher;
    }

    @Bean
    @Primary
    RabbitTemplate testRabbitTemplate() {
        return mock(RabbitTemplate.class);
    }
}

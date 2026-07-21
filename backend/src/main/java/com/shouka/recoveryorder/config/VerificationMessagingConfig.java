package com.shouka.recoveryorder.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class VerificationMessagingConfig {

    public static final String EXCHANGE = "shouka.card.verify";
    public static final String QUEUE = "shouka.card.verify.tasks";
    public static final String ROUTING_KEY = "card.verify.requested";
    public static final String DEAD_EXCHANGE = "shouka.card.verify.dead";
    public static final String DEAD_QUEUE = "shouka.card.verify.dead.tasks";
    public static final String DEAD_ROUTING_KEY = "card.verify.dead";

    @Bean
    DirectExchange cardVerifyExchange() {
        return new DirectExchange(EXCHANGE, true, false);
    }

    @Bean
    Queue cardVerifyQueue() {
        return new Queue(QUEUE, true);
    }

    @Bean
    Binding cardVerifyBinding(DirectExchange cardVerifyExchange, Queue cardVerifyQueue) {
        return BindingBuilder.bind(cardVerifyQueue).to(cardVerifyExchange).with(ROUTING_KEY);
    }

    @Bean
    DirectExchange cardVerifyDeadExchange() {
        return new DirectExchange(DEAD_EXCHANGE, true, false);
    }

    @Bean
    Queue cardVerifyDeadQueue() {
        return new Queue(DEAD_QUEUE, true);
    }

    @Bean
    Binding cardVerifyDeadBinding(DirectExchange cardVerifyDeadExchange, Queue cardVerifyDeadQueue) {
        return BindingBuilder.bind(cardVerifyDeadQueue)
                .to(cardVerifyDeadExchange)
                .with(DEAD_ROUTING_KEY);
    }

    @Bean
    MessageConverter rabbitMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}

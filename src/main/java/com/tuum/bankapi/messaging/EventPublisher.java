package com.tuum.bankapi.messaging;

import com.tuum.bankapi.config.RabbitConfig;
import com.tuum.bankapi.messaging.events.AccountCreatedEvent;
import com.tuum.bankapi.messaging.events.BalanceUpdatedEvent;
import com.tuum.bankapi.messaging.events.TransactionCreatedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class EventPublisher {

    private final RabbitTemplate rabbitTemplate;

    @Value("${app.rabbit.exchange}")
    private String exchange;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onAccountCreated(AccountCreatedEvent event) {
        publish(RabbitConfig.ACCOUNT_CREATED_RK, event);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onBalanceUpdated(BalanceUpdatedEvent event) {
        publish(RabbitConfig.BALANCE_UPDATED_RK, event);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onTransactionCreated(TransactionCreatedEvent event) {
        publish(RabbitConfig.TRANSACTION_CREATED_RK, event);
    }

    private void publish(String routingKey, Object payload) {
        try {
            rabbitTemplate.convertAndSend(exchange, routingKey, payload);
        } catch (Exception e) {
            log.error("Failed to publish event to {} with rk {}", exchange, routingKey, e);
        }
    }
}

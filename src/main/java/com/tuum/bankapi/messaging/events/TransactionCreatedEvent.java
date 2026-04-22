package com.tuum.bankapi.messaging.events;

import com.tuum.bankapi.account.model.Currency;
import com.tuum.bankapi.transaction.model.Direction;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record TransactionCreatedEvent(
        UUID eventId,
        OffsetDateTime occurredAt,
        UUID accountId,
        UUID transactionId,
        BigDecimal amount,
        Currency currency,
        Direction direction,
        String description,
        BigDecimal balanceAfter
) {
    public static TransactionCreatedEvent of(UUID accountId, UUID transactionId, BigDecimal amount,
                                              Currency currency, Direction direction, String description,
                                              BigDecimal balanceAfter) {
        return new TransactionCreatedEvent(UUID.randomUUID(), OffsetDateTime.now(), accountId, transactionId,
                amount, currency, direction, description, balanceAfter);
    }
}

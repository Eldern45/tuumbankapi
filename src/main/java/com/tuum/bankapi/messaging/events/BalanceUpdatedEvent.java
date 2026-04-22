package com.tuum.bankapi.messaging.events;

import com.tuum.bankapi.account.model.Currency;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record BalanceUpdatedEvent(
        UUID eventId,
        OffsetDateTime occurredAt,
        UUID accountId,
        UUID balanceId,
        Currency currency,
        BigDecimal available
) {
    public static BalanceUpdatedEvent of(UUID accountId, UUID balanceId, Currency currency, BigDecimal available) {
        return new BalanceUpdatedEvent(UUID.randomUUID(), OffsetDateTime.now(), accountId, balanceId, currency, available);
    }
}

package com.tuum.bankapi.messaging.events;

import com.tuum.bankapi.account.dto.BalanceDto;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record AccountCreatedEvent(
        UUID eventId,
        OffsetDateTime occurredAt,
        UUID accountId,
        UUID customerId,
        String country,
        List<BalanceDto> balances
) {
    public static AccountCreatedEvent of(UUID accountId, UUID customerId, String country, List<BalanceDto> balances) {
        return new AccountCreatedEvent(UUID.randomUUID(), OffsetDateTime.now(), accountId, customerId, country, balances);
    }
}

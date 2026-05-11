package com.tuum.bankapi.messaging.outbox;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OutboxEntry {
    private UUID id;
    private String routingKey;
    private String payload;
    private OffsetDateTime createdAt;
    private OffsetDateTime sentAt;
}

package com.tuum.bankapi.messaging.outbox;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class OutboxRecorder {

    private final OutboxMapper mapper;
    private final ObjectMapper json;

    public void record(String routingKey, Object event) {
        String payload;
        try {
            payload = json.writeValueAsString(event);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize outbox event", e);
        }
        mapper.insert(OutboxEntry.builder()
                .routingKey(routingKey)
                .payload(payload)
                .build());
    }
}

package com.tuum.bankapi.messaging.outbox;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class OutboxPublisher {

    private final OutboxMapper mapper;
    private final RabbitTemplate rabbitTemplate;

    @Value("${app.rabbit.exchange}")
    private String exchange;

    @Value("${app.outbox.batch-size:100}")
    private int batchSize;

    @Scheduled(fixedDelayString = "${app.outbox.poll-ms:1000}")
    @Transactional
    public void flush() {
        List<OutboxEntry> entries = mapper.findUnsent(batchSize);
        if (entries.isEmpty()) {
            return;
        }
        log.debug("Flushing {} outbox entries", entries.size());
        for (OutboxEntry entry : entries) {
            try {
                Message msg = MessageBuilder.withBody(entry.getPayload().getBytes(StandardCharsets.UTF_8))
                        .setContentType(MessageProperties.CONTENT_TYPE_JSON)
                        .setContentEncoding(StandardCharsets.UTF_8.name())
                        .build();
                rabbitTemplate.send(exchange, entry.getRoutingKey(), msg);
                mapper.markSent(entry.getId());
            } catch (Exception e) {
                log.error("Failed to publish outbox entry {} rk={}", entry.getId(), entry.getRoutingKey(), e);
            }
        }
    }
}

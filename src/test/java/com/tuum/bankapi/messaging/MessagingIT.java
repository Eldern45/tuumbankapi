package com.tuum.bankapi.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.tuum.bankapi.IntegrationTestBase;
import com.tuum.bankapi.config.RabbitConfig;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.annotation.DirtiesContext;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class MessagingIT extends IntegrationTestBase {

    @Autowired
    RabbitTemplate rabbitTemplate;

    private final ObjectMapper json = new ObjectMapper().registerModule(new JavaTimeModule());

    @Test
    void createAccountAndTransactionPublishesEvents() throws Exception {
        drainQueue();

        UUID customerId = UUID.randomUUID();
        String createBody = """
                {"customerId":"%s","country":"EE","currencies":["EUR"]}
                """.formatted(customerId);
        String response = mockMvc.perform(post("/accounts").contentType(APPLICATION_JSON).content(createBody))
                .andReturn().getResponse().getContentAsString();
        String accountId = json.readTree(response).get("accountId").asText();

        mockMvc.perform(post("/accounts/" + accountId + "/transactions")
                .contentType(APPLICATION_JSON)
                .content("""
                        {"amount":"25.00","currency":"EUR","direction":"IN","description":"hi"}
                        """));

        List<String> routingKeys = new ArrayList<>();
        List<String> bodies = new ArrayList<>();
        await().atMost(10, TimeUnit.SECONDS).untilAsserted(() -> {
            Message m;
            while ((m = rabbitTemplate.receive(RabbitConfig.ACCOUNT_EVENTS_QUEUE, 200)) != null) {
                routingKeys.add(m.getMessageProperties().getReceivedRoutingKey());
                bodies.add(new String(m.getBody(), java.nio.charset.StandardCharsets.UTF_8));
            }
            assertThat(routingKeys).contains(
                    RabbitConfig.ACCOUNT_CREATED_RK,
                    RabbitConfig.TRANSACTION_CREATED_RK,
                    RabbitConfig.BALANCE_UPDATED_RK);
        });

        // Verify each message body contains the accountId and is valid JSON
        assertThat(bodies).allSatisfy(body -> {
            assertThat(body).contains(accountId);
            assertThat(body).startsWith("{");
        });
    }

    private void drainQueue() {
        Message drained;
        do {
            drained = rabbitTemplate.receive(RabbitConfig.ACCOUNT_EVENTS_QUEUE, 50);
        } while (drained != null);
    }
}

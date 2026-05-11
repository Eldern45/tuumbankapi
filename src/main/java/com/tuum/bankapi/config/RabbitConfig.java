package com.tuum.bankapi.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    public static final String ACCOUNT_CREATED_RK = "account.created";
    public static final String BALANCE_UPDATED_RK = "account.balance.updated";
    public static final String TRANSACTION_CREATED_RK = "account.transaction.created";

    public static final String ACCOUNT_EVENTS_QUEUE = "account.events.q";

    @Value("${app.rabbit.exchange}")
    private String exchangeName;

    @Bean
    public TopicExchange accountEventsExchange() {
        return new TopicExchange(exchangeName, true, false);
    }

    @Bean
    public Queue accountEventsQueue() {
        return QueueBuilder.durable(ACCOUNT_EVENTS_QUEUE).build();
    }

    @Bean
    public Binding accountEventsBinding(Queue accountEventsQueue, TopicExchange accountEventsExchange) {
        return BindingBuilder.bind(accountEventsQueue).to(accountEventsExchange).with("account.#");
    }

    @Bean
    public ObjectMapper objectMapper() {
        return new ObjectMapper().registerModule(new JavaTimeModule());
    }

    @Bean
    public JacksonJsonMessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory cf, JacksonJsonMessageConverter converter) {
        RabbitTemplate tpl = new RabbitTemplate(cf);
        tpl.setMessageConverter(converter);
        return tpl;
    }
}

package com.ecommerce.payments.infrastructure.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    @Value("${app.rabbitmq.exchange}")
    private String exchange;

    @Value("${app.rabbitmq.queue.payment-initiated}")
    private String paymentInitiatedQueue;

    @Value("${app.rabbitmq.queue.order-update}")
    private String orderUpdateQueue;

    @Value("${app.rabbitmq.queue.dead-letter}")
    private String deadLetterQueue;

    @Value("${app.rabbitmq.routing-key.payment-initiated}")
    private String paymentInitiatedRoutingKey;

    @Value("${app.rabbitmq.routing-key.order-update}")
    private String orderUpdateRoutingKey;

    // ===== EXCHANGES =====

    @Bean
    public TopicExchange paymentExchange() {
        return ExchangeBuilder.topicExchange(exchange).durable(true).build();
    }

    @Bean
    public DirectExchange deadLetterExchange() {
        return ExchangeBuilder.directExchange("payment.dlx").durable(true).build();
    }

    // ===== QUEUES =====

    @Bean
    public Queue paymentInitiatedQueue() {
        return QueueBuilder.durable(paymentInitiatedQueue)
                .withArgument("x-dead-letter-exchange", "payment.dlx")
                .withArgument("x-dead-letter-routing-key", deadLetterQueue)
                .withArgument("x-message-ttl", 300000) // 5 min TTL
                .build();
    }

    @Bean
    public Queue orderUpdateQueue() {
        return QueueBuilder.durable(orderUpdateQueue).build();
    }

    @Bean
    public Queue deadLetterQueue() {
        return QueueBuilder.durable(deadLetterQueue).build();
    }

    // ===== BINDINGS =====

    @Bean
    public Binding paymentInitiatedBinding(Queue paymentInitiatedQueue, TopicExchange paymentExchange) {
        return BindingBuilder.bind(paymentInitiatedQueue).to(paymentExchange).with(paymentInitiatedRoutingKey);
    }

    @Bean
    public Binding orderUpdateBinding(Queue orderUpdateQueue, TopicExchange paymentExchange) {
        return BindingBuilder.bind(orderUpdateQueue).to(paymentExchange).with(orderUpdateRoutingKey);
    }

    @Bean
    public Binding deadLetterBinding(Queue deadLetterQueue, DirectExchange deadLetterExchange) {
        return BindingBuilder.bind(deadLetterQueue).to(deadLetterExchange).with(deadLetterQueue.getName());
    }

    // ===== MESSAGE CONVERTER (JSON) =====

    @Bean
    public MessageConverter jsonMessageConverter() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        return new Jackson2JsonMessageConverter(mapper);
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(jsonMessageConverter());
        return template;
    }

    @Bean
    public SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(
            ConnectionFactory connectionFactory) {
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        factory.setConnectionFactory(connectionFactory);
        factory.setMessageConverter(jsonMessageConverter());
        factory.setConcurrentConsumers(3);
        factory.setMaxConcurrentConsumers(10);
        return factory;
    }
}

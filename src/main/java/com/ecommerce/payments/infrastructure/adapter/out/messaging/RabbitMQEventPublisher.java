package com.ecommerce.payments.infrastructure.adapter.out.messaging;

import com.ecommerce.payments.domain.event.PaymentInitiatedEvent;
import com.ecommerce.payments.domain.port.out.PaymentEventPublisher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class RabbitMQEventPublisher implements PaymentEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    @Value("${app.rabbitmq.exchange}")
    private String exchange;

    @Value("${app.rabbitmq.routing-key.payment-initiated}")
    private String paymentInitiatedRoutingKey;

    @Override
    public void publishPaymentInitiated(PaymentInitiatedEvent event) {
        log.info("Publishing PaymentInitiatedEvent. paymentId={}, orderId={}",
                event.getPaymentId(), event.getOrderId());
        rabbitTemplate.convertAndSend(exchange, paymentInitiatedRoutingKey, event);
        log.debug("Event published to exchange={}, routingKey={}", exchange, paymentInitiatedRoutingKey);
    }
}

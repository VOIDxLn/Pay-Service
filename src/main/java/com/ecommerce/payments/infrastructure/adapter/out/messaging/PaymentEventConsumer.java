package com.ecommerce.payments.infrastructure.adapter.out.messaging;

import com.ecommerce.payments.application.service.OrderService;
import com.ecommerce.payments.domain.event.PaymentInitiatedEvent;
import com.ecommerce.payments.domain.exception.GatewayException;
import com.ecommerce.payments.domain.model.Payment;
import com.ecommerce.payments.domain.port.out.PaymentGatewayPort;
import com.ecommerce.payments.domain.port.out.PaymentRepository;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentEventConsumer {

    private final PaymentRepository paymentRepository;
    private final OrderService orderService;
    private final PaymentGatewayPort paymentGateway;

    /**
     * Consumes PaymentInitiatedEvent from RabbitMQ.
     * Calls the payment gateway (with circuit breaker + retry) and updates order/payment state.
     */
    @RabbitListener(queues = "${app.rabbitmq.queue.payment-initiated}")
    @Transactional
    @CircuitBreaker(name = "payment-gateway", fallbackMethod = "handleGatewayFailure")
    @Retry(name = "payment-gateway")
    public void handlePaymentInitiated(PaymentInitiatedEvent event) {
        MDC.put("paymentId", event.getPaymentId().toString());
        MDC.put("orderId", event.getOrderId().toString());
        log.info("Consuming PaymentInitiatedEvent. paymentId={}, orderId={}",
                event.getPaymentId(), event.getOrderId());

        // Find the payment record
        Payment payment = paymentRepository.findById(event.getPaymentId())
                .orElseThrow(() -> new IllegalStateException(
                        "Payment not found for event: " + event.getPaymentId()));

        // Mark as PROCESSING
        payment.markAsProcessing();
        paymentRepository.save(payment);

        // Call gateway sandbox (simulated async call)
        PaymentGatewayPort.GatewayResult result = paymentGateway.processPayment(
                event.getPaymentReference(), event.getAmount(), event.getCustomerId());

        log.info("Gateway response. paymentId={}, approved={}", event.getPaymentId(), result.approved());

        // Update payment and order based on gateway result
        if (result.approved()) {
            payment.approve(result.responseBody());
            paymentRepository.save(payment);
            orderService.markOrderAsPaid(event.getOrderId());
        } else {
            payment.reject(result.responseBody());
            paymentRepository.save(payment);
            orderService.markOrderAsFailed(event.getOrderId());
        }

        MDC.remove("paymentId");
        MDC.remove("orderId");
    }

    /**
     * Fallback executed when circuit breaker is OPEN or retries are exhausted.
     */
    public void handleGatewayFailure(PaymentInitiatedEvent event, Exception ex) {
        log.error("Gateway unavailable — circuit open or retries exhausted. paymentId={}, error={}",
                event.getPaymentId(), ex.getMessage());

        paymentRepository.findById(event.getPaymentId()).ifPresent(payment -> {
            payment.markAsError("Gateway circuit open: " + ex.getMessage());
            paymentRepository.save(payment);
        });

        try {
            orderService.markOrderAsFailed(event.getOrderId());
        } catch (Exception e) {
            log.error("Failed to mark order as failed. orderId={}", event.getOrderId(), e);
        }
    }
}

package com.ecommerce.payments.application.service;

import com.ecommerce.payments.application.dto.request.InitiatePaymentRequest;
import com.ecommerce.payments.application.dto.request.WebhookPayload;
import com.ecommerce.payments.domain.event.PaymentInitiatedEvent;
import com.ecommerce.payments.domain.exception.DuplicateWebhookException;
import com.ecommerce.payments.domain.exception.OrderNotFoundException;
import com.ecommerce.payments.domain.exception.OrderNotPayableException;
import com.ecommerce.payments.domain.exception.PaymentNotFoundException;
import com.ecommerce.payments.domain.model.Order;
import com.ecommerce.payments.domain.model.Payment;
import com.ecommerce.payments.domain.port.in.GetPaymentUseCase;
import com.ecommerce.payments.domain.port.in.InitiatePaymentUseCase;
import com.ecommerce.payments.domain.port.in.ProcessWebhookUseCase;
import com.ecommerce.payments.domain.port.out.OrderRepository;
import com.ecommerce.payments.domain.port.out.PaymentEventPublisher;
import com.ecommerce.payments.domain.port.out.PaymentRepository;
import com.ecommerce.payments.domain.port.out.WebhookIdempotencyStore;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class PaymentService implements InitiatePaymentUseCase, ProcessWebhookUseCase, GetPaymentUseCase {

    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final OrderService orderService;
    private final PaymentEventPublisher eventPublisher;
    private final WebhookIdempotencyStore idempotencyStore;

    // ===== INITIATE PAYMENT =====

    @Override
    public Payment initiatePayment(InitiatePaymentRequest request) {
        MDC.put("orderId", request.getOrderId().toString());
        log.info("Initiating payment for orderId={}", request.getOrderId());

        Order order = orderRepository.findById(request.getOrderId())
                .orElseThrow(() -> new OrderNotFoundException(request.getOrderId()));

        if (!order.isPayable()) {
            log.warn("Order not payable. orderId={}, status={}", order.getId(), order.getStatus());
            throw new OrderNotPayableException(order.getId(), order.getStatus());
        }

        String paymentReference = "PAY-" + UUID.randomUUID().toString().substring(0, 18).toUpperCase();
        Payment payment = Payment.create(request.getOrderId(), paymentReference);
        Payment saved = paymentRepository.save(payment);

        MDC.put("paymentId", saved.getId().toString());
        log.info("Payment created. paymentId={}, ref={}", saved.getId(), paymentReference);

        orderService.reserveOrder(request.getOrderId());

        PaymentInitiatedEvent event = PaymentInitiatedEvent.of(
                saved.getId(), request.getOrderId(), request.getCustomerId(),
                order.getTotalAmount(), paymentReference);
        eventPublisher.publishPaymentInitiated(event);

        log.info("Payment initiated successfully. paymentId={}", saved.getId());
        MDC.remove("orderId");
        MDC.remove("paymentId");
        return saved;
    }

    // ===== PROCESS WEBHOOK =====

    @Override
    public void processWebhook(WebhookPayload payload) {
        MDC.put("webhookId", payload.getWebhookId());
        log.info("Webhook received. webhookId={}, ref={}, approved={}",
                payload.getWebhookId(), payload.getPaymentReference(), payload.getApproved());

        boolean isNew = idempotencyStore.markAsProcessed(payload.getWebhookId());
        if (!isNew) {
            log.warn("Duplicate webhook ignored. webhookId={}", payload.getWebhookId());
            throw new DuplicateWebhookException(payload.getWebhookId());
        }

        Payment payment = paymentRepository.findByPaymentReference(payload.getPaymentReference())
                .orElseThrow(() -> new PaymentNotFoundException(null));

        MDC.put("paymentId", payment.getId().toString());
        MDC.put("orderId", payment.getOrderId().toString());

        if (Boolean.TRUE.equals(payload.getApproved())) {
            payment.approve(payload.getGatewayResponse());
            paymentRepository.save(payment);
            orderService.markOrderAsPaid(payment.getOrderId());
            log.info("Webhook APPROVED. paymentId={}, orderId={}", payment.getId(), payment.getOrderId());
        } else {
            payment.reject(payload.getGatewayResponse());
            paymentRepository.save(payment);
            orderService.markOrderAsFailed(payment.getOrderId());
            log.info("Webhook REJECTED. paymentId={}, orderId={}", payment.getId(), payment.getOrderId());
        }

        MDC.remove("webhookId");
        MDC.remove("paymentId");
        MDC.remove("orderId");
    }

    // ===== GET PAYMENT =====

    @Override
    @Transactional(readOnly = true)
    public Payment getPayment(UUID paymentId) {
        log.debug("Fetching payment paymentId={}", paymentId);
        return paymentRepository.findById(paymentId)
                .orElseThrow(() -> new PaymentNotFoundException(paymentId));
    }
}

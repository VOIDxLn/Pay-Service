package com.ecommerce.payments.domain.event;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Domain event published when a payment is initiated.
 * This event is consumed by the async payment processor
 * to call the payment gateway.
 */
@Getter
@Builder
public class PaymentInitiatedEvent {

    private final UUID eventId;
    private final UUID paymentId;
    private final UUID orderId;
    private final UUID customerId;
    private final BigDecimal amount;
    private final String paymentReference;
    private final LocalDateTime occurredAt;

    public static PaymentInitiatedEvent of(UUID paymentId, UUID orderId,
                                            UUID customerId, BigDecimal amount,
                                            String paymentReference) {
        return PaymentInitiatedEvent.builder()
                .eventId(UUID.randomUUID())
                .paymentId(paymentId)
                .orderId(orderId)
                .customerId(customerId)
                .amount(amount)
                .paymentReference(paymentReference)
                .occurredAt(LocalDateTime.now())
                .build();
    }
}

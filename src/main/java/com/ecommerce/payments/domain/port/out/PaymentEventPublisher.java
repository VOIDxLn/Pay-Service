package com.ecommerce.payments.domain.port.out;

import com.ecommerce.payments.domain.event.PaymentInitiatedEvent;

/**
 * Output port: Publishes domain events to the messaging infrastructure.
 */
public interface PaymentEventPublisher {

    /**
     * Publishes a PaymentInitiated event to trigger async gateway call.
     *
     * @param event the event to publish
     */
    void publishPaymentInitiated(PaymentInitiatedEvent event);
}

package com.ecommerce.payments.domain.port.out;

import com.ecommerce.payments.domain.model.Payment;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Output port: Payment gateway integration.
 * Abstracts the external payment gateway (sandbox or real).
 */
public interface PaymentGatewayPort {

    /**
     * Sends a payment request to the gateway.
     *
     * @param paymentReference unique reference for the transaction
     * @param amount           total amount to charge
     * @param customerId       customer identifier
     * @return GatewayResult with approval status and response body
     */
    GatewayResult processPayment(String paymentReference, BigDecimal amount, UUID customerId);

    /**
     * Result from the payment gateway.
     */
    record GatewayResult(boolean approved, String responseBody) {}
}

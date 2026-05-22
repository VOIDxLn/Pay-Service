package com.ecommerce.payments.domain.model;

import lombok.Builder;
import lombok.Getter;
import lombok.ToString;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Payment — Rich Domain Entity.
 *
 * <p>Represents a payment transaction associated with an Order.
 * Tracks the lifecycle of a payment from initiation to final resolution
 * through the payment gateway.
 */
@Getter
@ToString
@Builder(toBuilder = true)
public class Payment {

    private final UUID id;
    private final UUID orderId;
    private final String paymentReference;

    private PaymentStatus paymentStatus;
    private String gatewayResponse;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // ===== FACTORY =====

    /**
     * Creates a new Payment in INITIATED state.
     *
     * @param orderId          the ID of the associated order
     * @param paymentReference unique reference from the payment gateway
     */
    public static Payment create(UUID orderId, String paymentReference) {
        LocalDateTime now = LocalDateTime.now();
        return Payment.builder()
                .id(UUID.randomUUID())
                .orderId(orderId)
                .paymentReference(paymentReference)
                .paymentStatus(PaymentStatus.INITIATED)
                .createdAt(now)
                .updatedAt(now)
                .build();
    }

    // ===== BUSINESS RULES =====

    /**
     * Marks the payment as PROCESSING (async gateway call sent).
     */
    public void markAsProcessing() {
        if (this.paymentStatus != PaymentStatus.INITIATED) {
            throw new IllegalStateException(
                    "Cannot move to PROCESSING from: " + this.paymentStatus);
        }
        this.paymentStatus = PaymentStatus.PROCESSING;
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * Marks the payment as APPROVED with gateway response.
     *
     * @param gatewayResponse raw response from payment gateway
     */
    public void approve(String gatewayResponse) {
        if (this.paymentStatus != PaymentStatus.PROCESSING && this.paymentStatus != PaymentStatus.INITIATED) {
            throw new IllegalStateException(
                    "Cannot approve payment from status: " + this.paymentStatus);
        }
        this.paymentStatus = PaymentStatus.APPROVED;
        this.gatewayResponse = gatewayResponse;
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * Marks the payment as REJECTED with gateway response.
     *
     * @param gatewayResponse raw response from payment gateway
     */
    public void reject(String gatewayResponse) {
        if (this.paymentStatus != PaymentStatus.PROCESSING && this.paymentStatus != PaymentStatus.INITIATED) {
            throw new IllegalStateException(
                    "Cannot reject payment from status: " + this.paymentStatus);
        }
        this.paymentStatus = PaymentStatus.REJECTED;
        this.gatewayResponse = gatewayResponse;
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * Marks the payment as ERROR with error details.
     *
     * @param errorMessage technical error description
     */
    public void markAsError(String errorMessage) {
        this.paymentStatus = PaymentStatus.ERROR;
        this.gatewayResponse = errorMessage;
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * Returns true if the payment has reached a final state.
     */
    public boolean isResolved() {
        return this.paymentStatus == PaymentStatus.APPROVED
                || this.paymentStatus == PaymentStatus.REJECTED
                || this.paymentStatus == PaymentStatus.ERROR;
    }
}

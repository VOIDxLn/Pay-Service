package com.ecommerce.payments.domain.model;

/**
 * Represents the lifecycle states of a Payment transaction.
 *
 * <pre>
 * INITIATED ──► PROCESSING ──► APPROVED
 *                    │
 *                    ├──► REJECTED
 *                    └──► ERROR
 * </pre>
 */
public enum PaymentStatus {

    /**
     * Payment request has been received and queued for processing.
     */
    INITIATED,

    /**
     * Payment is being processed by the gateway (async).
     */
    PROCESSING,

    /**
     * Gateway confirmed payment. Funds captured successfully.
     */
    APPROVED,

    /**
     * Gateway rejected payment (insufficient funds, invalid card, etc.).
     */
    REJECTED,

    /**
     * Technical error occurred during payment processing.
     */
    ERROR
}

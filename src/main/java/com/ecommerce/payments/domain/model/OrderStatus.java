package com.ecommerce.payments.domain.model;

/**
 * Represents the lifecycle states of an Order.
 *
 * <pre>
 * PENDING ──► RESERVED ──► PAID
 *    │             │
 *    ▼             ▼
 * CANCELLED    FAILED
 *    ▲
 *    │
 * EXPIRED (triggered by scheduler when TTL expires)
 * </pre>
 */
public enum OrderStatus {

    /**
     * Order has been created but not yet confirmed with payment intent.
     */
    PENDING,

    /**
     * A payment has been initiated. Slot/resource is temporarily reserved (Redis TTL).
     */
    RESERVED,

    /**
     * Payment was approved by gateway. Order fulfilled.
     */
    PAID,

    /**
     * Payment was rejected or gateway error occurred.
     */
    FAILED,

    /**
     * Customer or system explicitly cancelled the order.
     */
    CANCELLED,

    /**
     * Reservation TTL expired before payment was confirmed.
     */
    EXPIRED
}

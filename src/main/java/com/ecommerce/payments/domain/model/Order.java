package com.ecommerce.payments.domain.model;

import lombok.Builder;
import lombok.Getter;
import lombok.ToString;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Order — Rich Domain Entity.
 *
 * <p>Encapsulates all business rules related to order lifecycle management.
 * An Order represents a customer's purchase intent and tracks its fulfillment
 * through the payment process.
 *
 * <p>Invariants:
 * <ul>
 *   <li>totalAmount must be positive</li>
 *   <li>Only PENDING or RESERVED orders can transition to PAID</li>
 *   <li>Only PENDING or RESERVED orders can be CANCELLED</li>
 *   <li>PAID orders are terminal (immutable)</li>
 * </ul>
 */
@Getter
@ToString
@Builder(toBuilder = true)
public class Order {

    private final UUID id;
    private final UUID customerId;
    private final BigDecimal totalAmount;
    private final String description;

    private OrderStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime reservationExpiration;

    // ===== FACTORY =====

    /**
     * Creates a new Order in PENDING state.
     */
    public static Order create(UUID customerId, BigDecimal totalAmount, String description) {
        if (totalAmount == null || totalAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Order totalAmount must be positive");
        }

        LocalDateTime now = LocalDateTime.now();
        return Order.builder()
                .id(UUID.randomUUID())
                .customerId(customerId)
                .totalAmount(totalAmount)
                .description(description)
                .status(OrderStatus.PENDING)
                .createdAt(now)
                .updatedAt(now)
                .build();
    }

    // ===== BUSINESS RULES =====

    /**
     * Reserves this order, setting the reservation expiration time.
     *
     * @param expiresAt when the reservation will expire
     * @throws IllegalStateException if order is not in PENDING state
     */
    public void reserve(LocalDateTime expiresAt) {
        if (this.status != OrderStatus.PENDING) {
            throw new IllegalStateException(
                    "Cannot reserve order in status: " + this.status + ". Expected: PENDING");
        }
        this.status = OrderStatus.RESERVED;
        this.reservationExpiration = expiresAt;
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * Marks the order as PAID.
     *
     * @throws IllegalStateException if order is not in RESERVED state
     */
    public void markAsPaid() {
        if (this.status != OrderStatus.RESERVED) {
            throw new IllegalStateException(
                    "Cannot mark order as PAID from status: " + this.status + ". Expected: RESERVED");
        }
        this.status = OrderStatus.PAID;
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * Marks the order as FAILED due to payment rejection.
     *
     * @throws IllegalStateException if order is not in RESERVED state
     */
    public void markAsFailed() {
        if (this.status != OrderStatus.RESERVED) {
            throw new IllegalStateException(
                    "Cannot mark order as FAILED from status: " + this.status + ". Expected: RESERVED");
        }
        this.status = OrderStatus.FAILED;
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * Cancels the order. Only allowed from PENDING or RESERVED states.
     *
     * @throws IllegalStateException if order is in a terminal state
     */
    public void cancel() {
        if (this.status == OrderStatus.PAID) {
            throw new IllegalStateException("Cannot cancel a PAID order");
        }
        if (this.status == OrderStatus.CANCELLED || this.status == OrderStatus.EXPIRED) {
            throw new IllegalStateException("Order is already in terminal state: " + this.status);
        }
        this.status = OrderStatus.CANCELLED;
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * Expires the order when reservation TTL is exceeded.
     *
     * @throws IllegalStateException if order is not in RESERVED state
     */
    public void expire() {
        if (this.status != OrderStatus.RESERVED && this.status != OrderStatus.PENDING) {
            throw new IllegalStateException(
                    "Cannot expire order in status: " + this.status);
        }
        this.status = OrderStatus.EXPIRED;
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * Returns true if the order can accept a payment initiation.
     */
    public boolean isPayable() {
        return this.status == OrderStatus.PENDING;
    }

    /**
     * Returns true if the order is in a terminal state (no further transitions possible).
     */
    public boolean isTerminal() {
        return this.status == OrderStatus.PAID
                || this.status == OrderStatus.CANCELLED
                || this.status == OrderStatus.EXPIRED;
    }
}

package com.ecommerce.payments.domain.port.out;

import java.time.Duration;
import java.util.UUID;

/**
 * Output port: Temporary order reservation management using Redis.
 * Supports TTL-based expiration for slot/resource reservations.
 */
public interface OrderReservationCache {

    /**
     * Creates a reservation for an order with the given TTL.
     *
     * @param orderId    the order being reserved
     * @param ttl        how long the reservation is valid
     */
    void reserve(UUID orderId, Duration ttl);

    /**
     * Releases the reservation for an order.
     *
     * @param orderId the order whose reservation to release
     */
    void release(UUID orderId);

    /**
     * Checks if a reservation exists for the given order.
     *
     * @param orderId the order ID to check
     * @return true if reservation is still active
     */
    boolean exists(UUID orderId);
}

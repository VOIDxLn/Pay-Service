package com.ecommerce.payments.domain.port.out;

import com.ecommerce.payments.domain.model.Order;
import com.ecommerce.payments.domain.model.OrderStatus;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Output port: Order persistence operations.
 */
public interface OrderRepository {

    Order save(Order order);

    Optional<Order> findById(UUID orderId);

    /**
     * Find all orders that are RESERVED and whose reservation has expired.
     */
    List<Order> findExpiredReservations(LocalDateTime now, OrderStatus status);
}

package com.ecommerce.payments.domain.event;

import com.ecommerce.payments.domain.model.OrderStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Domain event published when an Order's status changes.
 * Consumed internally to synchronize order state after payment resolution.
 */
@Getter
@Builder
public class OrderStatusChangedEvent {

    private final UUID eventId;
    private final UUID orderId;
    private final OrderStatus previousStatus;
    private final OrderStatus newStatus;
    private final String reason;
    private final LocalDateTime occurredAt;

    public static OrderStatusChangedEvent of(UUID orderId, OrderStatus previousStatus,
                                              OrderStatus newStatus, String reason) {
        return OrderStatusChangedEvent.builder()
                .eventId(UUID.randomUUID())
                .orderId(orderId)
                .previousStatus(previousStatus)
                .newStatus(newStatus)
                .reason(reason)
                .occurredAt(LocalDateTime.now())
                .build();
    }
}

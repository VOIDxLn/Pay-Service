package com.ecommerce.payments.infrastructure.adapter.out.persistence.adapter;

import com.ecommerce.payments.domain.model.Order;
import com.ecommerce.payments.domain.model.OrderStatus;
import com.ecommerce.payments.domain.port.out.OrderRepository;
import com.ecommerce.payments.infrastructure.adapter.out.persistence.entity.OrderEntity;
import com.ecommerce.payments.infrastructure.adapter.out.persistence.repository.OrderJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class OrderRepositoryAdapter implements OrderRepository {

    private final OrderJpaRepository jpaRepository;

    @Override
    public Order save(Order order) {
        OrderEntity entity = toEntity(order);
        return toDomain(jpaRepository.save(entity));
    }

    @Override
    public Optional<Order> findById(UUID orderId) {
        return jpaRepository.findById(orderId).map(this::toDomain);
    }

    @Override
    public List<Order> findExpiredReservations(LocalDateTime now, OrderStatus status) {
        return jpaRepository.findExpiredReservations(now, status)
                .stream()
                .map(this::toDomain)
                .collect(Collectors.toList());
    }

    // ── Mapping ──────────────────────────────────────────────────────────────

    private OrderEntity toEntity(Order o) {
        return OrderEntity.builder()
                .id(o.getId())
                .customerId(o.getCustomerId())
                .totalAmount(o.getTotalAmount())
                .description(o.getDescription())
                .status(o.getStatus())
                .createdAt(o.getCreatedAt())
                .updatedAt(o.getUpdatedAt())
                .reservationExpiration(o.getReservationExpiration())
                .build();
    }

    private Order toDomain(OrderEntity e) {
        return Order.builder()
                .id(e.getId())
                .customerId(e.getCustomerId())
                .totalAmount(e.getTotalAmount())
                .description(e.getDescription())
                .status(e.getStatus())
                .createdAt(e.getCreatedAt())
                .updatedAt(e.getUpdatedAt())
                .reservationExpiration(e.getReservationExpiration())
                .build();
    }
}

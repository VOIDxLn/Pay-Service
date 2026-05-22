package com.ecommerce.payments.application.service;

import com.ecommerce.payments.application.dto.request.CreateOrderRequest;
import com.ecommerce.payments.domain.exception.OrderNotFoundException;
import com.ecommerce.payments.domain.model.Order;
import com.ecommerce.payments.domain.model.OrderStatus;
import com.ecommerce.payments.domain.port.in.CancelOrderUseCase;
import com.ecommerce.payments.domain.port.in.CreateOrderUseCase;
import com.ecommerce.payments.domain.port.in.GetOrderUseCase;
import com.ecommerce.payments.domain.port.out.OrderRepository;
import com.ecommerce.payments.domain.port.out.OrderReservationCache;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class OrderService implements CreateOrderUseCase, GetOrderUseCase, CancelOrderUseCase {

    private final OrderRepository orderRepository;
    private final OrderReservationCache reservationCache;

    @Value("${app.payment.reservation-ttl-minutes:15}")
    private int reservationTtlMinutes;

    // ===== CREATE ORDER =====

    @Override
    public Order createOrder(CreateOrderRequest request) {
        log.info("Creating order customerId={}, amount={}", request.getCustomerId(), request.getTotalAmount());
        Order order = Order.create(request.getCustomerId(), request.getTotalAmount(), request.getDescription());
        Order saved = orderRepository.save(order);
        MDC.put("orderId", saved.getId().toString());
        log.info("Order created. orderId={}, status={}", saved.getId(), saved.getStatus());
        MDC.remove("orderId");
        return saved;
    }

    // ===== GET ORDER =====

    @Override
    @Transactional(readOnly = true)
    public Order getOrder(UUID orderId) {
        log.debug("Fetching order orderId={}", orderId);
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException(orderId));
    }

    // ===== CANCEL ORDER =====

    @Override
    public Order cancelOrder(UUID orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException(orderId));
        MDC.put("orderId", orderId.toString());
        log.info("Cancelling order orderId={}, status={}", orderId, order.getStatus());
        order.cancel();
        reservationCache.release(orderId);
        Order saved = orderRepository.save(order);
        log.info("Order cancelled. orderId={}", orderId);
        MDC.remove("orderId");
        return saved;
    }

    // ===== INTERNAL HELPERS (called by PaymentService) =====

    public Order reserveOrder(UUID orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException(orderId));
        LocalDateTime expiresAt = LocalDateTime.now().plusMinutes(reservationTtlMinutes);
        order.reserve(expiresAt);
        reservationCache.reserve(orderId, Duration.ofMinutes(reservationTtlMinutes));
        Order saved = orderRepository.save(order);
        log.info("Order reserved. orderId={}, expiresAt={}", orderId, expiresAt);
        return saved;
    }

    public Order markOrderAsPaid(UUID orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException(orderId));
        order.markAsPaid();
        reservationCache.release(orderId);
        Order saved = orderRepository.save(order);
        log.info("Order marked PAID. orderId={}", orderId);
        return saved;
    }

    public Order markOrderAsFailed(UUID orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException(orderId));
        order.markAsFailed();
        reservationCache.release(orderId);
        Order saved = orderRepository.save(order);
        log.info("Order marked FAILED. orderId={}", orderId);
        return saved;
    }

    public void expireStaleOrders() {
        List<Order> expired = orderRepository.findExpiredReservations(LocalDateTime.now(), OrderStatus.RESERVED);
        if (expired.isEmpty()) {
            log.debug("No expired orders found.");
            return;
        }
        log.info("Expiring {} order(s)", expired.size());
        expired.forEach(order -> {
            try {
                order.expire();
                reservationCache.release(order.getId());
                orderRepository.save(order);
                log.info("Order expired. orderId={}", order.getId());
            } catch (Exception e) {
                log.error("Failed to expire order orderId={}. Error: {}", order.getId(), e.getMessage());
            }
        });
    }
}

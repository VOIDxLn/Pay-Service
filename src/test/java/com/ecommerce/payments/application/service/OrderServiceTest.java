package com.ecommerce.payments.application.service;

import com.ecommerce.payments.application.dto.request.CreateOrderRequest;
import com.ecommerce.payments.domain.exception.OrderNotFoundException;
import com.ecommerce.payments.domain.model.Order;
import com.ecommerce.payments.domain.model.OrderStatus;
import com.ecommerce.payments.domain.port.out.OrderRepository;
import com.ecommerce.payments.domain.port.out.OrderReservationCache;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("OrderService Unit Tests")
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private OrderReservationCache reservationCache;

    @InjectMocks
    private OrderService orderService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(orderService, "reservationTtlMinutes", 15);
    }

    // ── createOrder ───────────────────────────────────────────────────────────

    @Nested
    @DisplayName("createOrder()")
    class CreateOrder {

        @Test
        @DisplayName("should create order in PENDING state")
        void shouldCreateOrderInPendingState() {
            CreateOrderRequest request = CreateOrderRequest.builder()
                    .customerId(UUID.randomUUID())
                    .totalAmount(new BigDecimal("100.00"))
                    .description("Test order")
                    .build();

            when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

            Order result = orderService.createOrder(request);

            assertThat(result).isNotNull();
            assertThat(result.getStatus()).isEqualTo(OrderStatus.PENDING);
            assertThat(result.getTotalAmount()).isEqualByComparingTo("100.00");
            assertThat(result.getId()).isNotNull();
            verify(orderRepository).save(any(Order.class));
        }

        @Test
        @DisplayName("should reject order with zero amount")
        void shouldRejectZeroAmount() {
            assertThatThrownBy(() ->
                    Order.create(UUID.randomUUID(), BigDecimal.ZERO, "bad order"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("totalAmount must be positive");
        }
    }

    // ── getOrder ──────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("getOrder()")
    class GetOrder {

        @Test
        @DisplayName("should return order when found")
        void shouldReturnOrder() {
            UUID orderId = UUID.randomUUID();
            Order order = Order.create(UUID.randomUUID(), new BigDecimal("50.00"), "test");
            when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));

            Order result = orderService.getOrder(orderId);

            assertThat(result).isEqualTo(order);
        }

        @Test
        @DisplayName("should throw OrderNotFoundException when not found")
        void shouldThrowWhenNotFound() {
            UUID orderId = UUID.randomUUID();
            when(orderRepository.findById(orderId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> orderService.getOrder(orderId))
                    .isInstanceOf(OrderNotFoundException.class)
                    .hasMessageContaining(orderId.toString());
        }
    }

    // ── cancelOrder ───────────────────────────────────────────────────────────

    @Nested
    @DisplayName("cancelOrder()")
    class CancelOrder {

        @Test
        @DisplayName("should cancel a PENDING order")
        void shouldCancelPendingOrder() {
            UUID orderId = UUID.randomUUID();
            Order order = Order.create(UUID.randomUUID(), new BigDecimal("75.00"), "test");
            when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));
            when(orderRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            Order result = orderService.cancelOrder(orderId);

            assertThat(result.getStatus()).isEqualTo(OrderStatus.CANCELLED);
            verify(reservationCache).release(orderId);
        }

        @Test
        @DisplayName("should throw when trying to cancel a PAID order")
        void shouldNotCancelPaidOrder() {
            UUID orderId = UUID.randomUUID();
            Order order = Order.create(UUID.randomUUID(), new BigDecimal("75.00"), "test");
            order.reserve(java.time.LocalDateTime.now().plusMinutes(15));
            order.markAsPaid();
            when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));

            assertThatThrownBy(() -> orderService.cancelOrder(orderId))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("PAID");
        }
    }
}

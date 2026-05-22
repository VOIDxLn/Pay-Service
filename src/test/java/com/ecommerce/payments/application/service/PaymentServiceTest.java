package com.ecommerce.payments.application.service;

import com.ecommerce.payments.application.dto.request.InitiatePaymentRequest;
import com.ecommerce.payments.domain.exception.OrderNotPayableException;
import com.ecommerce.payments.domain.model.Order;
import com.ecommerce.payments.domain.model.OrderStatus;
import com.ecommerce.payments.domain.model.Payment;
import com.ecommerce.payments.domain.model.PaymentStatus;
import com.ecommerce.payments.domain.port.out.OrderRepository;
import com.ecommerce.payments.domain.port.out.PaymentEventPublisher;
import com.ecommerce.payments.domain.port.out.PaymentRepository;
import com.ecommerce.payments.domain.port.out.WebhookIdempotencyStore;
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
@DisplayName("PaymentService Unit Tests")
class PaymentServiceTest {

    @Mock private PaymentRepository paymentRepository;
    @Mock private OrderRepository orderRepository;
    @Mock private OrderService orderService;
    @Mock private PaymentEventPublisher eventPublisher;
    @Mock private WebhookIdempotencyStore idempotencyStore;

    @InjectMocks
    private PaymentService paymentService;

    private Order pendingOrder;

    @BeforeEach
    void setUp() {
        pendingOrder = Order.create(UUID.randomUUID(), new BigDecimal("200.00"), "Test");
    }

    // ── initiatePayment ───────────────────────────────────────────────────────

    @Nested
    @DisplayName("initiatePayment()")
    class InitiatePayment {

        @Test
        @DisplayName("should create payment in INITIATED state for a PENDING order")
        void shouldInitiatePaymentForPendingOrder() {
            InitiatePaymentRequest request = InitiatePaymentRequest.builder()
                    .orderId(pendingOrder.getId())
                    .customerId(pendingOrder.getCustomerId())
                    .build();

            when(orderRepository.findById(pendingOrder.getId())).thenReturn(Optional.of(pendingOrder));
            when(paymentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
            when(orderService.reserveOrder(any())).thenReturn(pendingOrder);

            Payment result = paymentService.initiatePayment(request);

            assertThat(result).isNotNull();
            assertThat(result.getPaymentStatus()).isEqualTo(PaymentStatus.INITIATED);
            assertThat(result.getPaymentReference()).startsWith("PAY-");
            verify(eventPublisher).publishPaymentInitiated(any());
            verify(orderService).reserveOrder(pendingOrder.getId());
        }

        @Test
        @DisplayName("should throw OrderNotPayableException for non-PENDING order")
        void shouldRejectNonPendingOrder() {
            // Simulate a CANCELLED order
            pendingOrder.cancel();
            InitiatePaymentRequest request = InitiatePaymentRequest.builder()
                    .orderId(pendingOrder.getId())
                    .customerId(UUID.randomUUID())
                    .build();

            when(orderRepository.findById(pendingOrder.getId())).thenReturn(Optional.of(pendingOrder));

            assertThatThrownBy(() -> paymentService.initiatePayment(request))
                    .isInstanceOf(OrderNotPayableException.class)
                    .hasMessageContaining("CANCELLED");

            verifyNoInteractions(paymentRepository, eventPublisher);
        }
    }

    // ── getPayment ────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("getPayment()")
    class GetPayment {

        @Test
        @DisplayName("should return payment when found")
        void shouldReturnPayment() {
            Payment payment = Payment.create(UUID.randomUUID(), "PAY-REF-001");
            when(paymentRepository.findById(payment.getId())).thenReturn(Optional.of(payment));

            Payment result = paymentService.getPayment(payment.getId());

            assertThat(result).isEqualTo(payment);
        }
    }
}

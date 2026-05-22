package com.ecommerce.payments.domain.port.out;

import com.ecommerce.payments.domain.model.Payment;

import java.util.Optional;
import java.util.UUID;

/**
 * Output port: Payment persistence operations.
 */
public interface PaymentRepository {

    Payment save(Payment payment);

    Optional<Payment> findById(UUID paymentId);

    Optional<Payment> findByPaymentReference(String paymentReference);
}

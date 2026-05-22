package com.ecommerce.payments.domain.port.in;

import com.ecommerce.payments.domain.model.Payment;

import java.util.UUID;

public interface GetPaymentUseCase {
    Payment getPayment(UUID paymentId);
}

package com.ecommerce.payments.domain.port.in;

import com.ecommerce.payments.application.dto.request.InitiatePaymentRequest;
import com.ecommerce.payments.domain.model.Payment;

public interface InitiatePaymentUseCase {
    Payment initiatePayment(InitiatePaymentRequest request);
}

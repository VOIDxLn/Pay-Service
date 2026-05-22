package com.ecommerce.payments.domain.port.in;

import com.ecommerce.payments.application.dto.request.CreateOrderRequest;
import com.ecommerce.payments.domain.model.Order;

public interface CreateOrderUseCase {
    Order createOrder(CreateOrderRequest request);
}

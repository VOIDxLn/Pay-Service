package com.ecommerce.payments.domain.port.in;

import com.ecommerce.payments.domain.model.Order;

import java.util.UUID;

public interface GetOrderUseCase {
    Order getOrder(UUID orderId);
}

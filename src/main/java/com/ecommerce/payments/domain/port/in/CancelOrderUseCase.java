package com.ecommerce.payments.domain.port.in;

import com.ecommerce.payments.domain.model.Order;

import java.util.UUID;

public interface CancelOrderUseCase {
    Order cancelOrder(UUID orderId);
}

package com.ecommerce.payments.domain.exception;

import com.ecommerce.payments.domain.model.OrderStatus;

import java.util.UUID;

public class OrderNotPayableException extends RuntimeException {

    public OrderNotPayableException(UUID orderId, OrderStatus currentStatus) {
        super("Order " + orderId + " cannot be paid. Current status: " + currentStatus
                + ". Order must be in PENDING state.");
    }
}

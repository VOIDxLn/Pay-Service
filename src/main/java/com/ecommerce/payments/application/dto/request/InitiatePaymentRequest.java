package com.ecommerce.payments.application.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Getter;
import lombok.extern.jackson.Jacksonized;

import java.util.UUID;

/**
 * Request DTO to initiate a payment for an existing order.
 */
@Getter
@Builder
@Jacksonized
@Schema(description = "Request to initiate an asynchronous payment for an order")
public class InitiatePaymentRequest {

    @NotNull(message = "orderId is required")
    @Schema(description = "UUID of the order to pay", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
    private final UUID orderId;

    @NotNull(message = "customerId is required")
    @Schema(description = "UUID of the customer making the payment", example = "550e8400-e29b-41d4-a716-446655440000")
    private final UUID customerId;
}

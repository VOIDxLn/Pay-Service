package com.ecommerce.payments.application.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import lombok.Builder;
import lombok.Getter;
import lombok.extern.jackson.Jacksonized;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Request DTO for creating a new order.
 */
@Getter
@Builder
@Jacksonized
@Schema(description = "Request to create a new order")
public class CreateOrderRequest {

    @NotNull(message = "customerId is required")
    @Schema(description = "UUID of the customer placing the order", example = "550e8400-e29b-41d4-a716-446655440000")
    private final UUID customerId;

    @NotNull(message = "totalAmount is required")
    @DecimalMin(value = "0.01", message = "totalAmount must be greater than 0")
    @Digits(integer = 10, fraction = 2, message = "totalAmount must have at most 2 decimal places")
    @Schema(description = "Total amount for the order", example = "150.00")
    private final BigDecimal totalAmount;

    @NotBlank(message = "description is required")
    @Size(min = 3, max = 255, message = "description must be between 3 and 255 characters")
    @Schema(description = "Short description of what is being purchased", example = "VIP Concert Ticket - Row A")
    private final String description;
}

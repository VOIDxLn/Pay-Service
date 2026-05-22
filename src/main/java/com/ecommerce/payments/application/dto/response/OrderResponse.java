package com.ecommerce.payments.application.dto.response;

import com.ecommerce.payments.domain.model.OrderStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Response DTO representing an Order's current state.
 */
@Getter
@Builder
@Schema(description = "Order information and current status")
public class OrderResponse {

    @Schema(description = "Unique order identifier", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
    private final UUID id;

    @Schema(description = "Customer identifier", example = "550e8400-e29b-41d4-a716-446655440000")
    private final UUID customerId;

    @Schema(description = "Total order amount", example = "150.00")
    private final BigDecimal totalAmount;

    @Schema(description = "Order description", example = "VIP Concert Ticket - Row A")
    private final String description;

    @Schema(description = "Current order status", example = "RESERVED")
    private final OrderStatus status;

    @Schema(description = "Order creation timestamp")
    private final LocalDateTime createdAt;

    @Schema(description = "Last update timestamp")
    private final LocalDateTime updatedAt;

    @Schema(description = "When the reservation expires (null if not RESERVED)")
    private final LocalDateTime reservationExpiration;
}

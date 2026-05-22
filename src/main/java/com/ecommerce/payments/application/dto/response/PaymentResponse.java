package com.ecommerce.payments.application.dto.response;

import com.ecommerce.payments.domain.model.PaymentStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Response DTO representing a Payment transaction.
 */
@Getter
@Builder
@Schema(description = "Payment transaction information and status")
public class PaymentResponse {

    @Schema(description = "Unique payment identifier", example = "c56a4180-65aa-42ec-a945-5fd21dec0538")
    private final UUID id;

    @Schema(description = "ID of the associated order", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
    private final UUID orderId;

    @Schema(description = "Unique payment reference used with gateway", example = "PAY-550e8400-e29b")
    private final String paymentReference;

    @Schema(description = "Current payment status", example = "INITIATED")
    private final PaymentStatus paymentStatus;

    @Schema(description = "Raw gateway response (populated after webhook)", example = "{\"code\":\"00\",\"message\":\"Approved\"}")
    private final String gatewayResponse;

    @Schema(description = "When the payment was created")
    private final LocalDateTime createdAt;

    @Schema(description = "Last update timestamp")
    private final LocalDateTime updatedAt;
}

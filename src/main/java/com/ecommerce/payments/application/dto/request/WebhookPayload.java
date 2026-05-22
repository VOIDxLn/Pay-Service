package com.ecommerce.payments.application.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Getter;
import lombok.extern.jackson.Jacksonized;

/**
 * Webhook payload received from the payment gateway after processing.
 * Must include a unique webhookId for idempotency enforcement.
 */
@Getter
@Builder
@Jacksonized
@Schema(description = "Webhook callback payload from the payment gateway")
public class WebhookPayload {

    @NotBlank(message = "webhookId is required for idempotency")
    @Schema(description = "Unique ID of this webhook delivery (for idempotency)", example = "whk_abc123")
    private final String webhookId;

    @NotBlank(message = "paymentReference is required")
    @Schema(description = "Payment reference generated when payment was initiated", example = "PAY-550e8400-e29b")
    private final String paymentReference;

    @NotNull(message = "approved status is required")
    @Schema(description = "Whether the payment was approved by the gateway", example = "true")
    private final Boolean approved;

    @Schema(description = "Raw response body from the gateway", example = "{\"code\":\"00\",\"message\":\"Approved\"}")
    private final String gatewayResponse;
}

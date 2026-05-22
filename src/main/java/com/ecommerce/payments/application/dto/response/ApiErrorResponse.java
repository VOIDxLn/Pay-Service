package com.ecommerce.payments.application.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Standardized API error response.
 * All errors return this format for consistency.
 */
@Getter
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Standard API error response")
public class ApiErrorResponse {

    @Schema(description = "HTTP status code", example = "404")
    private final int status;

    @Schema(description = "Short error code", example = "ORDER_NOT_FOUND")
    private final String error;

    @Schema(description = "Human-readable error message", example = "Order not found with ID: 3fa85f64...")
    private final String message;

    @Schema(description = "Request path that caused the error", example = "/api/orders/3fa85f64")
    private final String path;

    @Schema(description = "Timestamp of the error")
    private final LocalDateTime timestamp;

    @Schema(description = "Validation field errors (only for 400 responses)")
    private final List<FieldError> fieldErrors;

    @Getter
    @Builder
    public static class FieldError {
        private final String field;
        private final String message;
        private final Object rejectedValue;
    }
}

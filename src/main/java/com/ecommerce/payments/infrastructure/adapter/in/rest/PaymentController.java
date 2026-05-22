package com.ecommerce.payments.infrastructure.adapter.in.rest;

import com.ecommerce.payments.application.dto.request.InitiatePaymentRequest;
import com.ecommerce.payments.application.dto.request.WebhookPayload;
import com.ecommerce.payments.application.dto.response.ApiErrorResponse;
import com.ecommerce.payments.application.dto.response.PaymentResponse;
import com.ecommerce.payments.application.mapper.PaymentMapper;
import com.ecommerce.payments.domain.exception.DuplicateWebhookException;
import com.ecommerce.payments.domain.model.Payment;
import com.ecommerce.payments.domain.port.in.GetPaymentUseCase;
import com.ecommerce.payments.domain.port.in.InitiatePaymentUseCase;
import com.ecommerce.payments.domain.port.in.ProcessWebhookUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
@Tag(name = "Payments", description = "Payment operations and gateway webhook handling")
public class PaymentController {

    private final InitiatePaymentUseCase initiatePaymentUseCase;
    private final ProcessWebhookUseCase processWebhookUseCase;
    private final GetPaymentUseCase getPaymentUseCase;
    private final PaymentMapper paymentMapper;

    @Operation(summary = "Initiate a payment",
            description = "Initiates async payment via RabbitMQ. Poll GET /api/payments/{id} for result.")
    @ApiResponses({
            @ApiResponse(responseCode = "202", description = "Payment initiated — processing asynchronously"),
            @ApiResponse(responseCode = "404", description = "Order not found",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Order not in payable state",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PostMapping
    public ResponseEntity<PaymentResponse> initiatePayment(@Valid @RequestBody InitiatePaymentRequest request) {
        log.info("POST /api/payments — orderId={}", request.getOrderId());
        Payment payment = initiatePaymentUseCase.initiatePayment(request);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(paymentMapper.toResponse(payment));
    }

    @Operation(summary = "Receive payment gateway webhook",
            description = "Idempotent: duplicate webhookIds are safely ignored.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Webhook processed"),
            @ApiResponse(responseCode = "400", description = "Invalid payload",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PostMapping("/webhook")
    public ResponseEntity<Void> handleWebhook(@Valid @RequestBody WebhookPayload payload) {
        log.info("POST /api/payments/webhook — webhookId={}", payload.getWebhookId());
        try {
            processWebhookUseCase.processWebhook(payload);
        } catch (DuplicateWebhookException e) {
            log.warn("Duplicate webhook acknowledged. webhookId={}", payload.getWebhookId());
        }
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "Get payment by ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Payment found"),
            @ApiResponse(responseCode = "404", description = "Payment not found",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @GetMapping("/{id}")
    public ResponseEntity<PaymentResponse> getPayment(@PathVariable UUID id) {
        log.debug("GET /api/payments/{}", id);
        return ResponseEntity.ok(paymentMapper.toResponse(getPaymentUseCase.getPayment(id)));
    }
}

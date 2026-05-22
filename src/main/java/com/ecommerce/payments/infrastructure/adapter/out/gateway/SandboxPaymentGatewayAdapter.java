package com.ecommerce.payments.infrastructure.adapter.out.gateway;

import com.ecommerce.payments.domain.exception.GatewayException;
import com.ecommerce.payments.domain.port.out.PaymentGatewayPort;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * Sandbox implementation of the payment gateway.
 * Simulates realistic behavior: configurable delay, random failures, and success/rejection responses.
 */
@Slf4j
@Component
public class SandboxPaymentGatewayAdapter implements PaymentGatewayPort {

    @Value("${app.payment.gateway-simulate-delay-ms:2000}")
    private long simulateDelayMs;

    @Value("${app.payment.gateway-failure-rate:0.1}")
    private double failureRate;

    private final Random random = new Random();

    @Override
    public GatewayResult processPayment(String paymentReference, BigDecimal amount, UUID customerId) {
        log.info("[SANDBOX] Processing payment. ref={}, amount={}, customerId={}",
                paymentReference, amount, customerId);

        simulateNetworkDelay();

        // Simulate random gateway errors (circuit breaker trigger)
        if (random.nextDouble() < failureRate) {
            log.warn("[SANDBOX] Simulating gateway connection error. ref={}", paymentReference);
            throw new GatewayException("Sandbox gateway connection timeout for ref: " + paymentReference);
        }

        // Simulate business rejection (e.g. 10% rejection rate)
        boolean isRejected = random.nextDouble() < 0.10;

        if (isRejected) {
            String response = buildResponse("REJECTED", "51", "Insufficient funds", paymentReference);
            log.info("[SANDBOX] Payment REJECTED by gateway. ref={}", paymentReference);
            return new GatewayResult(false, response);
        }

        String response = buildResponse("APPROVED", "00", "Transaction approved", paymentReference);
        log.info("[SANDBOX] Payment APPROVED by gateway. ref={}", paymentReference);
        return new GatewayResult(true, response);
    }

    private void simulateNetworkDelay() {
        try {
            // Add ±20% jitter to simulate real network conditions
            long jitter = (long) (simulateDelayMs * 0.2);
            long delay = simulateDelayMs + (random.nextLong() % jitter);
            TimeUnit.MILLISECONDS.sleep(Math.max(100, delay));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new GatewayException("Gateway call interrupted");
        }
    }

    private String buildResponse(String status, String code, String message, String ref) {
        return String.format(
                "{\"status\":\"%s\",\"code\":\"%s\",\"message\":\"%s\",\"reference\":\"%s\",\"processedAt\":\"%s\"}",
                status, code, message, ref, LocalDateTime.now()
        );
    }
}

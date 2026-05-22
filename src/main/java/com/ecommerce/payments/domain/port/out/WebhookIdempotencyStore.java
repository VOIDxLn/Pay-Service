package com.ecommerce.payments.domain.port.out;

/**
 * Output port: Webhook idempotency enforcement using Redis.
 * Prevents processing duplicate webhook callbacks from the payment gateway.
 */
public interface WebhookIdempotencyStore {

    /**
     * Attempts to mark a webhook as processed.
     *
     * @param webhookId unique ID of the incoming webhook
     * @return true if this is the FIRST time we see this webhookId (safe to process),
     *         false if already processed (duplicate — should be ignored)
     */
    boolean markAsProcessed(String webhookId);
}

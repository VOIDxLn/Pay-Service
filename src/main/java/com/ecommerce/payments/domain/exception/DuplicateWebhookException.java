package com.ecommerce.payments.domain.exception;

public class DuplicateWebhookException extends RuntimeException {

    public DuplicateWebhookException(String webhookId) {
        super("Duplicate webhook received. ID: " + webhookId + " — already processed. Ignoring.");
    }
}

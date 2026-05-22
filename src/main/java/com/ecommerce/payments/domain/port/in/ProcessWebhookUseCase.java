package com.ecommerce.payments.domain.port.in;

import com.ecommerce.payments.application.dto.request.WebhookPayload;

public interface ProcessWebhookUseCase {
    void processWebhook(WebhookPayload payload);
}

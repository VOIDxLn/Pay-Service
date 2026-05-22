package com.ecommerce.payments.infrastructure.adapter.out.cache;

import com.ecommerce.payments.domain.port.out.WebhookIdempotencyStore;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Slf4j
@Component
@RequiredArgsConstructor
public class RedisWebhookIdempotencyAdapter implements WebhookIdempotencyStore {

    private static final String KEY_PREFIX = "webhook:processed:";
    // Keep idempotency keys for 24h to safely ignore retries
    private static final Duration TTL = Duration.ofHours(24);

    private final StringRedisTemplate redisTemplate;

    /**
     * Returns true if this is the FIRST time we see this webhookId (safe to process).
     * Uses Redis SET NX (set if not exists) for atomic idempotency check.
     */
    @Override
    public boolean markAsProcessed(String webhookId) {
        String key = KEY_PREFIX + webhookId;
        Boolean isNew = redisTemplate.opsForValue().setIfAbsent(key, "1", TTL);
        log.debug("Webhook idempotency check. webhookId={}, isNew={}", webhookId, isNew);
        return Boolean.TRUE.equals(isNew);
    }
}

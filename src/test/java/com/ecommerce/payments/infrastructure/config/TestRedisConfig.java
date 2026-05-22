package com.ecommerce.payments.infrastructure.config;

import com.ecommerce.payments.domain.port.out.OrderReservationCache;
import com.ecommerce.payments.domain.port.out.WebhookIdempotencyStore;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Test configuration that replaces Redis adapters with in-memory implementations.
 * Activated automatically when @ActiveProfiles("test") is used.
 */
@TestConfiguration
@Profile("test")
public class TestRedisConfig {

    @Bean
    @Primary
    public OrderReservationCache inMemoryReservationCache() {
        return new OrderReservationCache() {
            private final Map<UUID, Boolean> cache = new ConcurrentHashMap<>();

            @Override public void reserve(UUID orderId, Duration ttl) { cache.put(orderId, true); }
            @Override public void release(UUID orderId) { cache.remove(orderId); }
            @Override public boolean exists(UUID orderId) { return cache.containsKey(orderId); }
        };
    }

    @Bean
    @Primary
    public WebhookIdempotencyStore inMemoryIdempotencyStore() {
        return new WebhookIdempotencyStore() {
            private final Map<String, Boolean> processed = new ConcurrentHashMap<>();

            @Override
            public boolean markAsProcessed(String webhookId) {
                return processed.putIfAbsent(webhookId, true) == null;
            }
        };
    }
}

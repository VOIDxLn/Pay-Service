package com.ecommerce.payments.infrastructure.adapter.out.cache;

import com.ecommerce.payments.domain.port.out.OrderReservationCache;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class RedisOrderReservationAdapter implements OrderReservationCache {

    private static final String KEY_PREFIX = "order:reservation:";

    private final StringRedisTemplate redisTemplate;

    @Override
    public void reserve(UUID orderId, Duration ttl) {
        String key = KEY_PREFIX + orderId;
        redisTemplate.opsForValue().set(key, "RESERVED", ttl);
        log.debug("Reservation created in Redis. orderId={}, ttl={}", orderId, ttl);
    }

    @Override
    public void release(UUID orderId) {
        String key = KEY_PREFIX + orderId;
        Boolean deleted = redisTemplate.delete(key);
        log.debug("Reservation released from Redis. orderId={}, deleted={}", orderId, deleted);
    }

    @Override
    public boolean exists(UUID orderId) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(KEY_PREFIX + orderId));
    }
}

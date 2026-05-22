package com.ecommerce.payments.infrastructure.scheduler;

import com.ecommerce.payments.application.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Scheduler that periodically checks for expired order reservations.
 * Runs every minute and transitions RESERVED orders whose TTL has elapsed to EXPIRED state.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderExpirationScheduler {

    private final OrderService orderService;

    @Scheduled(cron = "${app.scheduler.expiration-cron:0 * * * * *}")
    public void expireStaleOrders() {
        log.debug("Running order expiration scheduler...");
        try {
            orderService.expireStaleOrders();
        } catch (Exception e) {
            log.error("Error during order expiration job: {}", e.getMessage(), e);
        }
    }
}

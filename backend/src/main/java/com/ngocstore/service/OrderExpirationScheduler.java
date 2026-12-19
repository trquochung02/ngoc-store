package com.ngocstore.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Periodically checks for expired unpaid orders (past 15 minutes)
 * and releases reserved stock back to the catalog.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class OrderExpirationScheduler {

    private final OrderService orderService;

    @Scheduled(fixedDelay = 60000)
    public void releaseExpiredReservations() {
        try {
            int expiredCount = orderService.expireUnpaidOrders();
            if (expiredCount > 0) {
                log.info("OrderExpirationScheduler: Released stock for {} expired order(s).", expiredCount);
            }
        } catch (Exception e) {
            log.error("Error in OrderExpirationScheduler", e);
        }
    }
}

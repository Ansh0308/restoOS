package com.restoos.service.event;

import java.time.Instant;

/**
 * Published after transaction commit when a waiter marks claimed item(s) SERVED (WTR-05).
 */
public record DeliveryCompletedEvent(
        Long deliveryClaimId,
        Long orderId,
        Long orderItemId,
        Long tableSessionId,
        Long servedByWaiterId,
        Instant occurredAt
) {
}

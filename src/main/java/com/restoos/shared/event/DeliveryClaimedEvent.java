package com.restoos.shared.event;

import java.time.Instant;

/**
 * Published after transaction commit when a waiter claims ready items for delivery.
 */
public record DeliveryClaimedEvent(
        Long deliveryClaimId,
        Long orderId,
        Long tableSessionId,
        Long waiterId,
        Instant occurredAt
) {
}


package com.restoos.service.event;

import java.time.Instant;

/**
 * Published after transaction commit when an active DeliveryClaim is released back to the ready queue.
 */
public record DeliveryClaimReleasedEvent(
        Long deliveryClaimId,
        Long orderId,
        Long tableSessionId,
        Long actorStaffId,
        String reason,
        Instant occurredAt
) {
}

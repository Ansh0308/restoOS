package com.restoos.shared.event;

import java.time.Instant;

/**
 * Published after transaction commit when an individual order item becomes READY for waiter claim.
 */
public record ItemReadyEvent(
        Long orderId,
        Long orderItemId,
        Long tableSessionId,
        Long tableId,
        String itemName,
        Instant occurredAt
) {
}


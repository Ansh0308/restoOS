package com.restoos.shared.event;

import java.time.Instant;

/**
 * Published after transaction commit when an order transitions across the 5-state lifecycle.
 */
public record OrderStatusChangedEvent(
        Long orderId,
        Long tableSessionId,
        Long tableId,
        String previousStatus,
        String newStatus,
        Instant occurredAt
) {
}


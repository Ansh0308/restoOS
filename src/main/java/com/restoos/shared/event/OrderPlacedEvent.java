package com.restoos.shared.event;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Published after transaction commit when a new customer order is placed (PLACED).
 */
public record OrderPlacedEvent(
        Long orderId,
        Long tableSessionId,
        Long tableId,
        BigDecimal totalAmount,
        Instant occurredAt
) {
}


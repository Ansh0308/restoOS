package com.restoos.shared.event;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Published after transaction commit when a table's combined bill is verified PAID.
 */
public record BillPaidEvent(
        Long billId,
        Long tableSessionId,
        BigDecimal paidAmount,
        String paymentMethod,
        Instant occurredAt
) {
}


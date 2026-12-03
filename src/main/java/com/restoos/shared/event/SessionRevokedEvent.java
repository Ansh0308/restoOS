package com.restoos.shared.event;

import java.time.Instant;

/**
 * Published after transaction commit when a customer session token is revoked (recovery/close).
 */
public record SessionRevokedEvent(
        Long tableSessionId,
        Long revokedCustomerSessionId,
        String reason,
        Instant occurredAt
) {
}


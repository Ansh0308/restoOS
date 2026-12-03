package com.restoos.shared.event;

import java.time.Instant;

/**
 * Published after transaction commit when a customer or staff updates a ServiceRequest.
 */
public record ServiceRequestEvent(
        Long serviceRequestId,
        Long tableSessionId,
        Long tableId,
        String requestType,
        String status,
        Instant occurredAt
) {
}


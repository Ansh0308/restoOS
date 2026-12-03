package com.restoos.notification;

import java.time.Instant;
import java.util.Map;

/**
 * Lightweight STOMP notification payload; clients resync full state from PostgreSQL via HTTP GET.
 */
public record RealtimeNotificationMessage(
        String eventType,
        Long tableSessionId,
        Long entityId,
        String status,
        Instant occurredAt,
        Map<String, Object> metadata
) {
}


package com.restoos.audit;

import java.time.Instant;
import java.util.Objects;

/**
 * Immutable audit ledger entry representing a security- or business-critical action (FR-026).
 */
public record AuditEvent(
        Long id,
        ActorType actorType,
        Long actorId,
        String action,
        String entityType,
        String entityId,
        String beforeJson,
        String afterJson,
        String reason,
        Instant occurredAt
) {
    public static AuditEvent record(
            Long id,
            ActorType actorType,
            Long actorId,
            String action,
            String entityType,
            String entityId,
            String beforeJson,
            String afterJson,
            String reason
    ) {
        Objects.requireNonNull(actorType, "actorType must not be null");
        if (action == null || action.isBlank()) {
            throw new IllegalArgumentException("action must not be blank");
        }
        if (entityType == null || entityType.isBlank()) {
            throw new IllegalArgumentException("entityType must not be blank");
        }
        return new AuditEvent(
                id,
                actorType,
                actorId,
                action.trim(),
                entityType.trim(),
                entityId,
                beforeJson,
                afterJson,
                reason,
                Instant.now()
        );
    }
}


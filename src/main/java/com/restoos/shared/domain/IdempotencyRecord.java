package com.restoos.shared.domain;

import java.time.Instant;

/**
 * Shared idempotency metadata record for deduplicating retried mutations (orders, payments, claims).
 */
public record IdempotencyRecord(
        String idempotencyKey,
        String scope,
        String requestHash,
        String responsePayload,
        Instant createdAt
) {
    public IdempotencyRecord {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new IllegalArgumentException("idempotencyKey must not be blank");
        }
        if (scope == null || scope.isBlank()) {
            throw new IllegalArgumentException("scope must not be blank");
        }
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }
}


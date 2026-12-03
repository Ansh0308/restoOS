package com.restoos.audit;

import java.util.List;

/**
 * Append-only storage abstraction for AuditEvent records.
 * Replaced/backed by PostgreSQL persistence once V6__service_requests_and_audit.sql is applied.
 */
public interface AuditEventStore {

    AuditEvent append(
            ActorType actorType,
            Long actorId,
            String action,
            String entityType,
            String entityId,
            String beforeJson,
            String afterJson,
            String reason
    );

    List<AuditEvent> findByEntity(String entityType, String entityId);

    List<AuditEvent> findAll();
}


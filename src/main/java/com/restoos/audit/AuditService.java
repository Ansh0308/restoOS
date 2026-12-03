package com.restoos.audit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Core application service for recording immutable audit events across all RestoOS modules (FR-026).
 */
@Service
public class AuditService {

    private static final Logger log = LoggerFactory.getLogger(AuditService.class);

    private final AuditEventStore auditEventStore;
    private final ApplicationEventPublisher eventPublisher;

    public AuditService(AuditEventStore auditEventStore, ApplicationEventPublisher eventPublisher) {
        this.auditEventStore = auditEventStore;
        this.eventPublisher = eventPublisher;
    }

    public AuditEvent record(
            ActorType actorType,
            Long actorId,
            String action,
            String entityType,
            String entityId,
            String beforeJson,
            String afterJson,
            String reason
    ) {
        AuditEvent saved = auditEventStore.append(
                actorType, actorId, action, entityType, entityId, beforeJson, afterJson, reason);
        log.info("AUDIT action={} actorType={} actorId={} entityType={} entityId={}",
                saved.action(), saved.actorType(), saved.actorId(), saved.entityType(), saved.entityId());
        eventPublisher.publishEvent(saved);
        return saved;
    }

    public List<AuditEvent> findByEntity(String entityType, String entityId) {
        return auditEventStore.findByEntity(entityType, entityId);
    }
}


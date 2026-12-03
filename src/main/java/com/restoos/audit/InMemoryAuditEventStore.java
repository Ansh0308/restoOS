package com.restoos.audit;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Thread-safe in-memory AuditEventStore used during EXEC-01 before V6 audit table migration.
 */
@Component
public class InMemoryAuditEventStore implements AuditEventStore {

    private final AtomicLong sequence = new AtomicLong(0L);
    private final CopyOnWriteArrayList<AuditEvent> events = new CopyOnWriteArrayList<>();

    @Override
    public AuditEvent append(
            ActorType actorType,
            Long actorId,
            String action,
            String entityType,
            String entityId,
            String beforeJson,
            String afterJson,
            String reason
    ) {
        AuditEvent event = AuditEvent.record(
                sequence.incrementAndGet(),
                actorType,
                actorId,
                action,
                entityType,
                entityId,
                beforeJson,
                afterJson,
                reason
        );
        events.add(event);
        return event;
    }

    @Override
    public List<AuditEvent> findByEntity(String entityType, String entityId) {
        return events.stream()
                .filter(e -> Objects.equals(e.entityType(), entityType) && Objects.equals(e.entityId(), entityId))
                .toList();
    }

    @Override
    public List<AuditEvent> findAll() {
        return List.copyOf(events);
    }
}


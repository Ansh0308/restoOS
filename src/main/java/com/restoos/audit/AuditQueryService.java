package com.restoos.audit;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.regex.Pattern;

/**
 * Read-only query and redaction service for Owner/Manager Audit History (OWN-18, FR-026).
 */
@Service
@Transactional(readOnly = true)
public class AuditQueryService {

    private static final Pattern SENSITIVE_JSON_FIELD = Pattern.compile(
            "(?i)\"([^\"]*(?:password|secret|token|pepper|signature|hash|cookie|key)[^\"]*)\"\\s*:\\s*(?:\"[^\"]*\"|[^,}\\]]+)"
    );

    private final PostgreSqlAuditEventStore store;

    public AuditQueryService(PostgreSqlAuditEventStore store) {
        this.store = store;
    }

    public AuditPage search(String entityType, String action, ActorType actorType, int page, int size) {
        int safeSize = Math.max(1, Math.min(size, 50));
        int safePage = Math.max(0, page);
        long totalElements = store.count(entityType, action, actorType);
        int totalPages = Math.max(1, (int) Math.ceil((double) totalElements / safeSize));
        List<AuditEvent> rows = store.search(entityType, action, actorType, safePage, safeSize)
                .stream()
                .map(AuditQueryService::redact)
                .toList();
        return new AuditPage(rows, safePage, totalPages, totalElements);
    }

    public static AuditEvent redact(AuditEvent event) {
        return new AuditEvent(
                event.id(),
                event.actorType(),
                event.actorId(),
                event.action(),
                event.entityType(),
                event.entityId(),
                redactJson(event.beforeJson()),
                redactJson(event.afterJson()),
                event.reason(),
                event.occurredAt()
        );
    }

    public static String redactJson(String json) {
        if (json == null || json.isBlank()) {
            return json;
        }
        return SENSITIVE_JSON_FIELD.matcher(json).replaceAll("\"$1\": \"[REDACTED]\"");
    }

    public record AuditPage(
            List<AuditEvent> events,
            int currentPage,
            int totalPages,
            long totalElements
    ) {
    }
}

package com.restoos.audit;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * TST-AUD-001: Verifies AuditService recording in the Spring Boot + Testcontainers PG 16 context.
 */
@SpringBootTest
@Testcontainers
@ActiveProfiles("test")
class AuditServiceIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private AuditService auditService;

    @Test
    void recordsImmutableAuditEventWithActorAndMetadata() {
        AuditEvent recorded = auditService.record(
                ActorType.STAFF,
                101L,
                "SESSION_OPENED",
                "TableSession",
                "42",
                null,
                "{\"status\":\"OPEN\"}",
                "Guest seated at T-04"
        );

        assertThat(recorded.id()).isNotNull();
        assertThat(recorded.actorType()).isEqualTo(ActorType.STAFF);
        assertThat(recorded.actorId()).isEqualTo(101L);
        assertThat(recorded.action()).isEqualTo("SESSION_OPENED");
        assertThat(recorded.entityType()).isEqualTo("TableSession");
        assertThat(recorded.entityId()).isEqualTo("42");
        assertThat(recorded.occurredAt()).isNotNull();
        assertThat(auditService.findByEntity("TableSession", "42")).contains(recorded);
    }
}


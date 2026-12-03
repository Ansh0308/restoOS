package com.restoos.service;

import com.restoos.audit.ActorType;
import com.restoos.audit.AuditQueryService;
import com.restoos.dining.service.TableSessionService;
import com.restoos.service.domain.ServiceRequest;
import com.restoos.service.domain.ServiceRequestStatus;
import com.restoos.service.domain.ServiceRequestType;
import com.restoos.service.service.ServiceRequestService;
import com.restoos.shared.domain.DomainException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * TST-SR-001 & TST-AUD-001: Verifies Flyway V6 migration, ServiceRequest rate limiting,
 * and PostgreSQL audit_events persistence + OWN-18 query service against PostgreSQL 16.
 */
@SpringBootTest
@Testcontainers
@ActiveProfiles("test")
class ServiceRequestAndAuditPgIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private TableSessionService sessionService;

    @Autowired
    private ServiceRequestService serviceRequestService;

    @Autowired
    private AuditQueryService auditQueryService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void tstSr001AndAud001PersistAgainstPostgres16() {
        Integer v6Count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM flyway_schema_history WHERE version = '6' AND success = TRUE",
                Integer.class
        );
        assertThat(v6Count).isEqualTo(1);

        TableSessionService.OpenedSessionResult opened = sessionService.openSession(99L, "T-99", 1L);
        Long sessionId = opened.session().getId();

        ServiceRequest created = serviceRequestService.createCustomerRequest(
                sessionId, ServiceRequestType.CALL_WAITER, "Need menu help");
        assertThat(created.getId()).isNotNull();
        assertThat(created.getStatus()).isEqualTo(ServiceRequestStatus.PENDING);

        // Cooldown prevents duplicate tap within 60s
        assertThatThrownBy(() -> serviceRequestService.createCustomerRequest(
                sessionId, ServiceRequestType.CALL_WAITER, "Spam tap"))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> assertThat(((DomainException) ex).getStatus()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS));

        AuditQueryService.AuditPage auditPage =
                auditQueryService.search("ServiceRequest", "SERVICE_REQUEST_CREATED", ActorType.CUSTOMER, 0, 10);
        assertThat(auditPage.events())
                .anySatisfy(ev -> assertThat(ev.entityId()).isEqualTo(created.getId().toString()));

        sessionService.closeSession(sessionId, 1L, true);
    }
}

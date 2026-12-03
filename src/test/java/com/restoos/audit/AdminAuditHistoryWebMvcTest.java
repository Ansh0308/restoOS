package com.restoos.audit;

import com.restoos.audit.web.AdminAuditController;
import com.restoos.configuration.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = AdminAuditController.class)
@Import(SecurityConfig.class)
@ActiveProfiles("test")
class AdminAuditHistoryWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuditQueryService auditQueryService;

    @Test
    void redactsSensitiveJsonFieldsBeforeDisplay() {
        AuditEvent raw = new AuditEvent(
                1L,
                ActorType.STAFF,
                5L,
                "SESSION_RECOVERED",
                "CustomerSession",
                "12",
                "{\"sessionToken\":\"abc-secret-token\",\"status\":\"ACTIVE\"}",
                "{\"passwordHash\":\"$2a$12$xyz\",\"status\":\"REVOKED\"}",
                "Phone died",
                Instant.now()
        );
        AuditEvent redacted = AuditQueryService.redact(raw);

        assertThat(redacted.beforeJson()).contains("\"[REDACTED]\"").doesNotContain("abc-secret-token").contains("ACTIVE");
        assertThat(redacted.afterJson()).contains("\"[REDACTED]\"").doesNotContain("$2a$12$xyz").contains("REVOKED");
    }

    @Test
    @WithMockUser(username = "waiter1", roles = {"WAITER"})
    void waiterCannotAccessAuditHistory() throws Exception {
        mockMvc.perform(get("/admin/audit")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "owner1", roles = {"OWNER"})
    void ownerCanViewFilteredAuditHistory() throws Exception {
        AuditEvent sanitized = AuditQueryService.redact(new AuditEvent(
                10L,
                ActorType.CUSTOMER,
                42L,
                "SERVICE_REQUEST_CREATED",
                "ServiceRequest",
                "9",
                null,
                "{\"requestType\":\"CALL_WAITER\",\"secretKey\":\"do-not-show\"}",
                "Need water",
                Instant.now()
        ));
        when(auditQueryService.search(any(), any(), any(), anyInt(), anyInt()))
                .thenReturn(new AuditQueryService.AuditPage(List.of(sanitized), 0, 1, 1L));

        mockMvc.perform(get("/admin/audit"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Audit History")))
                .andExpect(content().string(containsString("SERVICE_REQUEST_CREATED")))
                .andExpect(content().string(containsString("[REDACTED]")))
                .andExpect(content().string(not(containsString("do-not-show"))));
    }
}

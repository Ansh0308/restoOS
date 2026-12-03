package com.restoos.dining;

import com.restoos.dining.service.TableSessionService;
import com.restoos.menu.domain.DietaryTag;
import com.restoos.menu.domain.MenuCategory;
import com.restoos.menu.service.MenuManagementService;
import com.restoos.shared.domain.DomainException;
import com.restoos.tablemanagement.domain.DiningArea;
import com.restoos.tablemanagement.domain.DiningTable;
import com.restoos.tablemanagement.service.TableManagementService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Covers TST-SES-001, TST-SEC-002, TST-SEC-003, and TST-MNU-001 against PostgreSQL 16 + Flyway V4.
 */
@SpringBootTest
@AutoConfigureMockMvc(addFilters = false)
@Testcontainers
@ActiveProfiles("test")
class DiningSessionIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private TableSessionService sessionService;

    @Autowired
    private TableManagementService tableManagementService;

    @Autowired
    private MenuManagementService menuManagementService;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void lifecycleJoinMenuRecoveryAndClosedSessionIsolation() throws Exception {
        DiningArea area = tableManagementService.createArea("Courtyard", 1, 10L);
        DiningTable table = tableManagementService.createTable("T-04", 4, area.getId(), 10L);
        String qrToken = tableManagementService.getOrCreateActiveQr(table.getId(), 10L).getQrToken();

        MenuCategory mains = menuManagementService.createCategory("Mains", 1, 10L);
        menuManagementService.createItem(new MenuManagementService.SaveMenuItemCommand(
                mains.getId(), "Paneer Tikka Masala", "Rich tomato gravy",
                new BigDecimal("340.00"), DietaryTag.VEG, null, true), null, 10L);
        menuManagementService.createItem(new MenuManagementService.SaveMenuItemCommand(
                mains.getId(), "Smoked Tandoori Chicken", "Char-grilled chicken",
                new BigDecimal("420.00"), DietaryTag.NON_VEG, null, true), null, 10L);

        // TST-SES-001: Staff opens Table T-04; duplicate open fails 409
        TableSessionService.OpenedSessionResult opened =
                sessionService.openSession(table.getId(), table.getTableCode(), 10L);
        assertThatThrownBy(() -> sessionService.openSession(table.getId(), table.getTableCode(), 10L))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("already has an active");

        // Customer joins via POST /t/{qrToken}/join -> HttpOnly SameSite=Lax cookie + redirect
        MvcResult joinResult = mockMvc.perform(post("/t/" + qrToken + "/join")
                        .with(csrf())
                        .param("joinCode", opened.rawJoinCode()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/customer/menu"))
                .andExpect(cookie().httpOnly("RESTOOS_CSESSION", true))
                .andReturn();

        Cookie customerCookie = joinResult.getResponse().getCookie("RESTOOS_CSESSION");
        assertThat(customerCookie).isNotNull();

        // TST-MNU-001: Customer browses INR menu + vegOnly filter
        mockMvc.perform(get("/customer/menu").cookie(customerCookie))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Paneer Tikka Masala")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Smoked Tandoori Chicken")));

        mockMvc.perform(get("/customer/menu").param("vegOnly", "true").cookie(customerCookie))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Paneer Tikka Masala")))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("Smoked Tandoori Chicken"))));

        // TST-SEC-002: Second device blocked from auto-takeover (409)
        mockMvc.perform(post("/t/" + qrToken + "/join")
                        .with(csrf())
                        .param("joinCode", opened.rawJoinCode()))
                .andExpect(status().isConflict());

        // Staff recovery revokes old cookie and issues a fresh code
        TableSessionService.OpenedSessionResult recovered =
                sessionService.recoverCustomerSession(opened.session().getId(), 10L, "Phone battery died");

        mockMvc.perform(get("/customer/menu").cookie(customerCookie))
                .andExpect(status().isUnauthorized());

        MvcResult newJoin = mockMvc.perform(post("/t/" + qrToken + "/join")
                        .with(csrf())
                        .param("joinCode", recovered.rawJoinCode()))
                .andExpect(status().is3xxRedirection())
                .andReturn();
        Cookie newCookie = newJoin.getResponse().getCookie("RESTOOS_CSESSION");
        assertThat(newCookie).isNotNull();

        // TST-SEC-003: Guarded close blocks when unresolved, succeeds when settled, then isolates closed session
        assertThatThrownBy(() -> sessionService.closeSession(opened.session().getId(), 10L, false))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("Cannot close dining session");

        sessionService.closeSession(opened.session().getId(), 10L, true);

        mockMvc.perform(get("/customer/menu").cookie(newCookie))
                .andExpect(status().isUnauthorized())
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("Paneer Tikka Masala"))));
    }

    @Test
    void locksJoinCodeAfterFiveFailedAttempts() {
        TableSessionService.OpenedSessionResult opened = sessionService.openSession(2L, "T-02", 10L);

        for (int i = 1; i <= 5; i++) {
            assertThatThrownBy(() -> sessionService.joinTable(2L, "WRONG1"))
                    .isInstanceOf(DomainException.class);
        }

        // Even the originally valid code is now locked until staff regenerates
        assertThatThrownBy(() -> sessionService.joinTable(2L, opened.rawJoinCode()))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("new joining code")
                .extracting("errorCode")
                .isEqualTo("JOIN_CODE_LOCKED");

        sessionService.closeSession(opened.session().getId(), 10L, true);
    }

    @Test
    void concurrentJoinAllowsExactlyOneActiveCustomer() throws Exception {
        TableSessionService.OpenedSessionResult opened = sessionService.openSession(1L, "T-01", 10L);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        Callable<Boolean> attempt = () -> {
            ready.countDown();
            start.await();
            try {
                sessionService.joinTable(1L, opened.rawJoinCode());
                return true;
            } catch (DomainException ex) {
                return false;
            }
        };

        List<Future<Boolean>> futures = new ArrayList<>();
        futures.add(pool.submit(attempt));
        futures.add(pool.submit(attempt));
        ready.await();
        start.countDown();

        int successes = 0;
        for (Future<Boolean> f : futures) {
            if (Boolean.TRUE.equals(f.get())) {
                successes++;
            }
        }
        pool.shutdown();

        assertThat(successes).isEqualTo(1);
        sessionService.closeSession(opened.session().getId(), 10L, true);
    }
}

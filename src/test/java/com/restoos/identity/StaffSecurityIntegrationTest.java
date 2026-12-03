package com.restoos.identity;

import com.restoos.identity.domain.StaffRole;
import com.restoos.identity.domain.StaffUser;
import com.restoos.identity.service.StaffUserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * TST-SEC-001: Verifies BCrypt password hashing, 401/403 RBAC enforcement, CSRF protection,
 * and form login authentication against PostgreSQL 16.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
@ActiveProfiles("test")
class StaffSecurityIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private StaffUserService staffUserService;

    @Test
    void unauthenticatedRequestsEnforce401OnApiAndLoginRedirectOnBrowser() throws Exception {
        mockMvc.perform(get("/api/admin/settings"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/admin/staff"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("http://localhost/login"));

        mockMvc.perform(get("/login"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "waiter1", roles = {"WAITER"})
    void waiterDeniedAdminStaffAndSettingsWith403() throws Exception {
        mockMvc.perform(get("/admin/staff"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/admin/settings"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/waiter/tables"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "manager1", roles = {"MANAGER"})
    void managerCanAccessStaffButDeniedOwnerOnlySettings() throws Exception {
        mockMvc.perform(get("/admin/staff"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/admin/settings"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/admin/settings"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "owner1", roles = {"OWNER"})
    void ownerCanAccessSettingsAndCsrfIsEnforcedOnPosts() throws Exception {
        mockMvc.perform(get("/admin/settings"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/admin/roles"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/admin/staff")
                        .param("username", "nocsrf")
                        .param("fullName", "No Csrf")
                        .param("password", "Password123!")
                        .param("role", "WAITER"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/admin/staff")
                        .with(csrf())
                        .param("username", "cashier_test")
                        .param("fullName", "Cashier One")
                        .param("password", "Password123!")
                        .param("role", "CASHIER"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/staff"));
    }

    @Test
    void staffUserStoresBcryptHashAndAuthenticatesViaFormLogin() throws Exception {
        StaffUser kitchen = staffUserService.createStaff(
                "chef_arjun", "Chef Arjun", "SecretPass123!", StaffRole.KITCHEN_STAFF, null);

        assertThat(kitchen.getPasswordHash()).startsWith("$2");
        assertThat(kitchen.getPasswordHash()).doesNotContain("SecretPass123!");

        mockMvc.perform(formLogin("/login").user("chef_arjun").password("SecretPass123!"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/post-login"));
    }
}


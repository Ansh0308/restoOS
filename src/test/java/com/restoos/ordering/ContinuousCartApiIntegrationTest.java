package com.restoos.ordering;

import com.restoos.dining.service.TableSessionService;
import com.restoos.dining.web.CustomerDiningController;
import com.restoos.menu.domain.DietaryTag;
import com.restoos.menu.domain.MenuCategory;
import com.restoos.menu.domain.MenuItem;
import com.restoos.menu.service.MenuManagementService;
import com.restoos.tablemanagement.domain.DiningArea;
import com.restoos.tablemanagement.domain.DiningTable;
import com.restoos.tablemanagement.service.TableManagementService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Acceptance tests for continuous add-to-cart (/api/customer/cart/*),
 * stepper updates, unavailable item guard, session isolation, and Menu UI hooks.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
@ActiveProfiles("test")
class ContinuousCartApiIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired private TableManagementService tableManagementService;
    @Autowired private TableSessionService tableSessionService;
    @Autowired private MenuManagementService menuManagementService;
    @Autowired private MockMvc mockMvc;

    @Test
    void continuousAddUpdateRemoveAndIsolationWorkflow() throws Exception {
        DiningArea area = tableManagementService.createArea("Patio", 1, 1L);
        DiningTable table = tableManagementService.createTable("C-01", 4, area.getId(), 1L);
        MenuCategory cat = menuManagementService.createCategory("Starters", 1, 1L);
        MenuItem paneer = menuManagementService.createItem(new MenuManagementService.SaveMenuItemCommand(
                cat.getId(), "Paneer Tikka", "Grilled paneer",
                new BigDecimal("260.00"), DietaryTag.VEG, null, true), null, 1L);
        MenuItem corn = menuManagementService.createItem(new MenuManagementService.SaveMenuItemCommand(
                cat.getId(), "Crispy Corn", "Spiced golden corn",
                new BigDecimal("190.00"), DietaryTag.VEG, null, true), null, 1L);
        MenuItem unavailable = menuManagementService.createItem(new MenuManagementService.SaveMenuItemCommand(
                cat.getId(), "Sold Out Dish", "Unavailable",
                new BigDecimal("150.00"), DietaryTag.VEG, null, false), null, 1L);

        var opened = tableSessionService.openSession(table.getId(), table.getTableCode(), 1L);
        var joined = tableSessionService.joinTable(table.getId(), opened.rawJoinCode());
        Cookie customerCookie = new Cookie(CustomerDiningController.CUSTOMER_COOKIE_NAME, joined.rawCookieToken());

        // 0. Menu renders continuous cart hooks & sticky bar
        mockMvc.perform(get("/customer/menu").cookie(customerCookie))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("cus-sticky-cart-wrap")))
                .andExpect(content().string(containsString("cus-added-toast")))
                .andExpect(content().string(containsString("customer-menu.js")));

        // 1. Add first item -> 200 OK JSON (no redirect)
        mockMvc.perform(post("/api/customer/cart/add")
                        .cookie(customerCookie)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"menuItemId\":" + paneer.getId() + ",\"quantity\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalQuantity").value(1))
                .andExpect(jsonPath("$.subtotalAmount").value(260.0))
                .andExpect(jsonPath("$.lastAddedName").value("Paneer Tikka"));

        // 2. Add second item -> totalQuantity = 2, subtotal = 450.00
        mockMvc.perform(post("/api/customer/cart/add")
                        .cookie(customerCookie)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"menuItemId\":" + corn.getId() + ",\"quantity\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalQuantity").value(2))
                .andExpect(jsonPath("$.subtotalAmount").value(450.0));

        // 3. Increment paneer to 2 -> totalQuantity = 3, subtotal = 710.00
        mockMvc.perform(post("/api/customer/cart/update")
                        .cookie(customerCookie)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"menuItemId\":" + paneer.getId() + ",\"quantity\":2}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalQuantity").value(3))
                .andExpect(jsonPath("$.subtotalAmount").value(710.0));

        // 4. Remove both items -> cart empty
        mockMvc.perform(post("/api/customer/cart/update")
                        .cookie(customerCookie)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"menuItemId\":" + paneer.getId() + ",\"quantity\":0}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalQuantity").value(1));

        mockMvc.perform(post("/api/customer/cart/update")
                        .cookie(customerCookie)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"menuItemId\":" + corn.getId() + ",\"quantity\":0}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalQuantity").value(0))
                .andExpect(jsonPath("$.subtotalAmount").value(0.0));

        // 5. Unavailable item rejected with 409 CONFLICT
        mockMvc.perform(post("/api/customer/cart/add")
                        .cookie(customerCookie)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"menuItemId\":" + unavailable.getId() + ",\"quantity\":1}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("ITEM_UNAVAILABLE"));

        // 6. Unauthenticated / missing cookie rejected with 401
        mockMvc.perform(post("/api/customer/cart/add")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"menuItemId\":" + paneer.getId() + ",\"quantity\":1}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("SESSION_INACTIVE"));
    }
}


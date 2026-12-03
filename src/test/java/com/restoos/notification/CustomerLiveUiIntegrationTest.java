package com.restoos.notification;

import com.restoos.dining.service.TableSessionService;
import com.restoos.menu.domain.DietaryTag;
import com.restoos.menu.domain.MenuCategory;
import com.restoos.menu.domain.MenuItem;
import com.restoos.menu.service.MenuManagementService;
import com.restoos.ordering.service.CartService;
import com.restoos.ordering.service.OrderPlacementService;
import com.restoos.shared.contract.OrderContract;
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
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Covers TST-CUS-001 (live tracking, item readiness copy, reconnect HTTP resync, and Call Waiter UI).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
@ActiveProfiles("test")
class CustomerLiveUiIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private TableManagementService tableManagementService;

    @Autowired
    private MenuManagementService menuManagementService;

    @Autowired
    private TableSessionService sessionService;

    @Autowired
    private CartService cartService;

    @Autowired
    private OrderPlacementService orderPlacementService;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void distinguishesPartialAndFullReadinessCopy() {
        OrderContract.OrderView partial = new OrderContract.OrderView(
                1L, 1L, 1L, "PREPARING", new BigDecimal("400.00"), Instant.now(),
                List.of(
                        new OrderContract.OrderItemView(1L, 1L, "Paneer Tikka", 1, new BigDecimal("260.00"), "READY"),
                        new OrderContract.OrderItemView(2L, 2L, "Naan", 1, new BigDecimal("140.00"), "PREPARING")
                ));
        assertThat(CustomerLiveController.computeCustomerDeliveryCopy(partial))
                .isEqualTo("Some items are on their way to your table");

        OrderContract.OrderView allReady = new OrderContract.OrderView(
                1L, 1L, 1L, "READY", new BigDecimal("400.00"), Instant.now(),
                List.of(
                        new OrderContract.OrderItemView(1L, 1L, "Paneer Tikka", 1, new BigDecimal("260.00"), "READY"),
                        new OrderContract.OrderItemView(2L, 2L, "Naan", 1, new BigDecimal("140.00"), "READY")
                ));
        assertThat(CustomerLiveController.computeCustomerDeliveryCopy(allReady))
                .isEqualTo("Your order is on its way");
    }

    @Test
    void rendersLiveOrdersResyncApiAndCallWaiterFlow() throws Exception {
        DiningArea area = tableManagementService.createArea("Lounge", 1, 10L);
        DiningTable table = tableManagementService.createTable("T-12", 4, area.getId(), 10L);
        MenuCategory cat = menuManagementService.createCategory("Drinks", 1, 10L);
        MenuItem item = menuManagementService.createItem(new MenuManagementService.SaveMenuItemCommand(
                cat.getId(), "Masala Chai", "Spiced tea",
                new BigDecimal("90.00"), DietaryTag.VEG, null, true), null, 10L);

        TableSessionService.OpenedSessionResult opened =
                sessionService.openSession(table.getId(), table.getTableCode(), 10L);
        TableSessionService.JoinResult joined = sessionService.joinTable(table.getId(), opened.rawJoinCode());
        Cookie cookie = new Cookie("RESTOOS_CSESSION", joined.rawCookieToken());

        cartService.addItem(opened.session().getId(), item.getId(), 1, null);
        orderPlacementService.placeOrderFromCart(
                opened.session().getId(), joined.customerSession().getId(), "live-idem-1", null);

        mockMvc.perform(get("/customer/orders/live").cookie(cookie))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Masala Chai")))
                .andExpect(content().string(containsString("Waiting for kitchen acceptance")));

        mockMvc.perform(get("/api/customer/orders/live").cookie(cookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tableCode").value("T-12"))
                .andExpect(jsonPath("$.orders[0].status").value("PLACED"));

        mockMvc.perform(post("/customer/call-waiter")
                        .with(csrf())
                        .cookie(cookie)
                        .param("requestType", "CALL_WAITER")
                        .param("note", "Need extra plates"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/customer/call-waiter"));

        mockMvc.perform(get("/customer/call-waiter").cookie(cookie))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Need extra plates")));
    }
}


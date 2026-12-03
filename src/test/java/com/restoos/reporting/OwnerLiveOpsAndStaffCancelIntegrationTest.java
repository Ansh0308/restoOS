package com.restoos.reporting;

import com.restoos.billing.domain.Bill;
import com.restoos.billing.domain.BillStatus;
import com.restoos.billing.service.BillService;
import com.restoos.dining.service.TableSessionService;
import com.restoos.menu.domain.DietaryTag;
import com.restoos.menu.domain.MenuCategory;
import com.restoos.menu.domain.MenuItem;
import com.restoos.menu.service.MenuManagementService;
import com.restoos.ordering.domain.Order;
import com.restoos.ordering.domain.OrderStatus;
import com.restoos.ordering.repository.OrderRepository;
import com.restoos.ordering.service.CartService;
import com.restoos.ordering.service.OrderPlacementService;
import com.restoos.tablemanagement.domain.DiningArea;
import com.restoos.tablemanagement.domain.DiningTable;
import com.restoos.tablemanagement.service.TableManagementService;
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

import java.math.BigDecimal;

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
 * TST-OWN-001: Verifies OWN-02 Live Operations Dashboard, /topic/owner STOMP wiring,
 * staff post-acceptance order cancellation + atomic Bill recalculation (FR-027, OWN-11),
 * and RBAC enforcement against PostgreSQL 16.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
@ActiveProfiles("test")
class OwnerLiveOpsAndStaffCancelIntegrationTest {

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
    private OrderRepository orderRepository;

    @Autowired
    private BillService billService;

    @Autowired
    private MockMvc mockMvc;

    @Test
    @WithMockUser(username = "owner1", roles = {"OWNER"})
    void liveOpsDashboardAndStaffPostAcceptanceCancellationRecalculateBill() throws Exception {
        DiningArea area = tableManagementService.createArea("Terrace", 1, 10L);
        DiningTable table = tableManagementService.createTable("T-31", 4, area.getId(), 10L);

        MenuCategory starters = menuManagementService.createCategory("Starters", 1, 10L);
        MenuItem tikka = menuManagementService.createItem(new MenuManagementService.SaveMenuItemCommand(
                starters.getId(), "Malai Paneer Tikka", "Chargrilled cottage cheese",
                new BigDecimal("300.00"), DietaryTag.VEG, null, true), null, 10L);

        TableSessionService.OpenedSessionResult opened =
                sessionService.openSession(table.getId(), table.getTableCode(), 10L);
        TableSessionService.JoinResult joined = sessionService.joinTable(table.getId(), opened.rawJoinCode());
        Long sessionId = opened.session().getId();
        Long customerId = joined.customerSession().getId();

        cartService.addItem(sessionId, tikka.getId(), 2, null);
        Order order = orderPlacementService.placeOrderFromCart(sessionId, customerId, "own-idem-1", null);
        orderPlacementService.acceptOrderForTestOrKitchen(order.getId(), 10L);

        // Ensure Bill exists before cancellation
        Bill initialBill = billService.getOrCalculateForSession(sessionId);
        assertThat(initialBill.getTotalAmount()).isEqualByComparingTo("630.00");

        // OWN-02 Live Ops HTML + JSON
        mockMvc.perform(get("/admin/live"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Live Operations")))
                .andExpect(content().string(containsString("/topic/owner")))
                .andExpect(content().string(containsString("T-31")));

        mockMvc.perform(get("/api/admin/live"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activeTableSessionsCount").isNumber())
                .andExpect(jsonPath("$.orderStateCounts.ACCEPTED").value(1));

        // Staff post-acceptance cancel (FR-027) -> Order CANCELLED + Bill SETTLED_ZERO
        mockMvc.perform(post("/admin/orders/" + order.getId() + "/cancel")
                        .with(csrf())
                        .param("reason", "Kitchen ran out of paneer"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/orders"));

        Order updatedOrder = orderRepository.findById(order.getId()).orElseThrow();
        assertThat(updatedOrder.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(updatedOrder.getCancelReason()).isEqualTo("Kitchen ran out of paneer");

        Bill recalculated = billService.getOrCalculateForSession(sessionId);
        assertThat(recalculated.getStatus()).isEqualTo(BillStatus.SETTLED_ZERO);
        assertThat(recalculated.getTotalAmount()).isEqualByComparingTo("0.00");
    }

    @Test
    @WithMockUser(username = "waiter1", roles = {"WAITER"})
    void waiterDeniedLiveOpsAndStaffOrderCancellation() throws Exception {
        mockMvc.perform(get("/admin/live"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/admin/orders/1/cancel")
                        .with(csrf())
                        .param("reason", "Not allowed"))
                .andExpect(status().isForbidden());
    }
}


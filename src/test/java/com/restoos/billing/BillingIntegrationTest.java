package com.restoos.billing;

import com.restoos.billing.domain.Bill;
import com.restoos.billing.domain.BillStatus;
import com.restoos.billing.service.BillService;
import com.restoos.dining.service.TableSessionService;
import com.restoos.menu.domain.DietaryTag;
import com.restoos.menu.domain.MenuCategory;
import com.restoos.menu.domain.MenuItem;
import com.restoos.menu.service.MenuManagementService;
import com.restoos.ordering.domain.Order;
import com.restoos.ordering.service.CartService;
import com.restoos.ordering.service.OrderPlacementService;
import com.restoos.tablemanagement.domain.DiningArea;
import com.restoos.tablemanagement.domain.DiningTable;
import com.restoos.tablemanagement.service.TableManagementService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * TST-BIL-002: Verifies Flyway V7 migration, combined session bill aggregation from real Order snapshots,
 * bill_version increments, SETTLED_ZERO for cancelled sessions, CUS-08, OWN-11, OWN-12, and OWN-20 receipt.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
@ActiveProfiles("test")
class BillingIntegrationTest {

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
    private BillService billService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private MockMvc mockMvc;

    @Test
    @WithMockUser(username = "owner1", roles = {"OWNER"})
    void combinedBillingAggregatesOrdersSupportsZeroSettledAndRendersScreens() throws Exception {
        Integer v7Count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM flyway_schema_history WHERE version = '7' AND success = TRUE",
                Integer.class
        );
        assertThat(v7Count).isEqualTo(1);

        DiningArea area = tableManagementService.createArea("Main Hall", 1, 10L);
        DiningTable table = tableManagementService.createTable("T-21", 4, area.getId(), 10L);

        MenuCategory mains = menuManagementService.createCategory("Mains", 1, 10L);
        MenuItem biryani = menuManagementService.createItem(new MenuManagementService.SaveMenuItemCommand(
                mains.getId(), "Veg Dum Biryani", "Fragrant basmati rice",
                new BigDecimal("300.00"), DietaryTag.VEG, null, true), null, 10L);

        TableSessionService.OpenedSessionResult opened =
                sessionService.openSession(table.getId(), table.getTableCode(), 10L);
        TableSessionService.JoinResult joined = sessionService.joinTable(table.getId(), opened.rawJoinCode());
        Long sessionId = opened.session().getId();
        Long customerId = joined.customerSession().getId();

        // Order 1: 2x Biryani = 600.00
        cartService.addItem(sessionId, biryani.getId(), 2, null);
        Order order1 = orderPlacementService.placeOrderFromCart(sessionId, customerId, "bil-idem-1", null);

        // Order 2: 1x Biryani = 300.00 (cancelled pre-accept, excluded from bill)
        cartService.addItem(sessionId, biryani.getId(), 1, null);
        Order order2 = orderPlacementService.placeOrderFromCart(sessionId, customerId, "bil-idem-2", null);
        orderPlacementService.cancelByCustomer(sessionId, order2.getId(), customerId, "Ordered by mistake");

        // Combined bill should include only Order 1 (600.00) + default 5% tax = 630.00
        Bill bill = billService.getOrCalculateForSession(sessionId);
        assertThat(bill.getStatus()).isEqualTo(BillStatus.UNPAID);
        assertThat(bill.getSubtotal()).isEqualByComparingTo("600.00");
        assertThat(bill.getTaxAmount()).isEqualByComparingTo("30.00");
        assertThat(bill.getTotalAmount()).isEqualByComparingTo("630.00");
        assertThat(bill.getLines()).hasSize(1);
        long initialVersion = bill.getBillVersion();

        // Recalculate with discount 100.00 -> net 500.00 + 5% tax (25.00) = 525.00, bill_version incremented
        Bill discounted = billService.recalculateForSession(sessionId, new BigDecimal("100.00"), 10L);
        assertThat(discounted.getBillVersion()).isGreaterThan(initialVersion);
        assertThat(discounted.getTotalAmount()).isEqualByComparingTo("525.00");

        // CUS-08 Customer Bill HTML + JSON
        Cookie customerCookie = new Cookie("RESTOOS_CSESSION", joined.rawCookieToken());
        mockMvc.perform(get("/customer/bill").cookie(customerCookie))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Combined Table Bill")))
                .andExpect(content().string(containsString("Veg Dum Biryani")))
                .andExpect(content().string(containsString("525.00")));

        mockMvc.perform(get("/api/customer/bill").cookie(customerCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalAmount").value(525.00))
                .andExpect(jsonPath("$.billVersion").value(discounted.getBillVersion()));

        // OWN-11, OWN-12, OWN-20 Printable Receipt
        mockMvc.perform(get("/admin/orders"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("T-21")));

        mockMvc.perform(get("/admin/bills"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("525.00")));

        mockMvc.perform(get("/staff/bills/" + discounted.getId() + "/receipt"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/css/print.css")))
                .andExpect(content().string(containsString("Grand Total")))
                .andExpect(content().string(containsString("525.00")));

        // Cancel remaining order -> zero-value session transitions Bill to SETTLED_ZERO
        orderPlacementService.cancelByCustomer(sessionId, order1.getId(), customerId, "Guest leaving");
        Bill zeroBill = billService.recalculateForSession(sessionId, BigDecimal.ZERO, 10L);
        assertThat(zeroBill.getStatus()).isEqualTo(BillStatus.SETTLED_ZERO);
        assertThat(zeroBill.getTotalAmount()).isEqualByComparingTo("0.00");
    }
}


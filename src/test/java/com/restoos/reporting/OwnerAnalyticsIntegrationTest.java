package com.restoos.reporting;

import com.restoos.billing.domain.Bill;
import com.restoos.billing.service.BillService;
import com.restoos.dining.service.TableSessionService;
import com.restoos.menu.domain.DietaryTag;
import com.restoos.menu.domain.MenuCategory;
import com.restoos.menu.domain.MenuItem;
import com.restoos.menu.service.MenuManagementService;
import com.restoos.ordering.domain.Order;
import com.restoos.ordering.service.CartService;
import com.restoos.ordering.service.OrderPlacementService;
import com.restoos.payment.MockPaymentGateway;
import com.restoos.payment.domain.PaymentAttempt;
import com.restoos.payment.service.PaymentService;
import com.restoos.reporting.service.AnalyticsReportService;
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
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * TST-REP-001: Reconciles RPT-01..14 PostgreSQL aggregates against real orders, cancelled orders,
 * combined bills, and verified payments, plus OWN-01/15..17 Chart.js endpoints & RBAC.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
@ActiveProfiles("test")
class OwnerAnalyticsIntegrationTest {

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
    private PaymentService paymentService;

    @Autowired
    private AnalyticsReportService analyticsReportService;

    @Autowired
    private MockMvc mockMvc;

    @Test
    @WithMockUser(username = "owner", roles = "OWNER")
    void reconcilesRptMetricsAndRendersOwnerAnalyticsPages() throws Exception {
        DiningArea area = tableManagementService.createArea("Main Deck", 1, 1L);
        DiningTable table = tableManagementService.createTable("T-15", 4, area.getId(), 1L);
        MenuCategory cat = menuManagementService.createCategory("Tandoor", 1, 1L);
        MenuItem paneer = menuManagementService.createItem(new MenuManagementService.SaveMenuItemCommand(
                cat.getId(), "Paneer Tikka", "Grilled paneer",
                new BigDecimal("300.00"), DietaryTag.VEG, null, true), null, 1L);
        MenuItem naan = menuManagementService.createItem(new MenuManagementService.SaveMenuItemCommand(
                cat.getId(), "Butter Naan", "Tandoori bread",
                new BigDecimal("100.00"), DietaryTag.VEG, null, true), null, 1L);

        TableSessionService.OpenedSessionResult opened =
                sessionService.openSession(table.getId(), table.getTableCode(), 1L);
        TableSessionService.JoinResult joined = sessionService.joinTable(table.getId(), opened.rawJoinCode());
        Long sessionId = opened.session().getId();
        Long customerId = joined.customerSession().getId();

        // Valid order: 2 * 300 + 1 * 100 = 700.00
        cartService.addItem(sessionId, paneer.getId(), 2, null);
        cartService.addItem(sessionId, naan.getId(), 1, null);
        orderPlacementService.placeOrderFromCart(sessionId, customerId, "rpt-idem-1", null);

        // Cancelled order: 1 * 100 = 100.00 (MUST be excluded from RPT-01/02/08/09, recorded in RPT-14)
        cartService.addItem(sessionId, naan.getId(), 1, null);
        Order toCancel = orderPlacementService.placeOrderFromCart(sessionId, customerId, "rpt-idem-2", null);
        orderPlacementService.cancelByCustomer(sessionId, toCancel.getId(), customerId, "Ordered extra by mistake");

        // Combined bill + Razorpay/Mock verified payment via signed webhook
        Bill bill = billService.getOrCalculateForSession(sessionId);
        PaymentAttempt attempt = paymentService.initiateOnlinePayment(sessionId);
        String webhookJson = """
                {"event":"payment.captured","payload":{"payment":{"entity":{"id":"pay_mock_rpt_1","order_id":"%s","amount":%d,"currency":"INR"}}}}
                """.formatted(
                attempt.getGatewayOrderId(),
                bill.getTotalAmount().multiply(new BigDecimal("100")).longValue()
        );
        byte[] rawBody = webhookJson.getBytes(StandardCharsets.UTF_8);
        String sig = MockPaymentGateway.computeHmacSha256Hex(rawBody, MockPaymentGateway.MOCK_WEBHOOK_SECRET);
        paymentService.processWebhook("MOCK", "evt_rpt_1", "payment.captured", rawBody, sig);

        LocalDate todayIst = LocalDate.now(ZoneId.of("Asia/Kolkata"));
        AnalyticsReportService.AnalyticsSnapshot report =
                analyticsReportService.getReport(todayIst.minusDays(1), todayIst);

        assertThat(report.timezone()).isEqualTo("Asia/Kolkata");
        assertThat(report.grossOrderValue()).isEqualByComparingTo("700.00");
        assertThat(report.netSales()).isEqualByComparingTo("700.00");
        assertThat(report.collectedPayments()).isEqualByComparingTo(bill.getTotalAmount());
        assertThat(report.validOrderCount()).isEqualTo(1L);
        assertThat(report.averageOrderValue()).isEqualByComparingTo("700.00");
        assertThat(report.itemPerformance()).extracting(AnalyticsReportService.ItemMetric::itemName)
                .containsExactly("Paneer Tikka", "Butter Naan");
        assertThat(report.categoryPerformance()).extracting(AnalyticsReportService.CategoryMetric::categoryName)
                .contains("Tandoor");
        assertThat(report.cancellationReasons()).extracting(AnalyticsReportService.ReasonMetric::reason)
                .contains("Ordered extra by mistake");

        mockMvc.perform(get("/admin/dashboard"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Executive Dashboard")))
                .andExpect(content().string(containsString("700.00")));
        mockMvc.perform(get("/admin/reports/sales")).andExpect(status().isOk());
        mockMvc.perform(get("/admin/reports/menu")).andExpect(status().isOk());
        mockMvc.perform(get("/admin/reports/operations")).andExpect(status().isOk());
        mockMvc.perform(get("/api/admin/analytics/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.grossOrderValue").value(700.0));
    }

    @Test
    @WithMockUser(username = "waiter", roles = "WAITER")
    void blocksWaiterFromOwnerAnalytics() throws Exception {
        mockMvc.perform(get("/admin/dashboard")).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/analytics/summary")).andExpect(status().isForbidden());
    }
}


package com.restoos.payment;

import com.restoos.billing.domain.Bill;
import com.restoos.billing.domain.BillStatus;
import com.restoos.billing.service.BillService;
import com.restoos.dining.service.TableSessionService;
import com.restoos.menu.domain.DietaryTag;
import com.restoos.menu.domain.MenuCategory;
import com.restoos.menu.domain.MenuItem;
import com.restoos.menu.service.MenuManagementService;
import com.restoos.ordering.service.CartService;
import com.restoos.ordering.service.OrderPlacementService;
import com.restoos.payment.domain.PaymentAttempt;
import com.restoos.payment.domain.PaymentAttemptStatus;
import com.restoos.payment.domain.Refund;
import com.restoos.payment.repository.PaymentAttemptRepository;
import com.restoos.payment.repository.RefundRepository;
import com.restoos.payment.service.PaymentService;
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
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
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
 * Covers TST-PAY-002, TST-PAY-003, TST-PAY-004, TST-PAY-005, TST-REC-001, and TST-CAN-001 (refund)
 * against PostgreSQL 16 + Flyway V9.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
@ActiveProfiles("test")
class PaymentWorkflowIntegrationTest {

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
    private PaymentAttemptRepository attemptRepository;

    @Autowired
    private RefundRepository refundRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private MockMvc mockMvc;

    @Test
    @WithMockUser(username = "owner1", roles = {"OWNER"})
    void webhookHmacIdempotencyMismatchCashReconciliationAndRefundFlow() throws Exception {
        Integer v9Count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM flyway_schema_history WHERE version = '9' AND success = TRUE",
                Integer.class
        );
        assertThat(v9Count).isEqualTo(1);

        // Session 1: Online payment + webhook HMAC + idempotency + linked refund
        DiningArea area = tableManagementService.createArea("Lounge", 1, 10L);
        DiningTable table1 = tableManagementService.createTable("T-51", 4, area.getId(), 10L);
        MenuCategory mains = menuManagementService.createCategory("Mains", 1, 10L);
        MenuItem curry = menuManagementService.createItem(new MenuManagementService.SaveMenuItemCommand(
                mains.getId(), "Dal Makhani", "Slow simmered black lentils",
                new BigDecimal("400.00"), DietaryTag.VEG, null, true), null, 10L);

        TableSessionService.OpenedSessionResult s1 = sessionService.openSession(table1.getId(), table1.getTableCode(), 10L);
        TableSessionService.JoinResult j1 = sessionService.joinTable(table1.getId(), s1.rawJoinCode());
        cartService.addItem(s1.session().getId(), curry.getId(), 1, null);
        orderPlacementService.placeOrderFromCart(s1.session().getId(), j1.customerSession().getId(), "pay-idem-1", null);

        // 1x 400.00 + 5% tax = 420.00 (42000 paise)
        PaymentAttempt attempt1 = paymentService.initiateOnlinePayment(s1.session().getId());
        assertThat(attempt1.getAmount()).isEqualByComparingTo("420.00");
        assertThat(attempt1.getStatus()).isEqualTo(PaymentAttemptStatus.PENDING);

        Cookie c1 = new Cookie("RESTOOS_CSESSION", j1.rawCookieToken());
        mockMvc.perform(get("/customer/payment/" + attempt1.getId()).cookie(c1))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Checking payment")));

        // TST-PAY-002: Invalid HMAC signature rejected 401
        String validPayload = "{\"event\":\"payment.captured\",\"payload\":{\"payment\":{\"entity\":{\"id\":\"pay_ok_1\",\"order_id\":\""
                + attempt1.getGatewayOrderId() + "\",\"amount\":42000,\"currency\":\"INR\"}}}}";
        mockMvc.perform(post("/api/webhooks/razorpay")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-Razorpay-Event-Id", "evt_bad_1")
                        .header("X-Razorpay-Signature", "invalid-hmac")
                        .content(validPayload))
                .andExpect(status().isUnauthorized());

        // TST-PAY-004: Amount mismatch does NOT mark Bill PAID
        String mismatchPayload = "{\"event\":\"payment.captured\",\"payload\":{\"payment\":{\"entity\":{\"id\":\"pay_low_1\",\"order_id\":\""
                + attempt1.getGatewayOrderId() + "\",\"amount\":10000,\"currency\":\"INR\"}}}}";
        String mismatchSig = MockPaymentGateway.computeHmacSha256Hex(
                mismatchPayload.getBytes(StandardCharsets.UTF_8), MockPaymentGateway.MOCK_WEBHOOK_SECRET);
        mockMvc.perform(post("/api/webhooks/razorpay")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-Razorpay-Event-Id", "evt_mismatch_1")
                        .header("X-Razorpay-Signature", mismatchSig)
                        .content(mismatchPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.processingStatus").value("FAILED_VALIDATION"));
        assertThat(billService.getBillById(attempt1.getBillId()).getStatus()).isEqualTo(BillStatus.PAYMENT_PENDING);

        // Re-initiate fresh attempt after mismatch, then TST-PAY-003 valid webhook + duplicate ignored
        PaymentAttempt attempt1b = paymentService.initiateOnlinePayment(s1.session().getId());
        String okPayload = "{\"event\":\"payment.captured\",\"payload\":{\"payment\":{\"entity\":{\"id\":\"pay_ok_2\",\"order_id\":\""
                + attempt1b.getGatewayOrderId() + "\",\"amount\":42000,\"currency\":\"INR\"}}}}";
        String okSig = MockPaymentGateway.computeHmacSha256Hex(
                okPayload.getBytes(StandardCharsets.UTF_8), MockPaymentGateway.MOCK_WEBHOOK_SECRET);

        mockMvc.perform(post("/api/webhooks/razorpay")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-Razorpay-Event-Id", "evt_ok_1")
                        .header("X-Razorpay-Signature", okSig)
                        .content(okPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.processingStatus").value("PROCESSED"));

        mockMvc.perform(post("/api/webhooks/razorpay")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-Razorpay-Event-Id", "evt_ok_1")
                        .header("X-Razorpay-Signature", okSig)
                        .content(okPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.processingStatus").value("IGNORED_DUPLICATE"));

        Bill paidBill = billService.getBillById(attempt1b.getBillId());
        assertThat(paidBill.getStatus()).isEqualTo(BillStatus.PAID);

        // CUS-10 receipt accessible while session open
        mockMvc.perform(get("/customer/receipt").cookie(c1))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("420.00")));

        // TST-CAN-001 (refund): Linked Refund preserves PaymentAttempt and marks Bill REFUNDED
        mockMvc.perform(post("/admin/payments/" + attempt1b.getId() + "/refund")
                        .with(csrf())
                        .param("amount", "420.00")
                        .param("reason", "Customer complaint on dish quality"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/refunds"));

        List<Refund> refunds = refundRepository.findByPaymentAttemptIdOrderByCreatedAtDesc(attempt1b.getId());
        assertThat(refunds).hasSize(1);
        assertThat(billService.getBillById(paidBill.getId()).getStatus()).isEqualTo(BillStatus.REFUNDED);

        // Session 2: TST-PAY-005 Manual Cash + TST-REC-001 Late Online Webhook Conflict
        DiningTable table2 = tableManagementService.createTable("T-52", 4, area.getId(), 10L);
        TableSessionService.OpenedSessionResult s2 = sessionService.openSession(table2.getId(), table2.getTableCode(), 10L);
        TableSessionService.JoinResult j2 = sessionService.joinTable(table2.getId(), s2.rawJoinCode());
        cartService.addItem(s2.session().getId(), curry.getId(), 1, null);
        orderPlacementService.placeOrderFromCart(s2.session().getId(), j2.customerSession().getId(), "pay-idem-2", null);

        PaymentAttempt onlinePending = paymentService.initiateOnlinePayment(s2.session().getId());

        // Staff settles full bill in cash first
        mockMvc.perform(post("/admin/bills/" + onlinePending.getBillId() + "/cash-payment")
                        .with(csrf())
                        .param("amount", "420.00"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/payments"));
        assertThat(billService.getBillById(onlinePending.getBillId()).getStatus()).isEqualTo(BillStatus.PAID);

        // Late online webhook arrives after cash settlement -> CONFLICT_RECONCILIATION_REQUIRED
        String latePayload = "{\"event\":\"payment.captured\",\"payload\":{\"payment\":{\"entity\":{\"id\":\"pay_late_1\",\"order_id\":\""
                + onlinePending.getGatewayOrderId() + "\",\"amount\":42000,\"currency\":\"INR\"}}}}";
        String lateSig = MockPaymentGateway.computeHmacSha256Hex(
                latePayload.getBytes(StandardCharsets.UTF_8), MockPaymentGateway.MOCK_WEBHOOK_SECRET);

        mockMvc.perform(post("/api/webhooks/razorpay")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-Razorpay-Event-Id", "evt_late_1")
                        .header("X-Razorpay-Signature", lateSig)
                        .content(latePayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.processingStatus").value("CONFLICT_RECONCILIATION"));

        PaymentAttempt conflict = attemptRepository.findById(onlinePending.getId()).orElseThrow();
        assertThat(conflict.getStatus()).isEqualTo(PaymentAttemptStatus.CONFLICT_RECONCILIATION_REQUIRED);

        mockMvc.perform(get("/admin/payments"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("CONFLICT_RECONCILIATION_REQUIRED")));

        mockMvc.perform(get("/admin/refunds"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Refund Management")));
    }
}


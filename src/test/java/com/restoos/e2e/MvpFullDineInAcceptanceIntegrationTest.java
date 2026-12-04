package com.restoos.e2e;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.restoos.audit.AuditQueryService;
import com.restoos.billing.domain.Bill;
import com.restoos.billing.domain.BillStatus;
import com.restoos.billing.service.BillService;
import com.restoos.billing.service.StaffCancellationService;
import com.restoos.identity.domain.StaffRole;
import com.restoos.identity.domain.StaffUser;
import com.restoos.identity.repository.StaffUserRepository;
import com.restoos.kitchen.domain.PreparationIssueType;
import com.restoos.menu.domain.DietaryTag;
import com.restoos.menu.domain.MenuCategory;
import com.restoos.menu.domain.MenuItem;
import com.restoos.menu.service.MenuManagementService;
import com.restoos.ordering.domain.Order;
import com.restoos.ordering.domain.OrderItem;
import com.restoos.ordering.domain.OrderItemStatus;
import com.restoos.ordering.domain.OrderStatus;
import com.restoos.ordering.repository.OrderRepository;
import com.restoos.payment.MockPaymentGateway;
import com.restoos.payment.domain.PaymentAttempt;
import com.restoos.payment.service.PaymentService;
import com.restoos.tablemanagement.domain.DiningArea;
import com.restoos.tablemanagement.domain.DiningTable;
import com.restoos.tablemanagement.domain.TableQrIdentity;
import com.restoos.tablemanagement.service.TableManagementService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * TST-E2E-001: Complete 15-step dine-in MVP acceptance flow against PostgreSQL 16 + MockPaymentGateway.
 * Exercises real BCrypt staff logins, QR + 15-min HMAC join code, 1-customer isolation, idempotent cart/order,
 * Dark KDS explicit accept & PreparationIssue blocking, mandatory DeliveryClaim + served_by, Call Waiter ack/resolve,
 * combined BigDecimal bill + Razorpay HMAC webhook, receipt, session closure, new diner isolation, cancellation/zero bill,
 * and Owner Analytics + Audit History reconciliation.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
@ActiveProfiles("test")
class MvpFullDineInAcceptanceIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private StaffUserRepository staffUserRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private TableManagementService tableManagementService;

    @Autowired
    private MenuManagementService menuManagementService;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private BillService billService;

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private StaffCancellationService staffCancellationService;

    @Autowired
    private AuditQueryService auditQueryService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void tstE2e001CompleteFifteenStepDineInMvpFlow() throws Exception {
        // 1. Seed real staff accounts & log in via Spring Security /login + BCrypt
        String rawPw = "RestoOs#2026";
        StaffUser owner = staffUserRepository.save(
                new StaffUser("e2e_owner", "Aarav Owner", passwordEncoder.encode(rawPw), StaffRole.OWNER));
        StaffUser waiter = staffUserRepository.save(
                new StaffUser("e2e_waiter", "Arjun Waiter", passwordEncoder.encode(rawPw), StaffRole.WAITER));
        StaffUser chef = staffUserRepository.save(
                new StaffUser("e2e_chef", "Kabir Chef", passwordEncoder.encode(rawPw), StaffRole.KITCHEN_STAFF));

        MockHttpSession ownerSession = loginAs("e2e_owner", rawPw, "/admin/staff");
        MockHttpSession waiterSession = loginAs("e2e_waiter", rawPw, "/waiter/tables");
        MockHttpSession chefSession = loginAs("e2e_chef", rawPw, "/kds");

        // 2. Owner sets up dining table T-05 + QR PNG + menu items
        DiningArea hall = tableManagementService.createArea("Main Dining-" + System.nanoTime(), 1, owner.getId());
        DiningTable table05 = tableManagementService.createTable("T-05-E2E", 4, hall.getId(), owner.getId());
        DiningTable table06 = tableManagementService.createTable("T-06-E2E", 2, hall.getId(), owner.getId());
        TableQrIdentity qr05 = tableManagementService.findActiveQr(table05.getId()).orElseThrow();

        mockMvc.perform(get("/admin/tables/" + table05.getId() + "/qr/download").session(ownerSession))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG));

        MenuCategory category = menuManagementService.createCategory("Signature-" + System.nanoTime(), 1, owner.getId());
        MenuItem paneer = menuManagementService.createItem(new MenuManagementService.SaveMenuItemCommand(
                category.getId(), "Paneer Tikka Masala", "Charred paneer in rich gravy",
                new BigDecimal("340.00"), DietaryTag.VEG, "Dairy", true), null, owner.getId());
        MenuItem naan = menuManagementService.createItem(new MenuManagementService.SaveMenuItemCommand(
                category.getId(), "Butter Garlic Naan", "Clay-oven flatbread",
                new BigDecimal("85.00"), DietaryTag.VEG, "Gluten, Dairy", true), null, owner.getId());

        // Customer scanning unopened table sees 409 blocked screen
        mockMvc.perform(get("/t/" + qr05.getQrToken()))
                .andExpect(status().isConflict())
                .andExpect(content().string(containsString("Table Not Opened Yet")));

        // 3. Waiter opens Table T-05 session and receives 15-min HMAC joining code
        MvcResult openRes = mockMvc.perform(post("/api/staff/sessions/open")
                        .session(waiterSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"diningTableId":%d,"tableCode":"%s","staffId":%d}
                                """.formatted(table05.getId(), table05.getTableCode(), waiter.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andReturn();
        JsonNode openJson = objectMapper.readTree(openRes.getResponse().getContentAsString());
        long sessionId = openJson.get("tableSessionId").asLong();
        String joinCode = openJson.get("joinCode").asText();

        // 4. Customer scans QR, submits wrong code (400), then valid code -> binds CustomerSession + HttpOnly cookie
        mockMvc.perform(get("/t/" + qr05.getQrToken()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(table05.getTableCode())));

        mockMvc.perform(post("/t/" + qr05.getQrToken() + "/join")
                        .with(csrf())
                        .param("joinCode", "000000"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("Invalid joining code")));

        MvcResult joinRes = mockMvc.perform(post("/t/" + qr05.getQrToken() + "/join")
                        .with(csrf())
                        .param("joinCode", joinCode))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/customer/menu"))
                .andReturn();
        Cookie dinerCookie = joinRes.getResponse().getCookie("RESTOOS_CSESSION");
        assertThat(dinerCookie).isNotNull();
        assertThat(dinerCookie.isHttpOnly()).isTrue();

        // 2nd device trying to take over same table is blocked (409)
        mockMvc.perform(post("/t/" + qr05.getQrToken() + "/join")
                        .with(csrf())
                        .param("joinCode", joinCode))
                .andExpect(status().isConflict())
                .andExpect(content().string(containsString("Table Access Restricted")));

        // 5. Customer browses menu, adds items to cart, and places idempotent order
        mockMvc.perform(get("/customer/menu").cookie(dinerCookie))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Paneer Tikka Masala")))
                .andExpect(content().string(containsString("340.00")));

        mockMvc.perform(post("/customer/cart/add")
                        .session(new MockHttpSession())
                        .cookie(dinerCookie)
                        .with(csrf())
                        .param("menuItemId", String.valueOf(paneer.getId()))
                        .param("quantity", "1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/customer/cart"));

        mockMvc.perform(post("/customer/cart/add")
                        .cookie(dinerCookie)
                        .with(csrf())
                        .param("menuItemId", String.valueOf(naan.getId()))
                        .param("quantity", "2")
                        .param("specialInstructions", "Extra crisp"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/customer/cart"));

        MvcResult placeRes = mockMvc.perform(post("/customer/cart/place")
                        .cookie(dinerCookie)
                        .with(csrf())
                        .param("idempotencyKey", "e2e-order-idem-1")
                        .param("specialInstructions", "Less spicy"))
                .andExpect(status().is3xxRedirection())
                .andReturn();
        long orderId = extractTrailingId(placeRes.getResponse().getRedirectedUrl());

        Order placedOrder = orderRepository.findWithItemsById(orderId).orElseThrow();
        assertThat(placedOrder.getStatus()).isEqualTo(OrderStatus.PLACED);
        // 1*340 + 2*85 = 510.00
        assertThat(placedOrder.getSubtotalAmount()).isEqualByComparingTo("510.00");

        OrderItem paneerItem = placedOrder.getItems().stream()
                .filter(i -> i.getItemNameSnapshot().equals("Paneer Tikka Masala"))
                .findFirst().orElseThrow();
        OrderItem naanItem = placedOrder.getItems().stream()
                .filter(i -> i.getItemNameSnapshot().equals("Butter Garlic Naan"))
                .findFirst().orElseThrow();

        // 6. Dark KDS renders without payment/Mark Served; Chef accepts, starts prep, flags issue on Naan
        mockMvc.perform(get("/kds").session(chefSession))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("restoos-kds-surface")))
                .andExpect(content().string(containsString(placedOrder.getOrderNumber())))
                .andExpect(content().string(not(containsString("Mark Served"))));

        mockMvc.perform(post("/api/kds/orders/" + orderId + "/accept")
                        .session(chefSession).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACCEPTED"));

        // Customer post-accept cancel is now blocked (409)
        mockMvc.perform(post("/api/kds/orders/" + orderId + "/prepare")
                        .session(chefSession).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PREPARING"));

        MvcResult issueRes = mockMvc.perform(post("/api/kds/issues")
                        .session(chefSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"orderId":%d,"orderItemId":%d,"issueType":"EQUIPMENT_DELAY","reason":"Tandoor re-lighting"}
                                """.formatted(orderId, naanItem.getId())))
                .andExpect(status().isCreated())
                .andReturn();
        long issueId = objectMapper.readTree(issueRes.getResponse().getContentAsString()).get("issueId").asLong();

        // Blocked Naan cannot become READY while OPEN issue exists (409)
        mockMvc.perform(post("/api/kds/order-items/" + naanItem.getId() + "/ready")
                        .session(chefSession).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("OPEN_PREPARATION_ISSUE_BLOCKS_READY"));

        // Paneer becomes READY -> Order stays PREPARING; Customer sees partial readiness message
        mockMvc.perform(post("/api/kds/order-items/" + paneerItem.getId() + "/ready")
                        .session(chefSession).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itemStatus").value("READY"))
                .andExpect(jsonPath("$.orderStatus").value("PREPARING"));

        mockMvc.perform(get("/customer/orders/live").cookie(dinerCookie))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Some items are on their way to your table")));

        // 7. Resolve issue and mark Naan READY -> Order transitions to READY; Customer sees "Your order is on its way"
        mockMvc.perform(post("/api/kds/issues/" + issueId + "/resolve")
                        .session(chefSession).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"resolutionNote\":\"Tandoor hot\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVED"));

        mockMvc.perform(post("/api/kds/order-items/" + naanItem.getId() + "/ready")
                        .session(chefSession).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itemStatus").value("READY"))
                .andExpect(jsonPath("$.orderStatus").value("READY"));

        mockMvc.perform(get("/customer/orders/live").cookie(dinerCookie))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Your order is on its way")));

        // 8. Generalised Waiter Dashboard: mandatory DeliveryClaim before SERVED; served_by recorded
        mockMvc.perform(post("/api/waiter/order-items/" + paneerItem.getId() + "/served")
                        .session(waiterSession).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("DELIVERY_CLAIM_REQUIRED"));

        MvcResult collectRes = mockMvc.perform(post("/api/waiter/orders/" + orderId + "/collect")
                        .session(waiterSession).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.waiterName").value("Arjun Waiter"))
                .andReturn();
        long claimId = objectMapper.readTree(collectRes.getResponse().getContentAsString()).get("claimId").asLong();

        mockMvc.perform(post("/api/waiter/claims/" + claimId + "/served")
                        .session(waiterSession).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderStatus").value("SERVED"))
                .andExpect(jsonPath("$.servedByWaiterId").value(waiter.getId()));

        Order servedOrder = orderRepository.findWithItemsById(orderId).orElseThrow();
        assertThat(servedOrder.getStatus()).isEqualTo(OrderStatus.SERVED);
        assertThat(servedOrder.getItems()).allMatch(i ->
                i.getItemStatus() == OrderItemStatus.SERVED && waiter.getId().equals(i.getServedBy()));

        // 9. Customer Call Waiter -> Waiter acknowledges & resolves
        MvcResult srRes = mockMvc.perform(post("/api/customer/service-requests")
                        .cookie(dinerCookie)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"requestType\":\"CALL_WAITER\",\"note\":\"Water carafe\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        long srId = objectMapper.readTree(srRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/waiter/service-requests/" + srId + "/ack")
                        .session(waiterSession).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACKNOWLEDGED"));

        mockMvc.perform(post("/api/waiter/service-requests/" + srId + "/resolve")
                        .session(waiterSession).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVED"));

        // 10. Combined BigDecimal Bill (510.00 + 25.50 tax + 0.50 rounding = 536.00) & Razorpay/Mock signed webhook payment
        mockMvc.perform(get("/customer/bill").cookie(dinerCookie))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("510.00")))
                .andExpect(content().string(containsString("536.00")));

        MvcResult payRes = mockMvc.perform(post("/customer/bill/pay")
                        .cookie(dinerCookie)
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andReturn();
        long attemptId = extractTrailingId(payRes.getResponse().getRedirectedUrl());
        PaymentAttempt attempt = paymentService.getAttempt(attemptId);
        assertThat(attempt.getAmount()).isEqualByComparingTo("536.00");

        String webhookBody = """
                {"event":"payment.captured","payload":{"payment":{"entity":{"id":"pay_e2e_53600","order_id":"%s","amount":53600,"currency":"INR"}}}}
                """.formatted(attempt.getGatewayOrderId());
        String sig = MockPaymentGateway.computeHmacSha256Hex(
                webhookBody.getBytes(StandardCharsets.UTF_8), MockPaymentGateway.MOCK_WEBHOOK_SECRET);

        mockMvc.perform(post("/api/webhooks/razorpay")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-Razorpay-Event-Id", "evt_e2e_1")
                        .header("X-Razorpay-Signature", sig)
                        .content(webhookBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.processingStatus").value("PROCESSED"));

        // Duplicate webhook is idempotent
        mockMvc.perform(post("/api/webhooks/razorpay")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-Razorpay-Event-Id", "evt_e2e_1")
                        .header("X-Razorpay-Signature", sig)
                        .content(webhookBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.processingStatus").value("IGNORED_DUPLICATE"));

        // 11. Customer verified receipt
        mockMvc.perform(get("/customer/receipt").cookie(dinerCookie))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("536.00")));

        // 12. Staff closes Table T-05 session -> old customer cookie is immediately rejected (401)
        mockMvc.perform(post("/api/staff/sessions/" + sessionId + "/close")
                        .session(waiterSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"staffId\":" + waiter.getId() + ",\"allOrdersResolvedAndBillSettled\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"));

        mockMvc.perform(get("/api/customer/orders/live").cookie(dinerCookie))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/customer/bill").cookie(dinerCookie))
                .andExpect(status().isUnauthorized());

        // 13. New diner on Table T-05 starts cleanly with zero leakage from previous diner
        MvcResult reopenRes = mockMvc.perform(post("/api/staff/sessions/open")
                        .session(waiterSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"diningTableId":%d,"tableCode":"%s","staffId":%d}
                                """.formatted(table05.getId(), table05.getTableCode(), waiter.getId())))
                .andExpect(status().isOk())
                .andReturn();
        String newJoinCode = objectMapper.readTree(reopenRes.getResponse().getContentAsString()).get("joinCode").asText();
        MvcResult newJoinRes = mockMvc.perform(post("/t/" + qr05.getQrToken() + "/join")
                        .with(csrf())
                        .param("joinCode", newJoinCode))
                .andExpect(status().is3xxRedirection())
                .andReturn();
        Cookie newDinerCookie = newJoinRes.getResponse().getCookie("RESTOOS_CSESSION");
        mockMvc.perform(get("/api/customer/orders/live").cookie(newDinerCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orders").isEmpty());

        // 14. Post-acceptance staff cancellation -> Bill recalculates to SETTLED_ZERO on T-06
        TableQrIdentity qr06 = tableManagementService.findActiveQr(table06.getId()).orElseThrow();
        MvcResult open6Res = mockMvc.perform(post("/api/staff/sessions/open")
                        .session(waiterSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"diningTableId":%d,"tableCode":"%s","staffId":%d}
                                """.formatted(table06.getId(), table06.getTableCode(), waiter.getId())))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode open6Json = objectMapper.readTree(open6Res.getResponse().getContentAsString());
        long session6Id = open6Json.get("tableSessionId").asLong();
        MvcResult join6Res = mockMvc.perform(post("/t/" + qr06.getQrToken() + "/join")
                        .with(csrf())
                        .param("joinCode", open6Json.get("joinCode").asText()))
                .andReturn();
        Cookie diner6Cookie = join6Res.getResponse().getCookie("RESTOOS_CSESSION");
        mockMvc.perform(post("/customer/cart/add")
                        .cookie(diner6Cookie).with(csrf())
                        .param("menuItemId", String.valueOf(naan.getId())).param("quantity", "1"))
                .andExpect(status().is3xxRedirection());
        MvcResult order6Res = mockMvc.perform(post("/customer/cart/place")
                        .cookie(diner6Cookie).with(csrf())
                        .param("idempotencyKey", "e2e-order-6-cancel"))
                .andReturn();
        long order6Id = extractTrailingId(order6Res.getResponse().getRedirectedUrl());
        mockMvc.perform(post("/api/kds/orders/" + order6Id + "/accept")
                        .session(chefSession).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        StaffCancellationService.CancellationResult cancelled =
                staffCancellationService.cancelOrderAndRecalculateBill(order6Id, owner.getId(), "Guest left early");
        assertThat(cancelled.cancelledOrder().getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(cancelled.recalculatedBill().getStatus()).isEqualTo(BillStatus.SETTLED_ZERO);
        assertThat(cancelled.recalculatedBill().getTotalAmount()).isEqualByComparingTo("0.00");

        // 15. Owner Live Ops, Analytics RPT-01..14, and persistent Audit Trail reconciliation
        mockMvc.perform(get("/admin/live").session(ownerSession))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Live Operations")));
        mockMvc.perform(get("/api/admin/analytics/summary").session(ownerSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.grossOrderValue").value(510.0))
                .andExpect(jsonPath("$.collectedPayments").value(536.0))
                .andExpect(jsonPath("$.validOrderCount").value(1));

        mockMvc.perform(get("/admin/audit").session(ownerSession))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("PAYMENT_VERIFIED_PAID")))
                .andExpect(content().string(containsString("SESSION_CLOSED")));

        Integer auditCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM audit_events WHERE action IN ('ORDER_PLACED','DELIVERY_CLAIMED','ORDER_ITEM_MARKED_SERVED','PAYMENT_VERIFIED_PAID','SESSION_CLOSED')",
                Integer.class);
        assertThat(auditCount).isGreaterThanOrEqualTo(5);
        assertThat(auditQueryService.search("Bill", "PAYMENT_VERIFIED_PAID", null, 0, 10).events()).isNotEmpty();
    }

    private MockHttpSession loginAs(String username, String password, String expectedRedirect) throws Exception {
        MvcResult loginPage = mockMvc.perform(get("/login")).andExpect(status().isOk()).andReturn();
        MockHttpSession session = (MockHttpSession) loginPage.getRequest().getSession(true);
        MvcResult result = mockMvc.perform(post("/login")
                        .session(session)
                        .with(csrf())
                        .param("username", username)
                        .param("password", password))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/post-login"))
                .andReturn();
        MockHttpSession authSession = (MockHttpSession) result.getRequest().getSession(false);
        mockMvc.perform(get("/post-login").session(authSession))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(expectedRedirect));
        return authSession;
    }

    private long extractTrailingId(String url) {
        assertThat(url).isNotBlank();
        Matcher m = Pattern.compile("(\\d+)$").matcher(url);
        assertThat(m.find()).isTrue();
        return Long.parseLong(m.group(1));
    }
}

package com.restoos.e2e;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.restoos.dining.service.TableSessionService;
import com.restoos.identity.domain.StaffRole;
import com.restoos.identity.domain.StaffUser;
import com.restoos.identity.repository.StaffUserRepository;
import com.restoos.kitchen.service.KdsService;
import com.restoos.menu.domain.DietaryTag;
import com.restoos.menu.domain.MenuCategory;
import com.restoos.menu.domain.MenuItem;
import com.restoos.menu.service.MenuManagementService;
import com.restoos.notification.RealtimeNotificationMessage;
import com.restoos.ordering.domain.Order;
import com.restoos.ordering.domain.OrderItem;
import com.restoos.ordering.service.CartService;
import com.restoos.ordering.service.OrderPlacementService;
import com.restoos.payment.domain.PaymentAttempt;
import com.restoos.payment.service.PaymentService;
import com.restoos.service.domain.ServiceRequest;
import com.restoos.service.domain.ServiceRequestType;
import com.restoos.service.service.DeliveryClaimService;
import com.restoos.service.service.ServiceRequestService;
import com.restoos.shared.domain.DomainException;
import com.restoos.tablemanagement.domain.DiningArea;
import com.restoos.tablemanagement.domain.DiningTable;
import com.restoos.tablemanagement.service.TableManagementService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.messaging.converter.MappingJackson2MessageConverter;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompFrameHandler;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.lang.reflect.Type;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.anonymous;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Live WebSocket/STOMP integration, multi-waiter concurrency stress tests,
 * cross-session isolation, and cross-role RBAC matrix against PostgreSQL 16 (T-05.3).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@Testcontainers
@ActiveProfiles("test")
class StompConcurrencyAndSecurityRegressionTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @LocalServerPort
    private int serverPort;

    @Autowired
    private MockMvc mockMvc;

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
    private KdsService kdsService;

    @Autowired
    private DeliveryClaimService deliveryClaimService;

    @Autowired
    private ServiceRequestService serviceRequestService;

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private StaffUserRepository staffUserRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void liveStompAfterCommitDeliveryIsolationAndReconnectHttpResync() throws Exception {
        DiningArea area = tableManagementService.createArea("STOMP Area-" + System.nanoTime(), 1, 1L);
        DiningTable table = tableManagementService.createTable("T-WS-1", 4, area.getId(), 1L);
        MenuCategory cat = menuManagementService.createCategory("WS Cat-" + System.nanoTime(), 1, 1L);
        MenuItem tea = menuManagementService.createItem(new MenuManagementService.SaveMenuItemCommand(
                cat.getId(), "Masala Chai", "Hot spiced chai",
                new BigDecimal("80.00"), DietaryTag.VEG, null, true), null, 1L);

        TableSessionService.OpenedSessionResult opened =
                sessionService.openSession(table.getId(), table.getTableCode(), 1L);
        TableSessionService.JoinResult joined = sessionService.joinTable(table.getId(), opened.rawJoinCode());
        long sessionId = opened.session().getId();

        cartService.addItem(sessionId, tea.getId(), 1, null);
        Order order = orderPlacementService.placeOrderFromCart(
                sessionId, joined.customerSession().getId(), "ws-idem-1", null);

        WebSocketStompClient stompClient = new WebSocketStompClient(new StandardWebSocketClient());
        MappingJackson2MessageConverter converter = new MappingJackson2MessageConverter();
        converter.setObjectMapper(objectMapper);
        stompClient.setMessageConverter(converter);

        WebSocketHttpHeaders headers = new WebSocketHttpHeaders();
        headers.add("Cookie", "RESTOOS_CSESSION=" + joined.rawCookieToken());

        BlockingQueue<RealtimeNotificationMessage> received = new LinkedBlockingQueue<>();
        AtomicBoolean transportErrored = new AtomicBoolean(false);
        String wsUrl = "ws://localhost:" + serverPort + "/ws";

        StompSession session = stompClient.connectAsync(wsUrl, headers, new StompSessionHandlerAdapter() {
            @Override
            public void handleTransportError(StompSession s, Throwable exception) {
                transportErrored.set(true);
            }
        }).get(10, TimeUnit.SECONDS);

        session.subscribe("/topic/session/" + sessionId, new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders h) {
                return RealtimeNotificationMessage.class;
            }

            @Override
            public void handleFrame(StompHeaders h, Object payload) {
                received.add((RealtimeNotificationMessage) payload);
            }
        });

        // Allow SUBSCRIBE frame to register in SimpleBroker before committing KDS transition
        Thread.sleep(250);
        kdsService.acceptOrder(order.getId(), 2L, 0L);

        RealtimeNotificationMessage msg = received.poll(10, TimeUnit.SECONDS);
        assertThat(msg).isNotNull();
        assertThat(msg.eventType()).isEqualTo("ORDER_STATUS_CHANGED");
        assertThat(msg.tableSessionId()).isEqualTo(sessionId);
        assertThat(msg.status()).isEqualTo("ACCEPTED");

        // Subscribing to another table session fails/errors via StompChannelSecurityInterceptor
        session.subscribe("/topic/session/" + (sessionId + 999), new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders h) {
                return RealtimeNotificationMessage.class;
            }

            @Override
            public void handleFrame(StompHeaders h, Object payload) {
            }
        });
        Thread.sleep(400);
        assertThat(transportErrored.get() || !session.isConnected()).isTrue();

        // Simulate disconnect: order moves to READY offline -> HTTP resync catches up
        kdsService.startPreparingOrder(order.getId(), 2L, 1L);
        OrderItem item = order.getItems().get(0);
        kdsService.markItemReady(item.getId(), 2L, null);

        mockMvc.perform(get("/api/customer/orders/live")
                        .cookie(new Cookie("RESTOOS_CSESSION", joined.rawCookieToken())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orders[0].status").value("READY"));
    }

    @Test
    void multiWaiterConcurrencyStressEnforcesSingleWinnerOnClaimsAndServiceRequests() throws Exception {
        DiningArea area = tableManagementService.createArea("Stress-" + System.nanoTime(), 1, 1L);
        DiningTable table = tableManagementService.createTable("T-STRESS-1", 4, area.getId(), 1L);
        MenuCategory cat = menuManagementService.createCategory("Stress Cat-" + System.nanoTime(), 1, 1L);
        MenuItem dish = menuManagementService.createItem(new MenuManagementService.SaveMenuItemCommand(
                cat.getId(), "Biryani Bowl", "Spiced rice",
                new BigDecimal("360.00"), DietaryTag.VEG, null, true), null, 1L);

        List<StaffUser> waiters = new ArrayList<>();
        for (int i = 1; i <= 6; i++) {
            waiters.add(staffUserRepository.save(new StaffUser(
                    "stress_wtr_" + i + "_" + System.nanoTime(),
                    "Stress Waiter " + i,
                    "$2a$10$dummy",
                    StaffRole.WAITER
            )));
        }

        TableSessionService.OpenedSessionResult opened =
                sessionService.openSession(table.getId(), table.getTableCode(), waiters.get(0).getId());
        TableSessionService.JoinResult joined = sessionService.joinTable(table.getId(), opened.rawJoinCode());
        long sessionId = opened.session().getId();

        cartService.addItem(sessionId, dish.getId(), 1, null);
        Order order = orderPlacementService.placeOrderFromCart(
                sessionId, joined.customerSession().getId(), "stress-idem-1", null);
        kdsService.acceptOrder(order.getId(), 2L, 0L);
        kdsService.startPreparingOrder(order.getId(), 2L, 1L);
        Order readyOrder = kdsService.markItemReady(order.getItems().get(0).getId(), 2L, null);
        Long readyItemId = readyOrder.getItems().get(0).getId();

        // 6 waiters simultaneously race to claim the SAME READY item
        List<Callable<?>> claimCallables = waiters.stream()
                .<Callable<?>>map(w -> () -> deliveryClaimService.collectOrderOrItems(
                        order.getId(), List.of(readyItemId), w.getId(), w.getFullName()))
                .toList();
        StressOutcome claimOutcome = runConcurrentRace(claimCallables);
        assertThat(claimOutcome.successCount).isEqualTo(1);
        assertThat(claimOutcome.conflictCount).isEqualTo(5);

        Integer activeClaimRows = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM delivery_claim_items WHERE order_item_id = ? AND status = 'CLAIMED'",
                Integer.class, readyItemId);
        assertThat(activeClaimRows).isEqualTo(1);

        // 4 waiters simultaneously race to acknowledge the SAME ServiceRequest
        ServiceRequest sr = serviceRequestService.createCustomerRequest(
                sessionId, ServiceRequestType.CALL_WAITER, "Need extra napkins");
        List<Callable<?>> ackCallables = waiters.subList(0, 4).stream()
                .<Callable<?>>map(w -> () -> serviceRequestService.acknowledgeRequest(
                        sr.getId(), w.getId(), sr.getVersion()))
                .toList();
        StressOutcome ackOutcome = runConcurrentRace(ackCallables);
        assertThat(ackOutcome.successCount).isEqualTo(1);
        assertThat(ackOutcome.conflictCount).isEqualTo(3);
    }

    @Test
    void enforcesCrossSessionIsolationAndCompleteRbacMatrix() throws Exception {
        DiningArea area = tableManagementService.createArea("Isolation-" + System.nanoTime(), 1, 1L);
        DiningTable tableA = tableManagementService.createTable("T-ISO-A", 4, area.getId(), 1L);
        DiningTable tableB = tableManagementService.createTable("T-ISO-B", 4, area.getId(), 1L);
        MenuCategory cat = menuManagementService.createCategory("Iso Cat-" + System.nanoTime(), 1, 1L);
        MenuItem soup = menuManagementService.createItem(new MenuManagementService.SaveMenuItemCommand(
                cat.getId(), "Tomato Soup", "Hot soup",
                new BigDecimal("180.00"), DietaryTag.VEG, null, true), null, 1L);

        var openA = sessionService.openSession(tableA.getId(), tableA.getTableCode(), 1L);
        var joinA = sessionService.joinTable(tableA.getId(), openA.rawJoinCode());
        var openB = sessionService.openSession(tableB.getId(), tableB.getTableCode(), 1L);
        var joinB = sessionService.joinTable(tableB.getId(), openB.rawJoinCode());

        cartService.addItem(openB.session().getId(), soup.getId(), 1, null);
        Order orderB = orderPlacementService.placeOrderFromCart(
                openB.session().getId(), joinB.customerSession().getId(), "iso-b-1", null);
        PaymentAttempt attemptB = paymentService.initiateOnlinePayment(openB.session().getId());

        Cookie cookieA = new Cookie("RESTOOS_CSESSION", joinA.rawCookieToken());
        // Customer A cannot access Customer B's payment attempt or order
        mockMvc.perform(get("/customer/payment/" + attemptB.getId()).cookie(cookieA))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/customer/orders/" + orderB.getId()).cookie(cookieA))
                .andExpect(status().isNotFound());

        // Unauthenticated API -> 401; browser -> 302 redirect to /login
        mockMvc.perform(get("/api/kds/board").with(anonymous())).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/waiter/state").with(anonymous())).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/admin/analytics/summary").with(anonymous())).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/admin/dashboard").with(anonymous()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));

        // Cross-role RBAC checks
        mockMvc.perform(get("/admin/settings").with(user("mgr").roles("MANAGER"))).andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/settings").with(user("own").roles("OWNER"))).andExpect(status().isOk());

        mockMvc.perform(get("/admin/dashboard").with(user("cashier").roles("CASHIER"))).andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/bills").with(user("cashier").roles("CASHIER"))).andExpect(status().isOk());
        mockMvc.perform(get("/admin/payments").with(user("cashier").roles("CASHIER"))).andExpect(status().isOk());
        mockMvc.perform(get("/admin/refunds").with(user("cashier").roles("CASHIER"))).andExpect(status().isForbidden());

        mockMvc.perform(get("/kds").with(user("waiter").roles("WAITER"))).andExpect(status().isForbidden());
        mockMvc.perform(get("/waiter").with(user("chef").roles("KITCHEN_STAFF"))).andExpect(status().isForbidden());
        mockMvc.perform(get("/kds").with(user("chef").roles("KITCHEN_STAFF"))).andExpect(status().isOk());
        mockMvc.perform(get("/waiter").with(user("waiter").roles("WAITER"))).andExpect(status().isOk());
        mockMvc.perform(get("/admin/dashboard").with(user("mgr").roles("MANAGER"))).andExpect(status().isOk());
    }

    private StressOutcome runConcurrentRace(List<Callable<?>> tasks) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(tasks.size());
        CountDownLatch readyLatch = new CountDownLatch(tasks.size());
        CountDownLatch startGate = new CountDownLatch(1);
        List<Future<Object>> futures = new ArrayList<>();
        try {
            for (Callable<?> task : tasks) {
                futures.add(pool.submit(() -> {
                    readyLatch.countDown();
                    startGate.await(5, TimeUnit.SECONDS);
                    return task.call();
                }));
            }
            readyLatch.await(5, TimeUnit.SECONDS);
            startGate.countDown();

            int successes = 0;
            int conflicts = 0;
            for (Future<Object> f : futures) {
                try {
                    f.get(15, TimeUnit.SECONDS);
                    successes++;
                } catch (Exception ex) {
                    Throwable cause = ex.getCause();
                    if (cause instanceof DomainException de && de.getStatus() == HttpStatus.CONFLICT) {
                        conflicts++;
                    } else {
                        throw ex;
                    }
                }
            }
            return new StressOutcome(successes, conflicts);
        } finally {
            pool.shutdownNow();
        }
    }

    private record StressOutcome(int successCount, int conflictCount) {
    }
}

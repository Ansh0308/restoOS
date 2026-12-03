package com.restoos.service;

import com.restoos.dining.service.TableSessionService;
import com.restoos.identity.domain.StaffRole;
import com.restoos.identity.domain.StaffUser;
import com.restoos.identity.repository.StaffUserRepository;
import com.restoos.kitchen.domain.PreparationIssue;
import com.restoos.kitchen.domain.PreparationIssueStatus;
import com.restoos.kitchen.domain.PreparationIssueType;
import com.restoos.kitchen.service.KdsService;
import com.restoos.menu.domain.DietaryTag;
import com.restoos.menu.domain.MenuCategory;
import com.restoos.menu.domain.MenuItem;
import com.restoos.menu.repository.MenuCategoryRepository;
import com.restoos.menu.repository.MenuItemRepository;
import com.restoos.ordering.domain.Order;
import com.restoos.ordering.domain.OrderItem;
import com.restoos.ordering.domain.OrderItemStatus;
import com.restoos.ordering.domain.OrderStatus;
import com.restoos.ordering.service.CartService;
import com.restoos.ordering.service.OrderPlacementService;
import com.restoos.service.domain.DeliveryClaim;
import com.restoos.service.domain.DeliveryClaimStatus;
import com.restoos.service.domain.ServiceRequest;
import com.restoos.service.domain.ServiceRequestStatus;
import com.restoos.service.domain.ServiceRequestType;
import com.restoos.service.service.DeliveryClaimService;
import com.restoos.service.service.ServiceRequestService;
import com.restoos.shared.domain.DomainException;
import com.restoos.tablemanagement.domain.DiningArea;
import com.restoos.tablemanagement.domain.DiningTable;
import com.restoos.tablemanagement.repository.DiningAreaRepository;
import com.restoos.tablemanagement.repository.DiningTableRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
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
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * TST-KDS-001/002, TST-WTR-001..003, TST-SR-002 PostgreSQL 16 integration & concurrency suite:
 * verifies Flyway V8, PreparationIssue blocking, partial readiness + independent claims,
 * uq_active_claim_per_order_item race (409), @Version ServiceRequest ack race (409),
 * served_by persistence, and claim release/reassign recovery.
 */
@SpringBootTest
@Testcontainers
@ActiveProfiles("test")
class KdsAndWaiterPgConcurrencyIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private DiningAreaRepository diningAreaRepository;

    @Autowired
    private DiningTableRepository diningTableRepository;

    @Autowired
    private MenuCategoryRepository categoryRepository;

    @Autowired
    private MenuItemRepository menuItemRepository;

    @Autowired
    private StaffUserRepository staffUserRepository;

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
    private JdbcTemplate jdbcTemplate;

    @Test
    void fullKdsAndWaiterClaimLifecycleAndConcurrencyGuardsAgainstPostgres16() throws Exception {
        // Verify Flyway V8 executed cleanly
        Integer v8Count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM flyway_schema_history WHERE version = '8' AND success = TRUE",
                Integer.class
        );
        assertThat(v8Count).isEqualTo(1);

        // Seed table, menu items, staff, session, and order
        DiningArea area = diningAreaRepository.save(new DiningArea("Patio-" + System.nanoTime(), 1));
        DiningTable table = diningTableRepository.save(new DiningTable("T-42", 4, area));
        MenuCategory category = categoryRepository.save(new MenuCategory("Mains-" + System.nanoTime(), 1));
        MenuItem itemA = menuItemRepository.save(new MenuItem(
                category, "Smoked Paneer", "Grilled", new BigDecimal("350.00"), DietaryTag.VEG, null, null, true));
        MenuItem itemB = menuItemRepository.save(new MenuItem(
                category, "Mango Lassi", "Chilled", new BigDecimal("140.00"), DietaryTag.VEG, null, null, true));

        StaffUser waiter1 = staffUserRepository.save(new StaffUser("wtr_arjun", "Arjun", "$2a$10$hash1", StaffRole.WAITER));
        StaffUser waiter2 = staffUserRepository.save(new StaffUser("wtr_meera", "Meera", "$2a$10$hash2", StaffRole.WAITER));
        StaffUser chef = staffUserRepository.save(new StaffUser("kds_kabir", "Kabir", "$2a$10$hash3", StaffRole.KITCHEN_STAFF));
        StaffUser manager = staffUserRepository.save(new StaffUser("mgr_asha", "Asha", "$2a$10$hash4", StaffRole.MANAGER));

        TableSessionService.OpenedSessionResult sessionResult =
                sessionService.openSession(table.getId(), table.getTableCode(), waiter1.getId());
        Long sessionId = sessionResult.session().getId();
        var joinResult = sessionService.joinTable(table.getId(), sessionResult.rawJoinCode());
        Long customerSessionId = joinResult.customerSession().getId();

        cartService.addItem(sessionId, itemA.getId(), 1, null);
        cartService.addItem(sessionId, itemB.getId(), 2, "Less sugar");
        Order placed = orderPlacementService.placeOrderFromCart(
                sessionId, customerSessionId, "kds-wtr-idem-1", "Serve drinks first");
        assertThat(placed.getStatus()).isEqualTo(OrderStatus.PLACED);

        OrderItem paneerItem = placed.getItems().stream()
                .filter(i -> i.getItemNameSnapshot().equals("Smoked Paneer"))
                .findFirst().orElseThrow();
        OrderItem lassiItem = placed.getItems().stream()
                .filter(i -> i.getItemNameSnapshot().equals("Mango Lassi"))
                .findFirst().orElseThrow();

        // KDS accepts & starts preparing
        kdsService.acceptOrder(placed.getId(), chef.getId(), 0L);
        kdsService.startPreparingOrder(placed.getId(), chef.getId(), 1L);

        // Flag PreparationIssue on Smoked Paneer -> blocks READY
        PreparationIssue issue = kdsService.flagIssue(
                placed.getId(), paneerItem.getId(), PreparationIssueType.EQUIPMENT_DELAY,
                "Grill warming up", chef.getId());
        assertThat(issue.getStatus()).isEqualTo(PreparationIssueStatus.OPEN);

        assertThatThrownBy(() -> kdsService.markItemReady(paneerItem.getId(), chef.getId(), null))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> assertThat(((DomainException) ex).getErrorCode())
                        .isEqualTo("OPEN_PREPARATION_ISSUE_BLOCKS_READY"));

        // Mark Mango Lassi READY while Smoked Paneer is still blocked -> Order stays PREPARING (partial readiness)
        Order partialReady = kdsService.markItemReady(lassiItem.getId(), chef.getId(), null);
        assertThat(partialReady.getStatus()).isEqualTo(OrderStatus.PREPARING);

        // Guard: Waiter cannot mark Mango Lassi SERVED without claiming it first!
        assertThatThrownBy(() -> deliveryClaimService.markItemServed(
                lassiItem.getId(), waiter1.getId(), false, null, null))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> assertThat(((DomainException) ex).getErrorCode())
                        .isEqualTo("DELIVERY_CLAIM_REQUIRED"));

        // TST-WTR-002 Concurrent two-waiter race on claiming the same READY item (lassiItem)
        RaceOutcome claimRace = runTwoThreadRace(
                () -> deliveryClaimService.collectOrderOrItems(
                        placed.getId(), List.of(lassiItem.getId()), waiter1.getId(), waiter1.getFullName()),
                () -> deliveryClaimService.collectOrderOrItems(
                        placed.getId(), List.of(lassiItem.getId()), waiter2.getId(), waiter2.getFullName())
        );
        assertThat(claimRace.successCount).isEqualTo(1);
        assertThat(claimRace.conflictCount).isEqualTo(1);

        // Identify winning claim for Mango Lassi and mark served
        DeliveryClaimService.WaiterDashboardSnapshot w1Dash =
                deliveryClaimService.getDashboardSnapshot(waiter1.getId());
        DeliveryClaimService.WaiterDashboardSnapshot w2Dash =
                deliveryClaimService.getDashboardSnapshot(waiter2.getId());
        DeliveryClaimService.WaiterClaimView lassiClaim = !w1Dash.myActiveClaims().isEmpty()
                ? w1Dash.myActiveClaims().get(0)
                : w2Dash.myActiveClaims().get(0);
        Long claimingWaiterId = lassiClaim.waiterId();
        Long otherWaiterId = claimingWaiterId.equals(waiter1.getId()) ? waiter2.getId() : waiter1.getId();

        // Non-claiming waiter gets 409 CLAIM_OWNED_BY_ANOTHER_WAITER when trying to mark SERVED
        assertThatThrownBy(() -> deliveryClaimService.markItemServed(
                lassiItem.getId(), otherWaiterId, false, null, null))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> assertThat(((DomainException) ex).getErrorCode())
                        .isEqualTo("CLAIM_OWNED_BY_ANOTHER_WAITER"));

        // Claiming waiter marks Mango Lassi SERVED -> Order STILL PREPARING because Smoked Paneer isn't served!
        Order afterLassiServed = deliveryClaimService.markItemServed(
                lassiItem.getId(), claimingWaiterId, false, null, null);
        assertThat(afterLassiServed.getStatus()).isEqualTo(OrderStatus.PREPARING);

        // Resolve Smoked Paneer issue & mark Smoked Paneer READY -> Order advances to READY
        kdsService.resolveIssue(issue.getId(), chef.getId(), "Grill ready", issue.getVersion());
        Order orderReady = kdsService.markItemReady(paneerItem.getId(), chef.getId(), null);
        assertThat(orderReady.getStatus()).isEqualTo(OrderStatus.READY);

        // Waiter 1 collects Smoked Paneer, then releases claim; Manager reassigns Waiter 2 via collect/reassign
        DeliveryClaim paneerClaim = deliveryClaimService.collectOrderOrItems(
                placed.getId(), List.of(), waiter1.getId(), waiter1.getFullName());
        assertThat(paneerClaim.activeOrderItemIds()).containsExactly(paneerItem.getId());

        DeliveryClaim released = deliveryClaimService.releaseClaim(
                paneerClaim.getId(), waiter1.getId(), false, "Busy with spill", paneerClaim.getVersion());
        assertThat(released.getStatus()).isEqualTo(DeliveryClaimStatus.RELEASED);

        // Waiter 1 re-collects and Manager reassigns to Waiter 2
        DeliveryClaim reclaimed = deliveryClaimService.collectOrderOrItems(
                placed.getId(), List.of(paneerItem.getId()), waiter1.getId(), waiter1.getFullName());
        DeliveryClaim reassigned = deliveryClaimService.reassignClaim(
                reclaimed.getId(), manager.getId(), waiter2.getId(), "Shift handoff", reclaimed.getVersion());
        assertThat(reassigned.getWaiterId()).isEqualTo(waiter2.getId());

        // Waiter 2 marks Smoked Paneer SERVED -> Order transitions to SERVED & served_by stored!
        Order finalOrder = deliveryClaimService.markItemServed(
                paneerItem.getId(), waiter2.getId(), false, reassigned.getVersion(), null);
        assertThat(finalOrder.getStatus()).isEqualTo(OrderStatus.SERVED);
        assertThat(finalOrder.getItems()).allMatch(i -> i.getItemStatus() == OrderItemStatus.SERVED);

        Long dbServedBy = jdbcTemplate.queryForObject(
                "SELECT served_by FROM order_items WHERE id = ?", Long.class, paneerItem.getId());
        assertThat(dbServedBy).isEqualTo(waiter2.getId());

        // TST-SR-002 Concurrent two-waiter ack race on ServiceRequest (@Version 409)
        ServiceRequest sr = serviceRequestService.createCustomerRequest(
                sessionId, ServiceRequestType.CALL_WAITER, "Need bill folder");
        RaceOutcome srRace = runTwoThreadRace(
                () -> serviceRequestService.acknowledgeRequest(sr.getId(), waiter1.getId(), sr.getVersion()),
                () -> serviceRequestService.acknowledgeRequest(sr.getId(), waiter2.getId(), sr.getVersion())
        );
        assertThat(srRace.successCount).isEqualTo(1);
        assertThat(srRace.conflictCount).isEqualTo(1);

        ServiceRequest resolved = serviceRequestService.resolveRequest(sr.getId(), waiter1.getId(), null);
        assertThat(resolved.getStatus()).isEqualTo(ServiceRequestStatus.RESOLVED);
        assertThat(resolved.getResolvedBy()).isEqualTo(waiter1.getId());
    }

    private RaceOutcome runTwoThreadRace(Callable<?> taskA, Callable<?> taskB) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch startGate = new CountDownLatch(1);
        List<Future<Object>> futures = new ArrayList<>();
        try {
            futures.add(pool.submit(() -> {
                startGate.await(5, TimeUnit.SECONDS);
                return taskA.call();
            }));
            futures.add(pool.submit(() -> {
                startGate.await(5, TimeUnit.SECONDS);
                return taskB.call();
            }));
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
            return new RaceOutcome(successes, conflicts);
        } finally {
            pool.shutdownNow();
        }
    }

    private record RaceOutcome(int successCount, int conflictCount) {
    }
}

package com.restoos.ordering;

import com.restoos.dining.service.TableSessionService;
import com.restoos.menu.domain.DietaryTag;
import com.restoos.menu.domain.MenuCategory;
import com.restoos.menu.domain.MenuItem;
import com.restoos.menu.service.MenuManagementService;
import com.restoos.ordering.domain.Order;
import com.restoos.ordering.domain.OrderStatus;
import com.restoos.ordering.service.CartService;
import com.restoos.ordering.service.OrderPlacementService;
import com.restoos.shared.contract.BillingOrderContract;
import com.restoos.shared.domain.DomainException;
import com.restoos.tablemanagement.domain.DiningArea;
import com.restoos.tablemanagement.domain.DiningTable;
import com.restoos.tablemanagement.service.TableManagementService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Covers TST-CRT-001, TST-ORD-001..003, and pre-accept TST-CAN-001 against PostgreSQL 16 + Flyway V5.
 */
@SpringBootTest
@Testcontainers
@ActiveProfiles("test")
class OrderingIntegrationTest {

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

    @Test
    void idempotentOrderPlacementImmutableSnapshotsAndPreAcceptCancel() {
        DiningArea area = tableManagementService.createArea("Patio", 2, 10L);
        DiningTable table = tableManagementService.createTable("T-09", 4, area.getId(), 10L);

        MenuCategory starters = menuManagementService.createCategory("Starters", 2, 10L);
        MenuItem paneer = menuManagementService.createItem(new MenuManagementService.SaveMenuItemCommand(
                starters.getId(), "Paneer Tikka", "Smoked cottage cheese",
                new BigDecimal("280.00"), DietaryTag.VEG, null, true), null, 10L);

        TableSessionService.OpenedSessionResult opened =
                sessionService.openSession(table.getId(), table.getTableCode(), 10L);
        TableSessionService.JoinResult joined = sessionService.joinTable(table.getId(), opened.rawJoinCode());
        Long sessionId = opened.session().getId();
        Long customerId = joined.customerSession().getId();

        // TST-CRT-001: Server-side price calculation in cart
        cartService.addItem(sessionId, paneer.getId(), 2, "Extra mint chutney");
        CartService.CartSummary summary = cartService.getCartSummary(sessionId);
        assertThat(summary.subtotalAmount()).isEqualByComparingTo("560.00");

        // TST-ORD-001 & TST-ORD-002: Idempotent placement with same key returns same Order
        Order first = orderPlacementService.placeOrderFromCart(
                sessionId, customerId, "idem-key-001", "Serve hot");
        Order retry = orderPlacementService.placeOrderFromCart(
                sessionId, customerId, "idem-key-001", "Serve hot");

        assertThat(retry.getId()).isEqualTo(first.getId());
        assertThat(first.getStatus()).isEqualTo(OrderStatus.PLACED);
        assertThat(first.getSubtotalAmount()).isEqualByComparingTo("560.00");

        // TST-ORD-003: Menu price edit after placement does NOT mutate historical OrderItem snapshot
        menuManagementService.updateItem(paneer.getId(), new MenuManagementService.SaveMenuItemCommand(
                starters.getId(), "Paneer Tikka Deluxe", "Updated",
                new BigDecimal("350.00"), DietaryTag.VEG, null, true), null, 10L);

        List<BillingOrderContract.BillableOrderLine> billable =
                orderPlacementService.findBillableLinesForSession(sessionId);
        assertThat(billable).hasSize(1);
        assertThat(billable.getFirst().itemNameSnapshot()).isEqualTo("Paneer Tikka");
        assertThat(billable.getFirst().unitPriceSnapshot()).isEqualByComparingTo("280.00");
        assertThat(billable.getFirst().lineTotalSnapshot()).isEqualByComparingTo("560.00");

        // TST-CAN-001 (pre-accept): Customer can cancel while PLACED, excluded from billable lines
        Order cancelled = orderPlacementService.cancelByCustomer(
                sessionId, first.getId(), customerId, "Ordered by mistake");
        assertThat(cancelled.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(orderPlacementService.findBillableLinesForSession(sessionId)).isEmpty();

        // Second order accepted by kitchen CANNOT be cancelled by customer (409 Conflict)
        cartService.addItem(sessionId, paneer.getId(), 1, null);
        Order second = orderPlacementService.placeOrderFromCart(
                sessionId, customerId, "idem-key-002", null);
        orderPlacementService.acceptOrderForTestOrKitchen(second.getId(), 10L);

        assertThatThrownBy(() -> orderPlacementService.cancelByCustomer(
                sessionId, second.getId(), customerId, "Too late"))
                .isInstanceOf(DomainException.class)
                .extracting("errorCode")
                .isEqualTo("ORDER_CANNOT_CANCEL_AFTER_ACCEPT");
    }
}


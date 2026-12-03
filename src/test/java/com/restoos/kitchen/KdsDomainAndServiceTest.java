package com.restoos.kitchen;

import com.restoos.audit.AuditService;
import com.restoos.kitchen.domain.PreparationIssue;
import com.restoos.kitchen.domain.PreparationIssueStatus;
import com.restoos.kitchen.domain.PreparationIssueType;
import com.restoos.kitchen.repository.KdsOrderItemRepository;
import com.restoos.kitchen.repository.KdsOrderRepository;
import com.restoos.kitchen.repository.PreparationIssueRepository;
import com.restoos.kitchen.service.KdsService;
import com.restoos.ordering.domain.Order;
import com.restoos.ordering.domain.OrderItem;
import com.restoos.ordering.domain.OrderItemStatus;
import com.restoos.ordering.domain.OrderStatus;
import com.restoos.ordering.repository.OrderStatusEventRepository;
import com.restoos.shared.domain.DomainException;
import com.restoos.shared.event.ItemReadyEvent;
import com.restoos.shared.event.OrderStatusChangedEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * TST-KDS-001 & TST-KDS-002 unit tests: explicit accept/reject, item-level readiness derivation (FR-029),
 * PreparationIssue readiness blocking, and optimistic lock checks.
 */
@ExtendWith(MockitoExtension.class)
class KdsDomainAndServiceTest {

    @Mock
    private KdsOrderRepository orderRepository;

    @Mock
    private KdsOrderItemRepository orderItemRepository;

    @Mock
    private PreparationIssueRepository issueRepository;

    @Mock
    private OrderStatusEventRepository statusEventRepository;

    @Mock
    private AuditService auditService;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    private KdsService kdsService;

    @BeforeEach
    void setUp() {
        kdsService = new KdsService(
                orderRepository,
                orderItemRepository,
                issueRepository,
                statusEventRepository,
                auditService,
                eventPublisher,
                null
        );
    }

    @Test
    void tstKds001ExplicitAcceptRejectAndVersionConflict() {
        Order order = createTwoItemPlacedOrder();
        when(orderRepository.findWithItemsById(100L)).thenReturn(Optional.of(order));

        // Cannot jump from PLACED to READY or PREPARING without explicit accept
        assertThatThrownBy(() -> kdsService.startPreparingOrder(100L, 5L, 0L))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> assertThat(((DomainException) ex).getStatus()).isEqualTo(HttpStatus.CONFLICT));
        assertThatThrownBy(() -> kdsService.markOrderReady(100L, 5L, 0L))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> assertThat(((DomainException) ex).getStatus()).isEqualTo(HttpStatus.CONFLICT));

        // Stale expectedVersion triggers 409 Conflict
        assertThatThrownBy(() -> kdsService.acceptOrder(100L, 5L, 99L))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> assertThat(((DomainException) ex).getErrorCode()).isEqualTo("OPTIMISTIC_LOCK_CONFLICT"));

        when(orderRepository.saveAndFlush(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));
        Order accepted = kdsService.acceptOrder(100L, 5L, 0L);
        assertThat(accepted.getStatus()).isEqualTo(OrderStatus.ACCEPTED);
        assertThat(accepted.getItems()).allMatch(i -> i.getItemStatus() == OrderItemStatus.ACCEPTED);

        // Mandatory reason check on reject
        Order placedTwo = createTwoItemPlacedOrder();
        ReflectionTestUtils.setField(placedTwo, "id", 101L);
        when(orderRepository.findWithItemsById(101L)).thenReturn(Optional.of(placedTwo));
        assertThatThrownBy(() -> kdsService.rejectOrder(101L, 5L, "   ", 0L))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> assertThat(((DomainException) ex).getErrorCode()).isEqualTo("REJECT_REASON_REQUIRED"));

        Order rejected = kdsService.rejectOrder(101L, 5L, "Tandoor down", 0L);
        assertThat(rejected.getStatus()).isEqualTo(OrderStatus.REJECTED);
        assertThat(rejected.getItems()).allMatch(i -> i.getItemStatus() == OrderItemStatus.REJECTED);
    }

    @Test
    void tstKds002ItemLevelReadinessAndPreparationIssueBlocking() {
        Order order = createTwoItemPlacedOrder();
        order.accept(Instant.now());
        order.startPreparingAll();

        OrderItem item1 = order.getItems().get(0);
        OrderItem item2 = order.getItems().get(1);

        PreparationIssue openIssue = PreparationIssue.report(
                100L, item2.getId(), PreparationIssueType.OUT_OF_STOCK, "Out of garlic butter", 5L);
        ReflectionTestUtils.setField(openIssue, "id", 55L);
        ReflectionTestUtils.setField(openIssue, "version", 0L);

        when(orderItemRepository.findWithOrderAndSiblingsById(item1.getId())).thenReturn(Optional.of(item1));
        when(orderItemRepository.findWithOrderAndSiblingsById(item2.getId())).thenReturn(Optional.of(item2));
        when(issueRepository.findByOrderIdAndStatus(100L, PreparationIssueStatus.OPEN))
                .thenReturn(List.of(openIssue));
        when(orderRepository.saveAndFlush(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        // Item 1 (no issue) becomes READY; Order stays PREPARING because Item 2 is still PREPARING
        Order afterItem1 = kdsService.markItemReady(item1.getId(), 5L, 0L);
        assertThat(item1.getItemStatus()).isEqualTo(OrderItemStatus.READY);
        assertThat(afterItem1.getStatus()).isEqualTo(OrderStatus.PREPARING);
        verify(eventPublisher, atLeastOnce()).publishEvent(any(ItemReadyEvent.class));

        // Item 2 has OPEN PreparationIssue -> blocked (409)
        assertThatThrownBy(() -> kdsService.markItemReady(item2.getId(), 5L, 0L))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> {
                    DomainException de = (DomainException) ex;
                    assertThat(de.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(de.getErrorCode()).isEqualTo("OPEN_PREPARATION_ISSUE_BLOCKS_READY");
                });

        // Resolve issue -> Item 2 becomes READY -> Order derives READY
        when(issueRepository.findById(55L)).thenReturn(Optional.of(openIssue));
        when(issueRepository.saveAndFlush(any(PreparationIssue.class))).thenAnswer(inv -> inv.getArgument(0));
        kdsService.resolveIssue(55L, 5L, "Restocked garlic butter", 0L);

        when(issueRepository.findByOrderIdAndStatus(100L, PreparationIssueStatus.OPEN))
                .thenReturn(List.of());
        Order afterItem2 = kdsService.markItemReady(item2.getId(), 5L, 0L);
        assertThat(item2.getItemStatus()).isEqualTo(OrderItemStatus.READY);
        assertThat(afterItem2.getStatus()).isEqualTo(OrderStatus.READY);
        verify(eventPublisher, atLeastOnce()).publishEvent(any(OrderStatusChangedEvent.class));
    }

    private Order createTwoItemPlacedOrder() {
        Order order = Order.placeNew("ORD-1001", 50L, 5L, "idem-1", "No cilantro", Instant.now());
        ReflectionTestUtils.setField(order, "id", 100L);
        ReflectionTestUtils.setField(order, "version", 0L);
        order.addItemSnapshot(1L, "Paneer Tikka", new BigDecimal("320.00"), 1, null);
        order.addItemSnapshot(2L, "Garlic Naan", new BigDecimal("85.00"), 2, "Extra crisp");
        ReflectionTestUtils.setField(order.getItems().get(0), "id", 201L);
        ReflectionTestUtils.setField(order.getItems().get(0), "version", 0L);
        ReflectionTestUtils.setField(order.getItems().get(1), "id", 202L);
        ReflectionTestUtils.setField(order.getItems().get(1), "version", 0L);
        return order;
    }
}

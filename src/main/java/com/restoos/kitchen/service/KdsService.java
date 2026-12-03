package com.restoos.kitchen.service;

import com.restoos.audit.ActorType;
import com.restoos.audit.AuditService;
import com.restoos.kitchen.domain.PreparationIssue;
import com.restoos.kitchen.domain.PreparationIssueStatus;
import com.restoos.kitchen.domain.PreparationIssueType;
import com.restoos.kitchen.event.PreparationIssueUpdatedEvent;
import com.restoos.kitchen.repository.KdsOrderItemRepository;
import com.restoos.kitchen.repository.KdsOrderRepository;
import com.restoos.kitchen.repository.PreparationIssueRepository;
import com.restoos.ordering.domain.Order;
import com.restoos.ordering.domain.OrderItem;
import com.restoos.ordering.domain.OrderItemStatus;
import com.restoos.ordering.domain.OrderStatus;
import com.restoos.ordering.domain.OrderStatusEvent;
import com.restoos.ordering.repository.OrderStatusEventRepository;
import com.restoos.shared.domain.DomainException;
import com.restoos.shared.event.ItemReadyEvent;
import com.restoos.shared.event.OrderStatusChangedEvent;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Kitchen Display System application service (KIT-02..KIT-08, FR-010, FR-029, Q-P2-03).
 * Exposes zero pricing/payment fields and publishes events inside transaction boundaries for AFTER_COMMIT listeners.
 */
@Service
public class KdsService {

    private static final List<OrderStatus> ACTIVE_KDS_STATUSES = List.of(
            OrderStatus.PLACED,
            OrderStatus.ACCEPTED,
            OrderStatus.PREPARING,
            OrderStatus.READY
    );

    private final KdsOrderRepository orderRepository;
    private final KdsOrderItemRepository orderItemRepository;
    private final PreparationIssueRepository issueRepository;
    private final OrderStatusEventRepository statusEventRepository;
    private final AuditService auditService;
    private final ApplicationEventPublisher eventPublisher;
    private final JdbcTemplate jdbcTemplate;

    public KdsService(
            KdsOrderRepository orderRepository,
            KdsOrderItemRepository orderItemRepository,
            PreparationIssueRepository issueRepository,
            OrderStatusEventRepository statusEventRepository,
            AuditService auditService,
            ApplicationEventPublisher eventPublisher,
            @Autowired(required = false) JdbcTemplate jdbcTemplate
    ) {
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.issueRepository = issueRepository;
        this.statusEventRepository = statusEventRepository;
        this.auditService = auditService;
        this.eventPublisher = eventPublisher;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional(readOnly = true)
    public KdsBoardSnapshot getBoardSnapshot() {
        List<Order> activeOrders = orderRepository.findByStatusInOrderByPlacedAtAsc(ACTIVE_KDS_STATUSES);
        if (activeOrders.isEmpty()) {
            return new KdsBoardSnapshot(List.of(), List.of(), List.of(), Instant.now());
        }

        List<Long> orderIds = activeOrders.stream().map(Order::getId).toList();
        List<Long> sessionIds = activeOrders.stream().map(Order::getTableSessionId).distinct().toList();
        List<Long> allItemIds = activeOrders.stream()
                .flatMap(o -> o.getItems().stream())
                .map(OrderItem::getId)
                .filter(Objects::nonNull)
                .toList();

        Map<Long, String> tableCodesBySession = loadTableCodesBySession(sessionIds);
        Map<Long, String> activeCollectorsByItem = loadActiveClaimWaitersByItem(allItemIds);

        List<PreparationIssue> openIssues = issueRepository.findByOrderIdInAndStatus(
                orderIds, PreparationIssueStatus.OPEN);
        Map<Long, List<PreparationIssue>> openIssuesByOrder = new HashMap<>();
        for (PreparationIssue issue : openIssues) {
            openIssuesByOrder.computeIfAbsent(issue.getOrderId(), ignored -> new ArrayList<>()).add(issue);
        }

        List<KdsTicketView> incoming = new ArrayList<>();
        List<KdsTicketView> preparing = new ArrayList<>();
        List<KdsTicketView> ready = new ArrayList<>();

        for (Order order : activeOrders) {
            List<PreparationIssue> orderOpenIssues = openIssuesByOrder.getOrDefault(order.getId(), List.of());
            KdsTicketView ticket = toTicketView(order, tableCodesBySession, activeCollectorsByItem, orderOpenIssues);
            switch (order.getStatus()) {
                case PLACED -> incoming.add(ticket);
                case ACCEPTED, PREPARING -> preparing.add(ticket);
                case READY -> ready.add(ticket);
                default -> {
                    // Terminal states excluded from active KDS board
                }
            }
        }

        return new KdsBoardSnapshot(incoming, preparing, ready, Instant.now());
    }

    @Transactional(readOnly = true)
    public KdsTicketDetailView getTicketDetail(Long orderId) {
        Order order = requireOrderWithItems(orderId);
        Map<Long, String> tableCodes = loadTableCodesBySession(List.of(order.getTableSessionId()));
        List<Long> itemIds = order.getItems().stream().map(OrderItem::getId).filter(Objects::nonNull).toList();
        Map<Long, String> collectors = loadActiveClaimWaitersByItem(itemIds);
        List<PreparationIssue> allIssues = issueRepository.findByOrderIdOrderByCreatedAtDesc(orderId);
        List<PreparationIssue> openIssues = allIssues.stream()
                .filter(i -> i.getStatus() == PreparationIssueStatus.OPEN)
                .toList();
        KdsTicketView ticket = toTicketView(order, tableCodes, collectors, openIssues);
        List<OrderStatusEventView> timeline = statusEventRepository.findAllByOrderIdOrderByOccurredAtAsc(orderId)
                .stream()
                .map(e -> new OrderStatusEventView(
                        e.getFromStatus() != null ? e.getFromStatus().name() : null,
                        e.getToStatus().name()))
                .toList();
        List<PreparationIssueView> issueViews = allIssues.stream().map(this::toIssueView).toList();
        return new KdsTicketDetailView(ticket, issueViews, timeline);
    }

    @Transactional
    public Order acceptOrder(Long orderId, Long staffId, Long expectedVersion) {
        Order order = requireOrderWithItems(orderId);
        assertExpectedOrderVersion(order, expectedVersion);

        OrderStatus previous = order.getStatus();
        Instant now = Instant.now();
        order.accept(now);
        Order saved = saveOrderWithConflictGuard(order);

        statusEventRepository.save(OrderStatusEvent.of(
                saved.getId(), previous, saved.getStatus(), ActorType.STAFF, staffId,
                "Kitchen accepted order", now));
        auditService.record(ActorType.STAFF, staffId, "ORDER_ACCEPTED_KDS", "Order",
                String.valueOf(saved.getId()),
                "{\"status\":\"" + previous + "\"}",
                "{\"status\":\"" + saved.getStatus() + "\"}",
                "Kitchen accepted order");
        eventPublisher.publishEvent(new OrderStatusChangedEvent(
                saved.getId(), saved.getTableSessionId(), saved.getDiningTableId(),
                previous.name(), saved.getStatus().name(), now));
        return saved;
    }

    @Transactional
    public Order rejectOrder(Long orderId, Long staffId, String reason, Long expectedVersion) {
        Order order = requireOrderWithItems(orderId);
        assertExpectedOrderVersion(order, expectedVersion);

        OrderStatus previous = order.getStatus();
        Instant now = Instant.now();
        order.reject(reason, now);
        Order saved = saveOrderWithConflictGuard(order);

        statusEventRepository.save(OrderStatusEvent.of(
                saved.getId(), previous, OrderStatus.REJECTED, ActorType.STAFF, staffId,
                saved.getCancelReason(), now));
        auditService.record(ActorType.STAFF, staffId, "ORDER_REJECTED_KDS", "Order",
                String.valueOf(saved.getId()),
                "{\"status\":\"" + previous + "\"}",
                "{\"status\":\"REJECTED\"}",
                saved.getCancelReason());
        eventPublisher.publishEvent(new OrderStatusChangedEvent(
                saved.getId(), saved.getTableSessionId(), saved.getDiningTableId(),
                previous.name(), OrderStatus.REJECTED.name(), now));
        return saved;
    }

    @Transactional
    public Order startPreparingOrder(Long orderId, Long staffId, Long expectedVersion) {
        Order order = requireOrderWithItems(orderId);
        assertExpectedOrderVersion(order, expectedVersion);

        OrderStatus previous = order.getStatus();
        Instant now = Instant.now();
        order.startPreparingAll();
        Order saved = saveOrderWithConflictGuard(order);

        if (saved.getStatus() != previous) {
            statusEventRepository.save(OrderStatusEvent.of(
                    saved.getId(), previous, saved.getStatus(), ActorType.STAFF, staffId,
                    "Kitchen started preparing order", now));
            eventPublisher.publishEvent(new OrderStatusChangedEvent(
                    saved.getId(), saved.getTableSessionId(), saved.getDiningTableId(),
                    previous.name(), saved.getStatus().name(), now));
        }
        auditService.record(ActorType.STAFF, staffId, "ORDER_PREPARING_STARTED", "Order",
                String.valueOf(saved.getId()),
                "{\"status\":\"" + previous + "\"}",
                "{\"status\":\"" + saved.getStatus() + "\"}",
                "Kitchen started preparing order");
        return saved;
    }

    @Transactional
    public Order markOrderReady(Long orderId, Long staffId, Long expectedVersion) {
        Order order = requireOrderWithItems(orderId);
        assertExpectedOrderVersion(order, expectedVersion);

        if (issueRepository.existsByOrderIdAndStatus(orderId, PreparationIssueStatus.OPEN)) {
            throw DomainException.conflict("OPEN_PREPARATION_ISSUE_BLOCKS_READY",
                    "Order " + order.getOrderNumber() + " has an open preparation issue and cannot be marked READY.");
        }

        OrderStatus previous = order.getStatus();
        order.confirmAllActiveItemsReady();
        Order saved = saveOrderWithConflictGuard(order);

        Instant now = Instant.now();
        if (saved.getStatus() != previous) {
            statusEventRepository.save(OrderStatusEvent.of(
                    saved.getId(), previous, saved.getStatus(), ActorType.STAFF, staffId,
                    "All active items ready", now));
            eventPublisher.publishEvent(new OrderStatusChangedEvent(
                    saved.getId(), saved.getTableSessionId(), saved.getDiningTableId(),
                    previous.name(), saved.getStatus().name(), now));
        }
        auditService.record(ActorType.STAFF, staffId, "ORDER_MARKED_READY", "Order",
                String.valueOf(saved.getId()),
                "{\"status\":\"" + previous + "\"}",
                "{\"status\":\"" + saved.getStatus() + "\"}",
                "Order confirmed READY");
        return saved;
    }

    @Transactional
    public OrderItem startPreparingItem(Long orderItemId, Long staffId, Long expectedVersion) {
        OrderItem item = requireItemWithOrder(orderItemId);
        assertExpectedItemVersion(item, expectedVersion);
        Order order = item.getOrder();
        OrderStatus previousOrderStatus = order.getStatus();

        item.startPreparing();
        order.recomputeStatusFromItems();
        Order savedOrder = saveOrderWithConflictGuard(order);

        Instant now = Instant.now();
        if (savedOrder.getStatus() != previousOrderStatus) {
            statusEventRepository.save(OrderStatusEvent.of(
                    savedOrder.getId(), previousOrderStatus, savedOrder.getStatus(), ActorType.STAFF, staffId,
                    "Kitchen started preparing item " + item.getItemNameSnapshot(), now));
            eventPublisher.publishEvent(new OrderStatusChangedEvent(
                    savedOrder.getId(), savedOrder.getTableSessionId(), savedOrder.getDiningTableId(),
                    previousOrderStatus.name(), savedOrder.getStatus().name(), now));
        }
        auditService.record(ActorType.STAFF, staffId, "ORDER_ITEM_PREPARING", "OrderItem",
                String.valueOf(item.getId()),
                "{\"itemStatus\":\"ACCEPTED\"}",
                "{\"itemStatus\":\"PREPARING\"}",
                item.getItemNameSnapshot());
        return item;
    }

    @Transactional
    public Order markItemReady(Long orderItemId, Long staffId, Long expectedVersion) {
        OrderItem item = requireItemWithOrder(orderItemId);
        assertExpectedItemVersion(item, expectedVersion);
        Order order = item.getOrder();

        List<PreparationIssue> openIssues = issueRepository.findByOrderIdAndStatus(
                order.getId(), PreparationIssueStatus.OPEN);
        boolean blockedByIssue = openIssues.stream().anyMatch(issue -> issue.blocksItem(item.getId()));
        if (blockedByIssue) {
            throw DomainException.conflict("OPEN_PREPARATION_ISSUE_BLOCKS_READY",
                    "Item '" + item.getItemNameSnapshot() + "' has an OPEN preparation issue and cannot be marked READY.");
        }

        OrderStatus previousOrderStatus = order.getStatus();
        OrderItemStatus previousItemStatus = item.getItemStatus();
        item.markReady();
        order.recomputeStatusFromItems();
        Order savedOrder = saveOrderWithConflictGuard(order);

        Instant now = Instant.now();
        eventPublisher.publishEvent(new ItemReadyEvent(
                savedOrder.getId(),
                item.getId(),
                savedOrder.getTableSessionId(),
                savedOrder.getDiningTableId(),
                item.getItemNameSnapshot(),
                now
        ));

        if (savedOrder.getStatus() != previousOrderStatus) {
            statusEventRepository.save(OrderStatusEvent.of(
                    savedOrder.getId(), previousOrderStatus, savedOrder.getStatus(), ActorType.STAFF, staffId,
                    savedOrder.getStatus() == OrderStatus.READY
                            ? "All active items ready for pickup"
                            : "Item ready: " + item.getItemNameSnapshot(),
                    now));
            eventPublisher.publishEvent(new OrderStatusChangedEvent(
                    savedOrder.getId(), savedOrder.getTableSessionId(), savedOrder.getDiningTableId(),
                    previousOrderStatus.name(), savedOrder.getStatus().name(), now));
        }

        auditService.record(ActorType.STAFF, staffId, "ORDER_ITEM_READY", "OrderItem",
                String.valueOf(item.getId()),
                "{\"itemStatus\":\"" + previousItemStatus + "\"}",
                "{\"itemStatus\":\"READY\",\"orderStatus\":\"" + savedOrder.getStatus() + "\"}",
                item.getItemNameSnapshot());
        return savedOrder;
    }

    @Transactional
    public PreparationIssue flagIssue(
            Long orderId,
            Long orderItemId,
            PreparationIssueType issueType,
            String reason,
            Long staffId
    ) {
        Order order = requireOrderWithItems(orderId);
        if (order.getStatus().isTerminal()) {
            throw DomainException.conflict("ORDER_TERMINAL_FOR_ISSUE",
                    "Cannot flag a preparation issue on order " + order.getOrderNumber()
                            + " in state " + order.getStatus());
        }
        if (orderItemId != null) {
            OrderItem target = order.getItems().stream()
                    .filter(i -> Objects.equals(i.getId(), orderItemId))
                    .findFirst()
                    .orElseThrow(() -> DomainException.notFound("ORDER_ITEM_NOT_FOUND",
                            "OrderItem " + orderItemId + " not found on order " + orderId));
            if (!target.getItemStatus().isActive() || target.getItemStatus() == OrderItemStatus.SERVED) {
                throw DomainException.conflict("ITEM_NOT_ELIGIBLE_FOR_ISSUE",
                        "Cannot flag issue on item in state " + target.getItemStatus());
            }
        }

        PreparationIssue issue = PreparationIssue.report(orderId, orderItemId, issueType, reason, staffId);
        PreparationIssue saved = issueRepository.saveAndFlush(issue);
        Instant now = Instant.now();

        auditService.record(ActorType.STAFF, staffId, "PREP_ISSUE_FLAGGED", "PreparationIssue",
                String.valueOf(saved.getId()),
                null,
                "{\"orderId\":" + orderId + ",\"orderItemId\":" + orderItemId
                        + ",\"issueType\":\"" + saved.getIssueType() + "\",\"status\":\"OPEN\"}",
                saved.getReason());
        eventPublisher.publishEvent(new PreparationIssueUpdatedEvent(
                saved.getId(), orderId, orderItemId, saved.getIssueType().name(),
                saved.getStatus().name(), staffId, now));
        return saved;
    }

    @Transactional
    public PreparationIssue resolveIssue(Long issueId, Long staffId, String resolutionNote, Long expectedVersion) {
        PreparationIssue issue = issueRepository.findById(issueId)
                .orElseThrow(() -> DomainException.notFound("PREP_ISSUE_NOT_FOUND",
                        "Preparation issue not found: " + issueId));
        if (expectedVersion != null && !expectedVersion.equals(issue.getVersion())) {
            throw DomainException.conflict("OPTIMISTIC_LOCK_CONFLICT",
                    "Preparation issue #" + issueId + " was updated by another user.");
        }
        Instant now = Instant.now();
        issue.resolve(staffId, resolutionNote, now);
        PreparationIssue saved = saveIssueWithConflictGuard(issue);

        auditService.record(ActorType.STAFF, staffId, "PREP_ISSUE_RESOLVED", "PreparationIssue",
                String.valueOf(saved.getId()),
                "{\"status\":\"OPEN\"}",
                "{\"status\":\"RESOLVED\"}",
                saved.getResolutionNote());
        eventPublisher.publishEvent(new PreparationIssueUpdatedEvent(
                saved.getId(), saved.getOrderId(), saved.getOrderItemId(),
                saved.getIssueType().name(), saved.getStatus().name(), staffId, now));
        return saved;
    }

    @Transactional
    public PreparationIssue cancelIssue(Long issueId, Long staffId, String resolutionNote, Long expectedVersion) {
        PreparationIssue issue = issueRepository.findById(issueId)
                .orElseThrow(() -> DomainException.notFound("PREP_ISSUE_NOT_FOUND",
                        "Preparation issue not found: " + issueId));
        if (expectedVersion != null && !expectedVersion.equals(issue.getVersion())) {
            throw DomainException.conflict("OPTIMISTIC_LOCK_CONFLICT",
                    "Preparation issue #" + issueId + " was updated by another user.");
        }
        Instant now = Instant.now();
        issue.cancel(staffId, resolutionNote, now);
        PreparationIssue saved = saveIssueWithConflictGuard(issue);

        auditService.record(ActorType.STAFF, staffId, "PREP_ISSUE_CANCELLED", "PreparationIssue",
                String.valueOf(saved.getId()),
                "{\"status\":\"OPEN\"}",
                "{\"status\":\"CANCELLED\"}",
                saved.getResolutionNote());
        eventPublisher.publishEvent(new PreparationIssueUpdatedEvent(
                saved.getId(), saved.getOrderId(), saved.getOrderItemId(),
                saved.getIssueType().name(), saved.getStatus().name(), staffId, now));
        return saved;
    }

    @Transactional
    public Order cancelBlockedOrderItem(Long orderItemId, Long staffId, String reason, Long expectedVersion) {
        if (reason == null || reason.isBlank()) {
            throw DomainException.badRequest("CANCEL_REASON_REQUIRED", "A cancellation reason is mandatory.");
        }
        OrderItem item = requireItemWithOrder(orderItemId);
        assertExpectedItemVersion(item, expectedVersion);

        Order order = item.getOrder();
        OrderStatus previousOrderStatus = order.getStatus();
        item.cancelByStaff();
        order.recomputeStatusFromItems();
        Order savedOrder = saveOrderWithConflictGuard(order);

        Instant now = Instant.now();
        List<PreparationIssue> openIssues = issueRepository.findByOrderIdAndStatus(
                savedOrder.getId(), PreparationIssueStatus.OPEN);
        for (PreparationIssue openIssue : openIssues) {
            if (Objects.equals(openIssue.getOrderItemId(), orderItemId)) {
                openIssue.resolve(staffId, "Affected item cancelled: " + reason.trim(), now);
                saveIssueWithConflictGuard(openIssue);
            }
        }

        statusEventRepository.save(OrderStatusEvent.of(
                savedOrder.getId(), previousOrderStatus, savedOrder.getStatus(), ActorType.STAFF, staffId,
                "Staff cancelled item '" + item.getItemNameSnapshot() + "': " + reason.trim(), now));
        auditService.record(ActorType.STAFF, staffId, "ORDER_ITEM_CANCELLED_FOR_ISSUE", "OrderItem",
                String.valueOf(orderItemId),
                "{\"orderStatus\":\"" + previousOrderStatus + "\"}",
                "{\"itemStatus\":\"CANCELLED\",\"orderStatus\":\"" + savedOrder.getStatus() + "\"}",
                reason.trim());
        eventPublisher.publishEvent(new OrderStatusChangedEvent(
                savedOrder.getId(), savedOrder.getTableSessionId(), savedOrder.getDiningTableId(),
                previousOrderStatus.name(), savedOrder.getStatus().name(), now));
        return savedOrder;
    }

    private Order requireOrderWithItems(Long orderId) {
        return orderRepository.findWithItemsById(orderId)
                .orElseThrow(() -> DomainException.notFound("ORDER_NOT_FOUND", "Order not found: " + orderId));
    }

    private OrderItem requireItemWithOrder(Long orderItemId) {
        return orderItemRepository.findWithOrderAndSiblingsById(orderItemId)
                .orElseThrow(() -> DomainException.notFound("ORDER_ITEM_NOT_FOUND",
                        "Order item not found: " + orderItemId));
    }

    private void assertExpectedOrderVersion(Order order, Long expectedVersion) {
        if (expectedVersion != null && !expectedVersion.equals(order.getVersion())) {
            throw DomainException.conflict("OPTIMISTIC_LOCK_CONFLICT",
                    "Order " + order.getOrderNumber() + " was updated by another user. Refresh the board.");
        }
    }

    private void assertExpectedItemVersion(OrderItem item, Long expectedVersion) {
        if (expectedVersion != null && !expectedVersion.equals(item.getVersion())) {
            throw DomainException.conflict("OPTIMISTIC_LOCK_CONFLICT",
                    "Item '" + item.getItemNameSnapshot() + "' was updated by another user. Refresh the board.");
        }
    }

    private Order saveOrderWithConflictGuard(Order order) {
        try {
            return orderRepository.saveAndFlush(order);
        } catch (OptimisticLockingFailureException ex) {
            throw DomainException.conflict("OPTIMISTIC_LOCK_CONFLICT",
                    "Order " + order.getOrderNumber() + " was modified concurrently. Please refresh.");
        }
    }

    private PreparationIssue saveIssueWithConflictGuard(PreparationIssue issue) {
        try {
            return issueRepository.saveAndFlush(issue);
        } catch (OptimisticLockingFailureException ex) {
            throw DomainException.conflict("OPTIMISTIC_LOCK_CONFLICT",
                    "Preparation issue was modified concurrently. Please refresh.");
        }
    }

    private Map<Long, String> loadTableCodesBySession(List<Long> sessionIds) {
        if (jdbcTemplate == null || sessionIds == null || sessionIds.isEmpty()) {
            return Map.of();
        }
        String placeholders = String.join(",", sessionIds.stream().map(ignored -> "?").toList());
        String sql = "SELECT id, table_code FROM table_sessions WHERE id IN (" + placeholders + ")";
        Map<Long, String> result = new HashMap<>();
        jdbcTemplate.query(sql, rs -> {
            result.put(rs.getLong("id"), rs.getString("table_code"));
        }, sessionIds.toArray());
        return result;
    }

    private Map<Long, String> loadActiveClaimWaitersByItem(List<Long> orderItemIds) {
        if (jdbcTemplate == null || orderItemIds == null || orderItemIds.isEmpty()) {
            return Map.of();
        }
        String placeholders = String.join(",", orderItemIds.stream().map(ignored -> "?").toList());
        String sql = "SELECT dci.order_item_id, dc.waiter_name "
                + "FROM delivery_claim_items dci "
                + "JOIN delivery_claims dc ON dc.id = dci.delivery_claim_id "
                + "WHERE dci.status = 'CLAIMED' AND dc.status = 'CLAIMED' "
                + "AND dci.order_item_id IN (" + placeholders + ")";
        Map<Long, String> result = new HashMap<>();
        jdbcTemplate.query(sql, rs -> {
            result.put(rs.getLong("order_item_id"), rs.getString("waiter_name"));
        }, orderItemIds.toArray());
        return result;
    }

    private KdsTicketView toTicketView(
            Order order,
            Map<Long, String> tableCodesBySession,
            Map<Long, String> collectorsByItem,
            List<PreparationIssue> openIssues
    ) {
        String tableCode = tableCodesBySession.getOrDefault(
                order.getTableSessionId(), "T-" + order.getDiningTableId());
        List<KdsItemView> itemViews = order.getItems().stream()
                .map(item -> {
                    boolean blocked = openIssues.stream().anyMatch(issue -> issue.blocksItem(item.getId()));
                    String collector = collectorsByItem.get(item.getId());
                    return new KdsItemView(
                            item.getId(),
                            item.getItemNameSnapshot(),
                            item.getQuantity(),
                            item.getItemStatus().name(),
                            item.getSpecialInstructions(),
                            item.getVersion(),
                            blocked,
                            collector
                    );
                })
                .toList();

        boolean hasOpenIssues = !openIssues.isEmpty();
        boolean allActiveItemsReady = order.getItems().stream()
                .filter(i -> i.getItemStatus().isActive())
                .findAny()
                .isPresent()
                && order.getItems().stream()
                .filter(i -> i.getItemStatus().isActive())
                .allMatch(i -> i.getItemStatus() == OrderItemStatus.READY || i.getItemStatus() == OrderItemStatus.SERVED);

        List<PreparationIssueView> issueViews = openIssues.stream().map(this::toIssueView).toList();
        return new KdsTicketView(
                order.getId(),
                order.getPublicId(),
                order.getOrderNumber(),
                order.getTableSessionId(),
                order.getDiningTableId(),
                tableCode,
                order.getStatus().name(),
                order.getSpecialInstructions(),
                order.getPlacedAt(),
                order.getAcceptedAt(),
                order.getVersion(),
                hasOpenIssues,
                allActiveItemsReady && !hasOpenIssues && order.getStatus() != OrderStatus.PLACED,
                itemViews,
                issueViews
        );
    }

    private PreparationIssueView toIssueView(PreparationIssue issue) {
        return new PreparationIssueView(
                issue.getId(),
                issue.getPublicId(),
                issue.getOrderId(),
                issue.getOrderItemId(),
                issue.getIssueType().name(),
                issue.getReason(),
                issue.getStatus().name(),
                issue.getReportedBy(),
                issue.getResolvedBy(),
                issue.getResolutionNote(),
                issue.getCreatedAt(),
                issue.getResolvedAt(),
                issue.getVersion()
        );
    }

    public record KdsBoardSnapshot(
            List<KdsTicketView> incomingOrders,
            List<KdsTicketView> preparationOrders,
            List<KdsTicketView> readyOrders,
            Instant snapshotAt
    ) {
    }

    public record KdsTicketView(
            Long orderId,
            UUID publicId,
            String orderNumber,
            Long tableSessionId,
            Long diningTableId,
            String tableCode,
            String status,
            String specialInstructions,
            Instant placedAt,
            Instant acceptedAt,
            Long version,
            boolean hasOpenIssues,
            boolean readyToConfirmOrder,
            List<KdsItemView> items,
            List<PreparationIssueView> openIssues
    ) {
    }

    public record KdsItemView(
            Long orderItemId,
            String itemName,
            int quantity,
            String itemStatus,
            String specialInstructions,
            Long version,
            boolean blockedByOpenIssue,
            String collectedByWaiterName
    ) {
    }

    public record PreparationIssueView(
            Long id,
            UUID publicId,
            Long orderId,
            Long orderItemId,
            String issueType,
            String reason,
            String status,
            Long reportedBy,
            Long resolvedBy,
            String resolutionNote,
            Instant createdAt,
            Instant resolvedAt,
            Long version
    ) {
    }

    public record OrderStatusEventView(String fromStatus, String toStatus) {
    }

    public record KdsTicketDetailView(
            KdsTicketView ticket,
            List<PreparationIssueView> issueHistory,
            List<OrderStatusEventView> statusTimeline
    ) {
    }
}

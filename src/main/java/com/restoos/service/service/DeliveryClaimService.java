package com.restoos.service.service;

import com.restoos.audit.ActorType;
import com.restoos.audit.AuditService;
import com.restoos.dining.domain.TableSession;
import com.restoos.dining.domain.TableSessionStatus;
import com.restoos.dining.repository.TableSessionRepository;
import com.restoos.ordering.domain.Order;
import com.restoos.ordering.domain.OrderItem;
import com.restoos.ordering.domain.OrderItemStatus;
import com.restoos.ordering.domain.OrderStatus;
import com.restoos.ordering.domain.OrderStatusEvent;
import com.restoos.ordering.repository.OrderStatusEventRepository;
import com.restoos.service.domain.DeliveryClaim;
import com.restoos.service.domain.DeliveryClaimItem;
import com.restoos.service.domain.DeliveryClaimItemStatus;
import com.restoos.service.domain.DeliveryClaimStatus;
import com.restoos.service.domain.ServiceRequest;
import com.restoos.service.domain.ServiceRequestStatus;
import com.restoos.service.event.DeliveryClaimReleasedEvent;
import com.restoos.service.event.DeliveryCompletedEvent;
import com.restoos.service.repository.DeliveryClaimItemRepository;
import com.restoos.service.repository.DeliveryClaimRepository;
import com.restoos.service.repository.ServiceRequestRepository;
import com.restoos.service.repository.WaiterOrderItemRepository;
import com.restoos.service.repository.WaiterOrderRepository;
import com.restoos.shared.domain.DomainException;
import com.restoos.shared.event.DeliveryClaimedEvent;
import com.restoos.shared.event.OrderStatusChangedEvent;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Generalised Waiter Operations & Mandatory DeliveryClaim service (WTR-01..WTR-06, Q-P2-06, ADR-006).
 * Enforces item-level active claim uniqueness (uq_active_claim_per_order_item) and @Version concurrency guards.
 */
@Service
public class DeliveryClaimService {

    private static final List<OrderStatus> ACTIVE_ORDER_STATUSES = List.of(
            OrderStatus.PLACED,
            OrderStatus.ACCEPTED,
            OrderStatus.PREPARING,
            OrderStatus.READY
    );

    private static final List<TableSessionStatus> ACTIVE_SESSION_STATUSES = List.of(
            TableSessionStatus.OPEN,
            TableSessionStatus.BILL_REQUESTED
    );

    private static final List<ServiceRequestStatus> OPEN_REQUEST_STATUSES = List.of(
            ServiceRequestStatus.PENDING,
            ServiceRequestStatus.ACKNOWLEDGED
    );

    private final DeliveryClaimRepository claimRepository;
    private final DeliveryClaimItemRepository claimItemRepository;
    private final WaiterOrderRepository orderRepository;
    private final WaiterOrderItemRepository orderItemRepository;
    private final OrderStatusEventRepository statusEventRepository;
    private final TableSessionRepository tableSessionRepository;
    private final ServiceRequestRepository serviceRequestRepository;
    private final AuditService auditService;
    private final ApplicationEventPublisher eventPublisher;
    private final JdbcTemplate jdbcTemplate;

    public DeliveryClaimService(
            DeliveryClaimRepository claimRepository,
            DeliveryClaimItemRepository claimItemRepository,
            WaiterOrderRepository orderRepository,
            WaiterOrderItemRepository orderItemRepository,
            OrderStatusEventRepository statusEventRepository,
            TableSessionRepository tableSessionRepository,
            ServiceRequestRepository serviceRequestRepository,
            AuditService auditService,
            ApplicationEventPublisher eventPublisher,
            @Autowired(required = false) JdbcTemplate jdbcTemplate
    ) {
        this.claimRepository = claimRepository;
        this.claimItemRepository = claimItemRepository;
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.statusEventRepository = statusEventRepository;
        this.tableSessionRepository = tableSessionRepository;
        this.serviceRequestRepository = serviceRequestRepository;
        this.auditService = auditService;
        this.eventPublisher = eventPublisher;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional(readOnly = true)
    public WaiterDashboardSnapshot getDashboardSnapshot(Long currentWaiterId) {
        List<TableSession> activeSessions =
                tableSessionRepository.findAllByStatusInOrderByOpenedAtDesc(ACTIVE_SESSION_STATUSES);
        List<ServiceRequest> openCalls =
                serviceRequestRepository.findByStatusInOrderByCreatedAtAsc(OPEN_REQUEST_STATUSES);
        List<Order> readyCapableOrders = orderRepository.findByStatusInOrderByPlacedAtAsc(
                List.of(OrderStatus.PREPARING, OrderStatus.READY));

        Map<Long, String> tableCodeBySession = new HashMap<>();
        for (TableSession ts : activeSessions) {
            tableCodeBySession.put(ts.getId(), ts.getTableCode());
        }

        List<Long> missingSessionIds = readyCapableOrders.stream()
                .map(Order::getTableSessionId)
                .filter(id -> !tableCodeBySession.containsKey(id))
                .distinct()
                .toList();
        if (!missingSessionIds.isEmpty()) {
            for (TableSession ts : tableSessionRepository.findAllById(missingSessionIds)) {
                tableCodeBySession.put(ts.getId(), ts.getTableCode());
            }
        }

        List<Long> readyItemIds = readyCapableOrders.stream()
                .flatMap(o -> o.getItems().stream())
                .filter(i -> i.getItemStatus() == OrderItemStatus.READY)
                .map(OrderItem::getId)
                .filter(Objects::nonNull)
                .toList();

        Map<Long, DeliveryClaimItem> activeClaimItemByOrderItem = new HashMap<>();
        if (!readyItemIds.isEmpty()) {
            for (DeliveryClaimItem dci : claimItemRepository.findByOrderItemIdInAndStatus(
                    readyItemIds, DeliveryClaimItemStatus.CLAIMED)) {
                activeClaimItemByOrderItem.put(dci.getOrderItemId(), dci);
            }
        }

        List<WaiterReadyOrderView> readyOrders = new ArrayList<>();
        int unclaimedReadyItemCount = 0;
        for (Order order : readyCapableOrders) {
            List<WaiterReadyItemView> readyViews = new ArrayList<>();
            int orderUnclaimedCount = 0;
            for (OrderItem item : order.getItems()) {
                if (item.getItemStatus() != OrderItemStatus.READY) {
                    continue;
                }
                DeliveryClaimItem claimItem = activeClaimItemByOrderItem.get(item.getId());
                Long claimedByWaiterId = claimItem != null ? claimItem.getDeliveryClaim().getWaiterId() : null;
                String claimedByWaiterName = claimItem != null ? claimItem.getDeliveryClaim().getWaiterName() : null;
                Long claimId = claimItem != null ? claimItem.getDeliveryClaim().getId() : null;
                boolean claimable = claimItem == null;
                if (claimable) {
                    orderUnclaimedCount++;
                    unclaimedReadyItemCount++;
                }
                readyViews.add(new WaiterReadyItemView(
                        item.getId(),
                        item.getItemNameSnapshot(),
                        item.getQuantity(),
                        item.getSpecialInstructions(),
                        item.getVersion(),
                        claimId,
                        claimedByWaiterId,
                        claimedByWaiterName,
                        claimable
                ));
            }
            if (!readyViews.isEmpty()) {
                String tableCode = tableCodeBySession.getOrDefault(
                        order.getTableSessionId(), "T-" + order.getDiningTableId());
                readyOrders.add(new WaiterReadyOrderView(
                        order.getId(),
                        order.getOrderNumber(),
                        order.getTableSessionId(),
                        tableCode,
                        order.getStatus().name(),
                        order.getPlacedAt(),
                        orderUnclaimedCount,
                        readyViews
                ));
            }
        }

        List<DeliveryClaim> allActiveClaimEntities =
                claimRepository.findByStatusOrderByClaimedAtAsc(DeliveryClaimStatus.CLAIMED);
        Map<Long, Order> claimOrdersById = loadOrdersMapForClaims(allActiveClaimEntities);

        List<WaiterClaimView> myActiveClaims = new ArrayList<>();
        List<WaiterClaimView> allActiveClaims = new ArrayList<>();
        for (DeliveryClaim claim : allActiveClaimEntities) {
            Order order = claimOrdersById.get(claim.getOrderId());
            if (order != null && !tableCodeBySession.containsKey(order.getTableSessionId())) {
                tableSessionRepository.findById(order.getTableSessionId())
                        .ifPresent(ts -> tableCodeBySession.put(ts.getId(), ts.getTableCode()));
            }
            WaiterClaimView view = toClaimView(claim, order, tableCodeBySession);
            allActiveClaims.add(view);
            if (currentWaiterId != null && Objects.equals(claim.getWaiterId(), currentWaiterId)) {
                myActiveClaims.add(view);
            }
        }

        List<WaiterTableCardView> tableCards = buildTableCards(activeSessions, openCalls);
        List<WaiterCallView> callViews = openCalls.stream()
                .map(sr -> new WaiterCallView(
                        sr.getId(),
                        sr.getPublicId(),
                        sr.getTableSessionId(),
                        sr.getTableCode(),
                        sr.getRequestType().name(),
                        sr.getNote(),
                        sr.getStatus().name(),
                        sr.getAcknowledgedBy(),
                        sr.getCreatedAt(),
                        sr.getVersion()
                ))
                .toList();

        WaiterSummaryCounters counters = new WaiterSummaryCounters(
                unclaimedReadyItemCount,
                myActiveClaims.size(),
                openCalls.size(),
                activeSessions.size()
        );

        return new WaiterDashboardSnapshot(
                counters,
                tableCards,
                readyOrders,
                myActiveClaims,
                allActiveClaims,
                callViews,
                Instant.now()
        );
    }

    @Transactional
    public DeliveryClaim collectOrderOrItems(
            Long orderId,
            List<Long> requestedItemIds,
            Long waiterId,
            String waiterName
    ) {
        if (waiterId == null || waiterName == null || waiterName.isBlank()) {
            throw DomainException.badRequest("WAITER_REQUIRED", "Authenticated waiter identity is required.");
        }
        Order order = orderRepository.findWithItemsById(orderId)
                .orElseThrow(() -> DomainException.notFound("ORDER_NOT_FOUND", "Order not found: " + orderId));

        List<Long> targetItemIds = resolveTargetItemsForClaim(order, requestedItemIds);
        Instant now = Instant.now();
        DeliveryClaim claim = DeliveryClaim.create(
                order.getId(),
                order.getTableSessionId(),
                order.getDiningTableId(),
                waiterId,
                waiterName,
                targetItemIds,
                now
        );

        DeliveryClaim saved;
        try {
            saved = claimRepository.saveAndFlush(claim);
        } catch (DataIntegrityViolationException ex) {
            throw DomainException.conflict("ITEM_ALREADY_CLAIMED",
                    "One or more ready items were already claimed by another waiter.");
        }

        auditService.record(
                ActorType.STAFF,
                waiterId,
                "DELIVERY_CLAIMED",
                "DeliveryClaim",
                String.valueOf(saved.getId()),
                null,
                "{\"orderId\":" + order.getId() + ",\"itemCount\":" + targetItemIds.size() + "}",
                "Waiter collected ready item(s) for delivery"
        );
        eventPublisher.publishEvent(new DeliveryClaimedEvent(
                saved.getId(),
                order.getId(),
                order.getTableSessionId(),
                waiterId,
                now
        ));
        return saved;
    }

    @Transactional
    public Order markItemServed(
            Long orderItemId,
            Long actingStaffId,
            boolean managerOrOwnerOverride,
            Long expectedClaimVersion,
            Long expectedItemVersion
    ) {
        if (actingStaffId == null) {
            throw DomainException.badRequest("WAITER_REQUIRED", "Authenticated waiter identity is required.");
        }

        OrderItem item = orderItemRepository.findWithOrderAndSiblingsById(orderItemId)
                .orElseThrow(() -> DomainException.notFound("ORDER_ITEM_NOT_FOUND",
                        "Order item not found: " + orderItemId));

        if (expectedItemVersion != null && !expectedItemVersion.equals(item.getVersion())) {
            throw DomainException.conflict("OPTIMISTIC_LOCK_CONFLICT",
                    "Item '" + item.getItemNameSnapshot() + "' was modified concurrently. Please refresh.");
        }

        if (item.getItemStatus() != OrderItemStatus.READY) {
            throw DomainException.conflict("ITEM_NOT_READY",
                    "Item '" + item.getItemNameSnapshot() + "' cannot be marked SERVED from state "
                            + item.getItemStatus());
        }

        DeliveryClaimItem claimItem = claimItemRepository
                .findWithClaimByOrderItemIdAndStatus(orderItemId, DeliveryClaimItemStatus.CLAIMED)
                .orElseThrow(() -> DomainException.conflict("DELIVERY_CLAIM_REQUIRED",
                        "Item '" + item.getItemNameSnapshot()
                                + "' must be collected via an active DeliveryClaim before marking SERVED."));

        DeliveryClaim claim = claimItem.getDeliveryClaim();
        if (expectedClaimVersion != null && !expectedClaimVersion.equals(claim.getVersion())) {
            throw DomainException.conflict("OPTIMISTIC_LOCK_CONFLICT",
                    "Delivery claim #" + claim.getId() + " was modified concurrently. Please refresh.");
        }

        Instant now = Instant.now();
        Order order = item.getOrder();
        OrderStatus previousOrderStatus = order.getStatus();

        claim.markItemServed(orderItemId, actingStaffId, managerOrOwnerOverride, now);
        item.markServed(actingStaffId, now);
        order.recomputeStatusFromItems();

        try {
            claimRepository.saveAndFlush(claim);
            Order savedOrder = orderRepository.saveAndFlush(order);

            if (savedOrder.getStatus() != previousOrderStatus) {
                statusEventRepository.save(OrderStatusEvent.of(
                        savedOrder.getId(), previousOrderStatus, savedOrder.getStatus(),
                        ActorType.STAFF, actingStaffId,
                        savedOrder.getStatus() == OrderStatus.SERVED
                                ? "All active items served to table"
                                : "Item served: " + item.getItemNameSnapshot(),
                        now));
                eventPublisher.publishEvent(new OrderStatusChangedEvent(
                        savedOrder.getId(), savedOrder.getTableSessionId(), savedOrder.getDiningTableId(),
                        previousOrderStatus.name(), savedOrder.getStatus().name(), now));
            }

            auditService.record(
                    ActorType.STAFF,
                    actingStaffId,
                    "ORDER_ITEM_MARKED_SERVED",
                    "OrderItem",
                    String.valueOf(orderItemId),
                    "{\"itemStatus\":\"READY\"}",
                    "{\"itemStatus\":\"SERVED\",\"servedBy\":" + actingStaffId
                            + ",\"claimId\":" + claim.getId() + "}",
                    managerOrOwnerOverride && !Objects.equals(claim.getWaiterId(), actingStaffId)
                            ? "Manager/Owner delivery override"
                            : "Served by claiming waiter"
            );
            eventPublisher.publishEvent(new DeliveryCompletedEvent(
                    claim.getId(),
                    savedOrder.getId(),
                    orderItemId,
                    savedOrder.getTableSessionId(),
                    actingStaffId,
                    now
            ));
            return savedOrder;
        } catch (OptimisticLockingFailureException ex) {
            throw DomainException.conflict("OPTIMISTIC_LOCK_CONFLICT",
                    "Concurrent update detected while marking item served. Please refresh.");
        }
    }

    @Transactional
    public Order markClaimServed(
            Long claimId,
            Long actingStaffId,
            boolean managerOrOwnerOverride,
            Long expectedClaimVersion
    ) {
        DeliveryClaim claim = claimRepository.findWithItemsById(claimId)
                .orElseThrow(() -> DomainException.notFound("DELIVERY_CLAIM_NOT_FOUND",
                        "Delivery claim not found: " + claimId));
        if (expectedClaimVersion != null && !expectedClaimVersion.equals(claim.getVersion())) {
            throw DomainException.conflict("OPTIMISTIC_LOCK_CONFLICT",
                    "Delivery claim #" + claimId + " was modified concurrently.");
        }
        List<Long> activeItemIds = claim.activeOrderItemIds();
        if (activeItemIds.isEmpty()) {
            throw DomainException.conflict("CLAIM_NOT_ACTIVE",
                    "Delivery claim #" + claimId + " has no active claimed items.");
        }
        Order lastOrder = null;
        for (Long itemId : activeItemIds) {
            lastOrder = markItemServed(itemId, actingStaffId, managerOrOwnerOverride, null, null);
        }
        return lastOrder;
    }

    @Transactional
    public DeliveryClaim releaseClaim(
            Long claimId,
            Long actingStaffId,
            boolean managerOrOwnerOverride,
            String reason,
            Long expectedVersion
    ) {
        DeliveryClaim claim = claimRepository.findWithItemsById(claimId)
                .orElseThrow(() -> DomainException.notFound("DELIVERY_CLAIM_NOT_FOUND",
                        "Delivery claim not found: " + claimId));
        if (expectedVersion != null && !expectedVersion.equals(claim.getVersion())) {
            throw DomainException.conflict("OPTIMISTIC_LOCK_CONFLICT",
                    "Delivery claim #" + claimId + " was modified concurrently. Please refresh.");
        }
        Instant now = Instant.now();
        claim.release(actingStaffId, managerOrOwnerOverride, reason, now);
        try {
            DeliveryClaim saved = claimRepository.saveAndFlush(claim);
            auditService.record(
                    ActorType.STAFF,
                    actingStaffId,
                    "DELIVERY_CLAIM_RELEASED",
                    "DeliveryClaim",
                    String.valueOf(saved.getId()),
                    "{\"status\":\"CLAIMED\"}",
                    "{\"status\":\"RELEASED\"}",
                    saved.getReleaseReason()
            );
            eventPublisher.publishEvent(new DeliveryClaimReleasedEvent(
                    saved.getId(),
                    saved.getOrderId(),
                    saved.getTableSessionId(),
                    actingStaffId,
                    saved.getReleaseReason(),
                    now
            ));
            return saved;
        } catch (OptimisticLockingFailureException ex) {
            throw DomainException.conflict("OPTIMISTIC_LOCK_CONFLICT",
                    "Delivery claim #" + claimId + " was modified concurrently. Please refresh.");
        }
    }

    @Transactional
    public DeliveryClaim reassignClaim(
            Long claimId,
            Long managerStaffId,
            Long targetWaiterId,
            String reason,
            Long expectedVersion
    ) {
        if (targetWaiterId == null) {
            throw DomainException.badRequest("TARGET_WAITER_REQUIRED", "Target waiter ID is required.");
        }
        DeliveryClaim oldClaim = claimRepository.findWithItemsById(claimId)
                .orElseThrow(() -> DomainException.notFound("DELIVERY_CLAIM_NOT_FOUND",
                        "Delivery claim not found: " + claimId));
        if (expectedVersion != null && !expectedVersion.equals(oldClaim.getVersion())) {
            throw DomainException.conflict("OPTIMISTIC_LOCK_CONFLICT",
                    "Delivery claim #" + claimId + " was modified concurrently.");
        }
        List<Long> remainingItemIds = oldClaim.activeOrderItemIds();
        if (remainingItemIds.isEmpty()) {
            throw DomainException.conflict("CLAIM_NOT_ACTIVE",
                    "Delivery claim #" + claimId + " has no active items to reassign.");
        }

        String targetWaiterName = resolveTargetWaiterName(targetWaiterId);
        Instant now = Instant.now();
        String releaseMsg = reason != null && !reason.isBlank()
                ? "Reassigned to " + targetWaiterName + ": " + reason.trim()
                : "Reassigned to " + targetWaiterName;

        oldClaim.release(managerStaffId, true, releaseMsg, now);
        claimRepository.saveAndFlush(oldClaim);

        DeliveryClaim reassigned = DeliveryClaim.create(
                oldClaim.getOrderId(),
                oldClaim.getTableSessionId(),
                oldClaim.getDiningTableId(),
                targetWaiterId,
                targetWaiterName,
                remainingItemIds,
                now
        );

        DeliveryClaim savedNew;
        try {
            savedNew = claimRepository.saveAndFlush(reassigned);
        } catch (DataIntegrityViolationException | OptimisticLockingFailureException ex) {
            throw DomainException.conflict("OPTIMISTIC_LOCK_CONFLICT",
                    "Concurrent claim update detected during reassignment.");
        }

        auditService.record(
                ActorType.STAFF,
                managerStaffId,
                "DELIVERY_CLAIM_REASSIGNED",
                "DeliveryClaim",
                String.valueOf(savedNew.getId()),
                "{\"previousClaimId\":" + oldClaim.getId() + ",\"previousWaiterId\":" + oldClaim.getWaiterId() + "}",
                "{\"newClaimId\":" + savedNew.getId() + ",\"newWaiterId\":" + targetWaiterId + "}",
                releaseMsg
        );
        eventPublisher.publishEvent(new DeliveryClaimedEvent(
                savedNew.getId(),
                savedNew.getOrderId(),
                savedNew.getTableSessionId(),
                targetWaiterId,
                now
        ));
        return savedNew;
    }

    private List<Long> resolveTargetItemsForClaim(Order order, List<Long> requestedItemIds) {
        List<OrderItem> orderItems = order.getItems();
        if (requestedItemIds != null && !requestedItemIds.isEmpty()) {
            Set<Long> uniqueIds = new LinkedHashSet<>(requestedItemIds);
            Map<Long, OrderItem> itemMap = new HashMap<>();
            for (OrderItem oi : orderItems) {
                itemMap.put(oi.getId(), oi);
            }
            for (Long reqId : uniqueIds) {
                OrderItem item = itemMap.get(reqId);
                if (item == null) {
                    throw DomainException.notFound("ORDER_ITEM_NOT_FOUND",
                            "OrderItem " + reqId + " does not belong to order " + order.getOrderNumber());
                }
                if (item.getItemStatus() != OrderItemStatus.READY) {
                    throw DomainException.conflict("ITEM_NOT_READY",
                            "Item '" + item.getItemNameSnapshot() + "' must be READY before collecting (current: "
                                    + item.getItemStatus() + ")");
                }
            }
            List<DeliveryClaimItem> alreadyClaimed = claimItemRepository.findByOrderItemIdInAndStatus(
                    uniqueIds, DeliveryClaimItemStatus.CLAIMED);
            if (!alreadyClaimed.isEmpty()) {
                DeliveryClaimItem first = alreadyClaimed.get(0);
                throw DomainException.conflict("ITEM_ALREADY_CLAIMED",
                        "Item is already being collected by " + first.getDeliveryClaim().getWaiterName() + ".");
            }
            return new ArrayList<>(uniqueIds);
        }

        List<OrderItem> readyItems = orderItems.stream()
                .filter(i -> i.getItemStatus() == OrderItemStatus.READY)
                .toList();
        if (readyItems.isEmpty()) {
            throw DomainException.conflict("NO_READY_ITEMS_TO_COLLECT",
                    "Order " + order.getOrderNumber() + " has no READY items to collect.");
        }

        List<Long> readyIds = readyItems.stream().map(OrderItem::getId).toList();
        Set<Long> claimedIds = new LinkedHashSet<>();
        for (DeliveryClaimItem active : claimItemRepository.findByOrderItemIdInAndStatus(
                readyIds, DeliveryClaimItemStatus.CLAIMED)) {
            claimedIds.add(active.getOrderItemId());
        }

        List<Long> unclaimedReadyIds = readyIds.stream()
                .filter(id -> !claimedIds.contains(id))
                .toList();
        if (unclaimedReadyIds.isEmpty()) {
            throw DomainException.conflict("ITEMS_ALREADY_CLAIMED",
                    "All ready items on order " + order.getOrderNumber() + " are already claimed for delivery.");
        }
        return unclaimedReadyIds;
    }

    private Map<Long, Order> loadOrdersMapForClaims(List<DeliveryClaim> claims) {
        if (claims.isEmpty()) {
            return Map.of();
        }
        Set<Long> orderIds = new LinkedHashSet<>();
        for (DeliveryClaim c : claims) {
            orderIds.add(c.getOrderId());
        }
        Map<Long, Order> map = new HashMap<>();
        for (Order o : orderRepository.findAllById(orderIds)) {
            orderRepository.findWithItemsById(o.getId()).ifPresent(loaded -> map.put(loaded.getId(), loaded));
        }
        return map;
    }

    private WaiterClaimView toClaimView(
            DeliveryClaim claim,
            Order order,
            Map<Long, String> tableCodeBySession
    ) {
        Map<Long, OrderItem> itemById = new HashMap<>();
        if (order != null) {
            for (OrderItem oi : order.getItems()) {
                itemById.put(oi.getId(), oi);
            }
        }
        List<WaiterClaimItemView> itemViews = claim.getItems().stream()
                .map(dci -> {
                    OrderItem oi = itemById.get(dci.getOrderItemId());
                    return new WaiterClaimItemView(
                            dci.getId(),
                            dci.getOrderItemId(),
                            oi != null ? oi.getItemNameSnapshot() : ("Item #" + dci.getOrderItemId()),
                            oi != null ? oi.getQuantity() : 1,
                            dci.getStatus().name(),
                            oi != null ? oi.getVersion() : null
                    );
                })
                .toList();
        String tableCode = tableCodeBySession.getOrDefault(
                claim.getTableSessionId(), "T-" + claim.getDiningTableId());
        return new WaiterClaimView(
                claim.getId(),
                claim.getPublicId(),
                claim.getOrderId(),
                order != null ? order.getOrderNumber() : ("ORD-" + claim.getOrderId()),
                claim.getTableSessionId(),
                tableCode,
                claim.getWaiterId(),
                claim.getWaiterName(),
                claim.getStatus().name(),
                claim.getClaimedAt(),
                claim.getVersion(),
                itemViews
        );
    }

    private List<WaiterTableCardView> buildTableCards(
            List<TableSession> activeSessions,
            List<ServiceRequest> openCalls
    ) {
        if (activeSessions.isEmpty()) {
            return List.of();
        }
        List<Long> sessionIds = activeSessions.stream().map(TableSession::getId).toList();
        List<Order> sessionOrders = orderRepository.findByTableSessionIdInOrderByPlacedAtAsc(sessionIds);
        Map<Long, String> billStatuses = loadBillStatusesBySession(sessionIds);

        Map<Long, Integer> activeOrderCount = new HashMap<>();
        Map<Long, Integer> readyItemCount = new HashMap<>();
        for (Order o : sessionOrders) {
            if (!o.getStatus().isTerminal()) {
                activeOrderCount.merge(o.getTableSessionId(), 1, Integer::sum);
            }
            int readyOnOrder = (int) o.getItems().stream()
                    .filter(i -> i.getItemStatus() == OrderItemStatus.READY)
                    .count();
            if (readyOnOrder > 0) {
                readyItemCount.merge(o.getTableSessionId(), readyOnOrder, Integer::sum);
            }
        }

        Map<Long, Integer> openCallCount = new HashMap<>();
        for (ServiceRequest sr : openCalls) {
            openCallCount.merge(sr.getTableSessionId(), 1, Integer::sum);
        }

        List<WaiterTableCardView> cards = new ArrayList<>();
        for (TableSession ts : activeSessions) {
            cards.add(new WaiterTableCardView(
                    ts.getId(),
                    ts.getTableCode(),
                    ts.getStatus().name(),
                    activeOrderCount.getOrDefault(ts.getId(), 0),
                    readyItemCount.getOrDefault(ts.getId(), 0),
                    openCallCount.getOrDefault(ts.getId(), 0),
                    billStatuses.getOrDefault(ts.getId(), "UNPAID"),
                    ts.getOpenedAt()
            ));
        }
        return cards;
    }

    private Map<Long, String> loadBillStatusesBySession(List<Long> sessionIds) {
        if (jdbcTemplate == null || sessionIds.isEmpty()) {
            return Map.of();
        }
        try {
            String placeholders = String.join(",", sessionIds.stream().map(ignored -> "?").toList());
            String sql = "SELECT table_session_id, status FROM bills WHERE table_session_id IN (" + placeholders + ")";
            Map<Long, String> map = new HashMap<>();
            jdbcTemplate.query(sql, rs -> {
                map.put(rs.getLong("table_session_id"), rs.getString("status"));
            }, sessionIds.toArray());
            return map;
        } catch (RuntimeException ex) {
            return Map.of();
        }
    }

    private String resolveTargetWaiterName(Long targetWaiterId) {
        if (jdbcTemplate == null) {
            return "Waiter #" + targetWaiterId;
        }
        try {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                    "SELECT full_name, is_active FROM staff_users WHERE id = ?", targetWaiterId);
            if (rows.isEmpty()) {
                throw DomainException.notFound("TARGET_WAITER_NOT_FOUND",
                        "Target staff user not found: " + targetWaiterId);
            }
            Object activeObj = rows.get(0).get("is_active");
            if (Boolean.FALSE.equals(activeObj)) {
                throw DomainException.conflict("TARGET_WAITER_INACTIVE",
                        "Target staff user is inactive and cannot receive claims.");
            }
            Object nameObj = rows.get(0).get("full_name");
            return nameObj != null ? nameObj.toString() : ("Waiter #" + targetWaiterId);
        } catch (DomainException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            return "Waiter #" + targetWaiterId;
        }
    }

    public record WaiterDashboardSnapshot(
            WaiterSummaryCounters summary,
            List<WaiterTableCardView> activeTables,
            List<WaiterReadyOrderView> readyOrders,
            List<WaiterClaimView> myActiveClaims,
            List<WaiterClaimView> allActiveClaims,
            List<WaiterCallView> openCalls,
            Instant snapshotAt
    ) {
    }

    public record WaiterSummaryCounters(
            int readyToCollectItems,
            int myActiveClaims,
            int pendingCalls,
            int activeTables
    ) {
    }

    public record WaiterTableCardView(
            Long tableSessionId,
            String tableCode,
            String sessionStatus,
            int activeOrders,
            int readyItems,
            int openCalls,
            String billStatus,
            Instant openedAt
    ) {
    }

    public record WaiterReadyOrderView(
            Long orderId,
            String orderNumber,
            Long tableSessionId,
            String tableCode,
            String orderStatus,
            Instant placedAt,
            int unclaimedReadyCount,
            List<WaiterReadyItemView> items
    ) {
    }

    public record WaiterReadyItemView(
            Long orderItemId,
            String itemName,
            int quantity,
            String specialInstructions,
            Long itemVersion,
            Long activeClaimId,
            Long claimedByWaiterId,
            String claimedByWaiterName,
            boolean claimable
    ) {
    }

    public record WaiterClaimView(
            Long claimId,
            UUID publicId,
            Long orderId,
            String orderNumber,
            Long tableSessionId,
            String tableCode,
            Long waiterId,
            String waiterName,
            String status,
            Instant claimedAt,
            Long version,
            List<WaiterClaimItemView> items
    ) {
    }

    public record WaiterClaimItemView(
            Long claimItemId,
            Long orderItemId,
            String itemName,
            int quantity,
            String status,
            Long orderItemVersion
    ) {
    }

    public record WaiterCallView(
            Long requestId,
            UUID publicId,
            Long tableSessionId,
            String tableCode,
            String requestType,
            String note,
            String status,
            Long acknowledgedBy,
            Instant createdAt,
            Long version
    ) {
    }
}

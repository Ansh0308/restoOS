package com.restoos.ordering.service;

import com.restoos.audit.ActorType;
import com.restoos.audit.AuditService;
import com.restoos.ordering.domain.CartItem;
import com.restoos.ordering.domain.Order;
import com.restoos.ordering.domain.OrderItem;
import com.restoos.ordering.domain.OrderStatus;
import com.restoos.ordering.domain.OrderStatusEvent;
import com.restoos.ordering.repository.CartItemRepository;
import com.restoos.ordering.repository.OrderRepository;
import com.restoos.ordering.repository.OrderStatusEventRepository;
import com.restoos.shared.contract.BillingOrderContract;
import com.restoos.shared.contract.MenuReadContract;
import com.restoos.shared.contract.OrderContract;
import com.restoos.shared.contract.SessionReadContract;
import com.restoos.shared.domain.DomainException;
import com.restoos.shared.event.OrderPlacedEvent;
import com.restoos.shared.event.OrderStatusChangedEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Idempotent order placement, BigDecimal snapshot capture, and customer pre-acceptance cancellation.
 */
@Service
public class OrderPlacementService implements OrderContract, BillingOrderContract {

    private final OrderRepository orderRepository;
    private final OrderStatusEventRepository statusEventRepository;
    private final CartItemRepository cartItemRepository;
    private final MenuReadContract menuReadContract;
    private final SessionReadContract sessionReadContract;
    private final AuditService auditService;
    private final ApplicationEventPublisher eventPublisher;

    public OrderPlacementService(
            OrderRepository orderRepository,
            OrderStatusEventRepository statusEventRepository,
            CartItemRepository cartItemRepository,
            MenuReadContract menuReadContract,
            SessionReadContract sessionReadContract,
            AuditService auditService,
            ApplicationEventPublisher eventPublisher
    ) {
        this.orderRepository = orderRepository;
        this.statusEventRepository = statusEventRepository;
        this.cartItemRepository = cartItemRepository;
        this.menuReadContract = menuReadContract;
        this.sessionReadContract = sessionReadContract;
        this.auditService = auditService;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public Order placeOrderFromCart(
            Long tableSessionId,
            Long customerSessionId,
            String idempotencyKey,
            String orderInstructions
    ) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw DomainException.badRequest("MISSING_IDEMPOTENCY_KEY", "Idempotency-Key is required");
        }
        String normalizedKey = idempotencyKey.trim();

        Optional<Order> existing = orderRepository
                .findWithItemsByTableSessionIdAndIdempotencyKey(tableSessionId, normalizedKey);
        if (existing.isPresent()) {
            return existing.get();
        }

        SessionReadContract.ActiveSessionView session = sessionReadContract.findSessionById(tableSessionId)
                .orElseThrow(() -> DomainException.conflict("SESSION_CLOSED", "Dining session is not active"));

        List<CartItem> cartItems = cartItemRepository.findAllByTableSessionIdOrderByIdAsc(tableSessionId);
        if (cartItems.isEmpty()) {
            throw DomainException.badRequest("EMPTY_CART", "Cannot place an order with an empty cart");
        }

        Instant now = Instant.now();
        String orderNumber = "ORD-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        Order order = Order.placeNew(
                orderNumber,
                tableSessionId,
                session.tableId(),
                normalizedKey,
                orderInstructions,
                now
        );

        for (CartItem cartItem : cartItems) {
            MenuReadContract.MenuItemView menu = menuReadContract.findActiveItem(cartItem.getMenuItemId())
                    .filter(MenuReadContract.MenuItemView::available)
                    .orElseThrow(() -> DomainException.conflict("ITEM_UNAVAILABLE",
                            "Menu item is no longer available: " + cartItem.getMenuItemId()));
            order.addItemSnapshot(
                    menu.id(),
                    menu.name(),
                    menu.unitPrice(),
                    cartItem.getQuantity(),
                    cartItem.getSpecialInstructions()
            );
        }

        try {
            Order saved = orderRepository.saveAndFlush(order);
            statusEventRepository.save(OrderStatusEvent.of(
                    saved.getId(), null, OrderStatus.PLACED, ActorType.CUSTOMER, customerSessionId,
                    "Customer placed order", now));
            cartItemRepository.deleteAllByTableSessionId(tableSessionId);

            auditService.record(ActorType.CUSTOMER, customerSessionId, "ORDER_PLACED", "Order",
                    String.valueOf(saved.getId()), null,
                    "{\"orderNumber\":\"" + saved.getOrderNumber() + "\",\"subtotal\":" + saved.getSubtotalAmount() + "}",
                    "Order placed");
            eventPublisher.publishEvent(new OrderPlacedEvent(
                    saved.getId(), tableSessionId, session.tableId(), saved.getSubtotalAmount(), now));
            return saved;
        } catch (DataIntegrityViolationException ex) {
            return orderRepository.findWithItemsByTableSessionIdAndIdempotencyKey(tableSessionId, normalizedKey)
                    .orElseThrow(() -> ex);
        }
    }

    @Transactional
    public Order cancelByCustomer(Long tableSessionId, Long orderId, Long customerSessionId, String reason) {
        Order order = orderRepository.findWithItemsById(orderId)
                .filter(o -> o.getTableSessionId().equals(tableSessionId))
                .orElseThrow(() -> DomainException.notFound("ORDER_NOT_FOUND", "Order not found: " + orderId));

        OrderStatus previous = order.getStatus();
        Instant now = Instant.now();
        order.cancelByCustomer(reason, now);
        Order saved = orderRepository.saveAndFlush(order);

        statusEventRepository.save(OrderStatusEvent.of(
                saved.getId(), previous, OrderStatus.CANCELLED, ActorType.CUSTOMER, customerSessionId,
                saved.getCancelReason(), now));
        auditService.record(ActorType.CUSTOMER, customerSessionId, "ORDER_CANCELLED_BY_CUSTOMER", "Order",
                String.valueOf(saved.getId()), "{\"status\":\"" + previous + "\"}",
                "{\"status\":\"CANCELLED\"}", saved.getCancelReason());
        eventPublisher.publishEvent(new OrderStatusChangedEvent(
                saved.getId(), saved.getTableSessionId(), saved.getDiningTableId(),
                previous.name(), OrderStatus.CANCELLED.name(), now));
        return saved;
    }

    @Transactional
    public Order cancelByStaff(Long orderId, Long staffId, String reason) {
        Order order = orderRepository.findWithItemsById(orderId)
                .orElseThrow(() -> DomainException.notFound("ORDER_NOT_FOUND", "Order not found: " + orderId));
        OrderStatus previous = order.getStatus();
        Instant now = Instant.now();
        order.cancelByStaff(reason, now);
        Order saved = orderRepository.saveAndFlush(order);

        statusEventRepository.save(OrderStatusEvent.of(
                saved.getId(), previous, OrderStatus.CANCELLED, ActorType.STAFF, staffId,
                saved.getCancelReason(), now));
        auditService.record(ActorType.STAFF, staffId, "ORDER_CANCELLED_BY_STAFF", "Order",
                String.valueOf(saved.getId()), "{\"status\":\"" + previous + "\"}",
                "{\"status\":\"CANCELLED\"}", saved.getCancelReason());
        eventPublisher.publishEvent(new OrderStatusChangedEvent(
                saved.getId(), saved.getTableSessionId(), saved.getDiningTableId(),
                previous.name(), OrderStatus.CANCELLED.name(), now));
        return saved;
    }

    @Transactional
    public Order acceptOrderForTestOrKitchen(Long orderId, Long staffId) {
        Order order = orderRepository.findWithItemsById(orderId)
                .orElseThrow(() -> DomainException.notFound("ORDER_NOT_FOUND", "Order not found: " + orderId));
        OrderStatus previous = order.getStatus();
        Instant now = Instant.now();
        order.accept(now);
        Order saved = orderRepository.saveAndFlush(order);
        statusEventRepository.save(OrderStatusEvent.of(
                saved.getId(), previous, OrderStatus.ACCEPTED, ActorType.STAFF, staffId, "Kitchen accepted", now));
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<OrderView> findOrder(Long orderId) {
        return orderRepository.findWithItemsById(orderId).map(this::toOrderView);
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderView> findOrdersBySession(Long tableSessionId) {
        return orderRepository.findAllByTableSessionIdOrderByPlacedAtDesc(tableSessionId).stream()
                .map(this::toOrderView)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<BillableOrderLine> findBillableLinesForSession(Long tableSessionId) {
        return orderRepository.findAllByTableSessionIdOrderByPlacedAtDesc(tableSessionId).stream()
                .filter(o -> o.getStatus().isBillable())
                .flatMap(o -> o.getItems().stream()
                        .filter(i -> i.getItemStatus().isActive())
                        .map(i -> new BillableOrderLine(
                                o.getId(),
                                i.getId(),
                                i.getItemNameSnapshot(),
                                i.getQuantity(),
                                i.getUnitPriceSnapshot(),
                                i.getLineTotalSnapshot()
                        )))
                .toList();
    }

    private OrderView toOrderView(Order order) {
        List<OrderItemView> itemViews = order.getItems().stream()
                .map(i -> new OrderItemView(
                        i.getId(),
                        i.getMenuItemId(),
                        i.getItemNameSnapshot(),
                        i.getQuantity(),
                        i.getUnitPriceSnapshot(),
                        i.getItemStatus().name()
                ))
                .toList();
        return new OrderView(
                order.getId(),
                order.getTableSessionId(),
                order.getDiningTableId(),
                order.getStatus().name(),
                order.getSubtotalAmount(),
                order.getPlacedAt(),
                itemViews
        );
    }
}


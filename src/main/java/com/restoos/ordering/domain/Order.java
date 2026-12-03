package com.restoos.ordering.domain;

import com.restoos.shared.domain.BaseEntity;
import com.restoos.shared.domain.DomainException;
import com.restoos.shared.domain.Money;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Order aggregate enforcing the 5-state lifecycle (PLACED -> ACCEPTED -> PREPARING -> READY -> SERVED),
 * idempotency, optimistic locking, and pre-acceptance customer cancellation.
 */
@Entity
@Table(name = "orders")
public class Order extends BaseEntity {

    @Column(name = "public_id", nullable = false, unique = true)
    private UUID publicId;

    @Column(name = "order_number", nullable = false, unique = true, length = 32)
    private String orderNumber;

    @Column(name = "table_session_id", nullable = false)
    private Long tableSessionId;

    @Column(name = "dining_table_id", nullable = false)
    private Long diningTableId;

    @Column(name = "idempotency_key", nullable = false, length = 128)
    private String idempotencyKey;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private OrderStatus status;

    @Column(name = "subtotal_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal subtotalAmount;

    @Column(name = "special_instructions", length = 500)
    private String specialInstructions;

    @Column(name = "cancel_reason", length = 255)
    private String cancelReason;

    @Column(name = "placed_at", nullable = false)
    private Instant placedAt;

    @Column(name = "accepted_at")
    private Instant acceptedAt;

    @Column(name = "cancelled_at")
    private Instant cancelledAt;

    @Version
    @Column(name = "version", nullable = false)
    private Long version = 0L;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderItem> items = new ArrayList<>();

    protected Order() {
    }

    public static Order placeNew(
            String orderNumber,
            Long tableSessionId,
            Long diningTableId,
            String idempotencyKey,
            String specialInstructions,
            Instant now
    ) {
        Order order = new Order();
        order.publicId = UUID.randomUUID();
        order.orderNumber = orderNumber;
        order.tableSessionId = tableSessionId;
        order.diningTableId = diningTableId;
        order.idempotencyKey = idempotencyKey;
        order.status = OrderStatus.PLACED;
        order.subtotalAmount = Money.zero().amount();
        order.specialInstructions = specialInstructions;
        order.placedAt = now;
        return order;
    }

    public void addItemSnapshot(
            Long menuItemId,
            String itemName,
            BigDecimal unitPrice,
            int quantity,
            String itemInstructions
    ) {
        OrderItem item = OrderItem.snapshot(this, menuItemId, itemName, unitPrice, quantity, itemInstructions);
        this.items.add(item);
        Money updated = Money.of(this.subtotalAmount).add(Money.of(item.getLineTotalSnapshot()));
        this.subtotalAmount = updated.amount();
    }

    public void accept(Instant now) {
        if (this.status != OrderStatus.PLACED) {
            throw DomainException.conflict("INVALID_ORDER_TRANSITION",
                    "Order " + orderNumber + " cannot be accepted from state " + status);
        }
        this.status = OrderStatus.ACCEPTED;
        this.acceptedAt = now;
        for (OrderItem item : items) {
            if (item.getItemStatus() == OrderItemStatus.PLACED) {
                item.markStatus(OrderItemStatus.ACCEPTED);
            }
        }
    }

    public void cancelByCustomer(String reason, Instant now) {
        if (this.status != OrderStatus.PLACED) {
            throw DomainException.conflict("ORDER_CANNOT_CANCEL_AFTER_ACCEPT",
                    "Order " + orderNumber + " is already " + status + " and can only be cancelled by staff.");
        }
        this.status = OrderStatus.CANCELLED;
        this.cancelReason = reason != null && !reason.isBlank() ? reason.trim() : "Customer cancelled before kitchen acceptance";
        this.cancelledAt = now;
        for (OrderItem item : items) {
            item.markStatus(OrderItemStatus.CANCELLED);
        }
    }

    public void cancelByStaff(String reason, Instant now) {
        if (this.status == OrderStatus.SERVED
                || this.status == OrderStatus.CANCELLED
                || this.status == OrderStatus.REJECTED) {
            throw DomainException.conflict("ORDER_CANNOT_CANCEL_TERMINAL",
                    "Order " + orderNumber + " cannot be cancelled from terminal state " + status);
        }
        if (reason == null || reason.isBlank()) {
            throw DomainException.badRequest("CANCEL_REASON_REQUIRED", "Cancellation reason is required for staff cancellation.");
        }
        this.status = OrderStatus.CANCELLED;
        this.cancelReason = reason.trim();
        this.cancelledAt = now;
        for (OrderItem item : items) {
            item.markStatus(OrderItemStatus.CANCELLED);
        }
    }

    public void reject(String reason, Instant now) {
        if (this.status != OrderStatus.PLACED) {
            throw DomainException.conflict("INVALID_ORDER_TRANSITION",
                    "Order " + orderNumber + " cannot be rejected from state " + status);
        }
        if (reason == null || reason.isBlank()) {
            throw DomainException.badRequest("REJECT_REASON_REQUIRED",
                    "A rejection reason is mandatory when rejecting an order.");
        }
        this.status = OrderStatus.REJECTED;
        this.cancelReason = reason.trim();
        this.cancelledAt = now;
        for (OrderItem item : items) {
            if (item.getItemStatus() == OrderItemStatus.PLACED) {
                item.markStatus(OrderItemStatus.REJECTED);
            }
        }
    }

    public void startPreparingAll() {
        if (this.status != OrderStatus.ACCEPTED && this.status != OrderStatus.PREPARING) {
            throw DomainException.conflict("INVALID_ORDER_TRANSITION",
                    "Order " + orderNumber + " must be ACCEPTED before preparation can start (current: " + status + ")");
        }
        boolean transitioned = false;
        for (OrderItem item : items) {
            if (item.getItemStatus() == OrderItemStatus.ACCEPTED) {
                item.startPreparing();
                transitioned = true;
            }
        }
        if (!transitioned && this.status == OrderStatus.ACCEPTED) {
            throw DomainException.conflict("NO_ACTIVE_ITEMS_TO_PREPARE",
                    "Order " + orderNumber + " has no active accepted items to prepare.");
        }
        recomputeStatusFromItems();
    }

    public void confirmAllActiveItemsReady() {
        if (this.status == OrderStatus.PLACED) {
            throw DomainException.conflict("EXPLICIT_ACCEPTANCE_REQUIRED",
                    "Order " + orderNumber + " must be explicitly accepted before marking ready.");
        }
        List<OrderItem> active = items.stream()
                .filter(i -> i.getItemStatus().isActive())
                .toList();
        if (active.isEmpty()) {
            throw DomainException.conflict("NO_ACTIVE_ITEMS",
                    "Order " + orderNumber + " has no active items.");
        }
        boolean anyStillCooking = active.stream().anyMatch(i ->
                i.getItemStatus() != OrderItemStatus.READY && i.getItemStatus() != OrderItemStatus.SERVED);
        if (anyStillCooking) {
            throw DomainException.conflict("ITEMS_NOT_READY",
                    "All active items on order " + orderNumber + " must be READY before the order is READY.");
        }
        recomputeStatusFromItems();
    }

    /**
     * Derives parent order status deterministically from active (non-cancelled, non-rejected) items.
     */
    public void recomputeStatusFromItems() {
        List<OrderItem> active = items.stream()
                .filter(i -> i.getItemStatus().isActive())
                .toList();
        if (active.isEmpty()) {
            boolean anyRejected = items.stream().anyMatch(i -> i.getItemStatus() == OrderItemStatus.REJECTED);
            this.status = anyRejected ? OrderStatus.REJECTED : OrderStatus.CANCELLED;
            return;
        }
        if (active.stream().allMatch(i -> i.getItemStatus() == OrderItemStatus.SERVED)) {
            this.status = OrderStatus.SERVED;
        } else if (active.stream().allMatch(i ->
                i.getItemStatus() == OrderItemStatus.READY || i.getItemStatus() == OrderItemStatus.SERVED)) {
            this.status = OrderStatus.READY;
        } else if (active.stream().anyMatch(i ->
                i.getItemStatus() == OrderItemStatus.PREPARING
                        || i.getItemStatus() == OrderItemStatus.READY
                        || i.getItemStatus() == OrderItemStatus.SERVED)) {
            this.status = OrderStatus.PREPARING;
        } else if (active.stream().allMatch(i -> i.getItemStatus() == OrderItemStatus.ACCEPTED)) {
            this.status = OrderStatus.ACCEPTED;
        } else {
            this.status = OrderStatus.PLACED;
        }
    }

    public UUID getPublicId() {
        return publicId;
    }

    public String getOrderNumber() {
        return orderNumber;
    }

    public Long getTableSessionId() {
        return tableSessionId;
    }

    public Long getDiningTableId() {
        return diningTableId;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public BigDecimal getSubtotalAmount() {
        return subtotalAmount;
    }

    public String getSpecialInstructions() {
        return specialInstructions;
    }

    public String getCancelReason() {
        return cancelReason;
    }

    public Instant getPlacedAt() {
        return placedAt;
    }

    public Instant getAcceptedAt() {
        return acceptedAt;
    }

    public Instant getCancelledAt() {
        return cancelledAt;
    }

    public List<OrderItem> getItems() {
        return items;
    }

    public Long getVersion() {
        return version;
    }
}


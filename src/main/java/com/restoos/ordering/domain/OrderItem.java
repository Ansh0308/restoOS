package com.restoos.ordering.domain;

import com.restoos.shared.domain.BaseEntity;
import com.restoos.shared.domain.DomainException;
import com.restoos.shared.domain.Money;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Immutable menu-item snapshot captured at order placement so future menu edits never alter historical orders.
 */
@Entity
@Table(name = "order_items")
public class OrderItem extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @Column(name = "menu_item_id", nullable = false)
    private Long menuItemId;

    @Column(name = "item_name_snapshot", nullable = false, length = 160)
    private String itemNameSnapshot;

    @Column(name = "unit_price_snapshot", nullable = false, precision = 12, scale = 2)
    private BigDecimal unitPriceSnapshot;

    @Column(name = "quantity", nullable = false)
    private int quantity;

    @Column(name = "line_total_snapshot", nullable = false, precision = 12, scale = 2)
    private BigDecimal lineTotalSnapshot;

    @Enumerated(EnumType.STRING)
    @Column(name = "item_status", nullable = false, length = 32)
    private OrderItemStatus itemStatus;

    @Column(name = "special_instructions", length = 255)
    private String specialInstructions;

    @Column(name = "served_by")
    private Long servedBy;

    @Column(name = "served_at")
    private Instant servedAt;

    @Version
    @Column(name = "version", nullable = false)
    private Long version = 0L;

    protected OrderItem() {
    }

    public static OrderItem snapshot(
            Order order,
            Long menuItemId,
            String itemName,
            BigDecimal unitPrice,
            int quantity,
            String specialInstructions
    ) {
        Money unitMoney = Money.of(unitPrice).requireNonNegative();
        Money lineTotal = unitMoney.multiply(quantity);

        OrderItem item = new OrderItem();
        item.order = order;
        item.menuItemId = menuItemId;
        item.itemNameSnapshot = itemName;
        item.unitPriceSnapshot = unitMoney.amount();
        item.quantity = quantity;
        item.lineTotalSnapshot = lineTotal.amount();
        item.itemStatus = OrderItemStatus.PLACED;
        item.specialInstructions = specialInstructions;
        return item;
    }

    public void markStatus(OrderItemStatus newStatus) {
        this.itemStatus = newStatus;
    }

    public void startPreparing() {
        if (this.itemStatus != OrderItemStatus.ACCEPTED) {
            throw DomainException.conflict("INVALID_ORDER_ITEM_TRANSITION",
                    "Item '" + itemNameSnapshot + "' must be ACCEPTED to start preparing (current: " + itemStatus + ")");
        }
        this.itemStatus = OrderItemStatus.PREPARING;
    }

    public void markReady() {
        if (this.itemStatus != OrderItemStatus.ACCEPTED && this.itemStatus != OrderItemStatus.PREPARING) {
            throw DomainException.conflict("INVALID_ORDER_ITEM_TRANSITION",
                    "Item '" + itemNameSnapshot + "' cannot be marked READY from state " + itemStatus);
        }
        this.itemStatus = OrderItemStatus.READY;
    }

    public void markServed(Long waiterId, Instant now) {
        if (this.itemStatus != OrderItemStatus.READY) {
            throw DomainException.conflict("ITEM_NOT_READY",
                    "Item '" + itemNameSnapshot + "' must be READY before marking SERVED (current: " + itemStatus + ")");
        }
        if (waiterId == null) {
            throw DomainException.badRequest("WAITER_ID_REQUIRED", "Waiter identity is required to mark served.");
        }
        this.itemStatus = OrderItemStatus.SERVED;
        this.servedBy = waiterId;
        this.servedAt = now;
    }

    public void cancelByStaff() {
        if (!this.itemStatus.isActive() || this.itemStatus == OrderItemStatus.SERVED) {
            throw DomainException.conflict("INVALID_ORDER_ITEM_TRANSITION",
                    "Item '" + itemNameSnapshot + "' cannot be cancelled from state " + itemStatus);
        }
        this.itemStatus = OrderItemStatus.CANCELLED;
    }

    public Order getOrder() {
        return order;
    }

    public Long getMenuItemId() {
        return menuItemId;
    }

    public String getItemNameSnapshot() {
        return itemNameSnapshot;
    }

    public BigDecimal getUnitPriceSnapshot() {
        return unitPriceSnapshot;
    }

    public int getQuantity() {
        return quantity;
    }

    public BigDecimal getLineTotalSnapshot() {
        return lineTotalSnapshot;
    }

    public OrderItemStatus getItemStatus() {
        return itemStatus;
    }

    public String getSpecialInstructions() {
        return specialInstructions;
    }

    public Long getServedBy() {
        return servedBy;
    }

    public Instant getServedAt() {
        return servedAt;
    }

    public Long getVersion() {
        return version;
    }
}


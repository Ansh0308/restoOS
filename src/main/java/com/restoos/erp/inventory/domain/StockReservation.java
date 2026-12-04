package com.restoos.erp.inventory.domain;

import com.restoos.shared.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;

@Entity
@Table(name = "stock_reservations")
public class StockReservation extends BaseEntity {

    @Column(name = "inventory_item_id", nullable = false)
    private Long inventoryItemId;

    @Column(name = "order_id", nullable = false)
    private Long orderId;

    @Column(name = "order_item_id")
    private Long orderItemId;

    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal quantity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private StockReservationStatus status;

    @Version
    @Column(nullable = false)
    private Long version;

    protected StockReservation() {
    }

    public StockReservation(Long inventoryItemId, Long orderId, Long orderItemId, BigDecimal quantity) {
        this.inventoryItemId = inventoryItemId;
        this.orderId = orderId;
        this.orderItemId = orderItemId;
        this.quantity = quantity;
        this.status = StockReservationStatus.RESERVED;
    }

    public void markConsumed() {
        this.status = StockReservationStatus.CONSUMED;
    }

    public void markReleased() {
        this.status = StockReservationStatus.RELEASED;
    }

    public Long getInventoryItemId() {
        return inventoryItemId;
    }

    public Long getOrderId() {
        return orderId;
    }

    public Long getOrderItemId() {
        return orderItemId;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public StockReservationStatus getStatus() {
        return status;
    }

    public Long getVersion() {
        return version;
    }
}


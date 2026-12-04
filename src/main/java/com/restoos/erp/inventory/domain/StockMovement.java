package com.restoos.erp.inventory.domain;

import com.restoos.shared.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "stock_movements")
public class StockMovement extends BaseEntity {

    @Column(name = "inventory_item_id", nullable = false)
    private Long inventoryItemId;

    @Enumerated(EnumType.STRING)
    @Column(name = "movement_type", nullable = false, length = 32)
    private StockMovementType movementType;

    @Column(name = "quantity_delta", nullable = false, precision = 12, scale = 3)
    private BigDecimal quantityDelta;

    @Column(name = "reference_type", length = 40)
    private String referenceType;

    @Column(name = "reference_id")
    private Long referenceId;

    @Column(length = 255)
    private String note;

    @Column(name = "actor_staff_id")
    private Long actorStaffId;

    protected StockMovement() {
    }

    public StockMovement(
            Long inventoryItemId,
            StockMovementType movementType,
            BigDecimal quantityDelta,
            String referenceType,
            Long referenceId,
            String note,
            Long actorStaffId
    ) {
        this.inventoryItemId = inventoryItemId;
        this.movementType = movementType;
        this.quantityDelta = quantityDelta;
        this.referenceType = referenceType;
        this.referenceId = referenceId;
        this.note = note;
        this.actorStaffId = actorStaffId;
    }

    public Long getInventoryItemId() {
        return inventoryItemId;
    }

    public StockMovementType getMovementType() {
        return movementType;
    }

    public BigDecimal getQuantityDelta() {
        return quantityDelta;
    }

    public String getReferenceType() {
        return referenceType;
    }

    public Long getReferenceId() {
        return referenceId;
    }

    public String getNote() {
        return note;
    }

    public Long getActorStaffId() {
        return actorStaffId;
    }
}


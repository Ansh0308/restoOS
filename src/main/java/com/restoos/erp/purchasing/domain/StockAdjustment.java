package com.restoos.erp.purchasing.domain;

import com.restoos.shared.domain.BaseEntity;
import com.restoos.shared.domain.DomainException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.UUID;

/**
 * Immutable manual stock-count adjustment ledger entry (surplus, shrinkage, damage write-off) (FR-035).
 */
@Entity
@Table(name = "stock_adjustments")
public class StockAdjustment extends BaseEntity {

    @Column(name = "public_id", nullable = false, unique = true, updatable = false)
    private UUID publicId;

    @Column(name = "inventory_item_id", nullable = false)
    private Long inventoryItemId;

    @Column(name = "item_name_snapshot", nullable = false, length = 160)
    private String itemNameSnapshot;

    @Column(name = "unit_symbol_snapshot", nullable = false, length = 32)
    private String unitSymbolSnapshot;

    @Column(name = "quantity_delta", nullable = false, precision = 12, scale = 3)
    private BigDecimal quantityDelta;

    @Column(name = "estimated_unit_cost", nullable = false, precision = 12, scale = 2)
    private BigDecimal estimatedUnitCost;

    @Column(name = "estimated_cost_impact", nullable = false, precision = 12, scale = 2)
    private BigDecimal estimatedCostImpact;

    @Enumerated(EnumType.STRING)
    @Column(name = "adjustment_type", nullable = false, length = 40)
    private AdjustmentType adjustmentType;

    @Column(name = "reason", nullable = false, length = 500)
    private String reason;

    @Column(name = "adjusted_by_staff_id", nullable = false)
    private Long adjustedByStaffId;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    protected StockAdjustment() {
    }

    public static StockAdjustment record(
            Long inventoryItemId,
            String itemNameSnapshot,
            String unitSymbolSnapshot,
            BigDecimal quantityDelta,
            BigDecimal estimatedUnitCost,
            AdjustmentType adjustmentType,
            String reason,
            Long staffId,
            Instant now
    ) {
        if (inventoryItemId == null || itemNameSnapshot == null || itemNameSnapshot.isBlank()) {
            throw DomainException.badRequest("INVENTORY_ITEM_REQUIRED", "Valid inventory item is required.");
        }
        if (adjustmentType == null) {
            throw DomainException.badRequest("ADJUSTMENT_TYPE_REQUIRED", "Adjustment type is required.");
        }
        if (quantityDelta == null || quantityDelta.compareTo(BigDecimal.ZERO) == 0) {
            throw DomainException.badRequest("INVALID_ADJUSTMENT_DELTA", "Adjustment quantity delta must be non-zero.");
        }
        if (adjustmentType.requiresPositiveDelta() && quantityDelta.compareTo(BigDecimal.ZERO) < 0) {
            throw DomainException.badRequest("ADJUSTMENT_DIRECTION_MISMATCH",
                    adjustmentType + " requires a positive quantity delta.");
        }
        if (!adjustmentType.requiresPositiveDelta() && quantityDelta.compareTo(BigDecimal.ZERO) > 0) {
            throw DomainException.badRequest("ADJUSTMENT_DIRECTION_MISMATCH",
                    adjustmentType + " requires a negative quantity delta.");
        }
        if (reason == null || reason.isBlank()) {
            throw DomainException.badRequest("ADJUSTMENT_REASON_REQUIRED", "Mandatory adjustment reason is required.");
        }

        BigDecimal deltaScaled = quantityDelta.setScale(3, RoundingMode.HALF_UP);
        BigDecimal unitCostScaled = (estimatedUnitCost != null ? estimatedUnitCost : BigDecimal.ZERO)
                .setScale(2, RoundingMode.HALF_UP);

        StockAdjustment adj = new StockAdjustment();
        adj.publicId = UUID.randomUUID();
        adj.inventoryItemId = inventoryItemId;
        adj.itemNameSnapshot = itemNameSnapshot.trim();
        adj.unitSymbolSnapshot = unitSymbolSnapshot != null ? unitSymbolSnapshot.trim() : "unit";
        adj.quantityDelta = deltaScaled;
        adj.estimatedUnitCost = unitCostScaled;
        adj.estimatedCostImpact = deltaScaled.multiply(unitCostScaled).setScale(2, RoundingMode.HALF_UP);
        adj.adjustmentType = adjustmentType;
        adj.reason = reason.trim();
        adj.adjustedByStaffId = staffId;
        adj.occurredAt = now;
        return adj;
    }

    public UUID getPublicId() {
        return publicId;
    }

    public Long getInventoryItemId() {
        return inventoryItemId;
    }

    public String getItemNameSnapshot() {
        return itemNameSnapshot;
    }

    public String getUnitSymbolSnapshot() {
        return unitSymbolSnapshot;
    }

    public BigDecimal getQuantityDelta() {
        return quantityDelta;
    }

    public BigDecimal getEstimatedUnitCost() {
        return estimatedUnitCost;
    }

    public BigDecimal getEstimatedCostImpact() {
        return estimatedCostImpact;
    }

    public AdjustmentType getAdjustmentType() {
        return adjustmentType;
    }

    public String getReason() {
        return reason;
    }

    public Long getAdjustedByStaffId() {
        return adjustedByStaffId;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }
}

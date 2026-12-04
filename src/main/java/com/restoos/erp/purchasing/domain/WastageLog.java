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
 * Immutable kitchen wastage log capturing quantity and estimated cost loss (FR-035, BR-REP-01).
 */
@Entity
@Table(name = "wastage_logs")
public class WastageLog extends BaseEntity {

    @Column(name = "public_id", nullable = false, unique = true, updatable = false)
    private UUID publicId;

    @Column(name = "inventory_item_id", nullable = false)
    private Long inventoryItemId;

    @Column(name = "item_name_snapshot", nullable = false, length = 160)
    private String itemNameSnapshot;

    @Column(name = "unit_symbol_snapshot", nullable = false, length = 32)
    private String unitSymbolSnapshot;

    @Column(name = "quantity", nullable = false, precision = 12, scale = 3)
    private BigDecimal quantity;

    @Column(name = "estimated_unit_cost", nullable = false, precision = 12, scale = 2)
    private BigDecimal estimatedUnitCost;

    @Column(name = "estimated_cost_loss", nullable = false, precision = 12, scale = 2)
    private BigDecimal estimatedCostLoss;

    @Enumerated(EnumType.STRING)
    @Column(name = "reason_code", nullable = false, length = 40)
    private WastageReason reasonCode;

    @Column(name = "notes", nullable = false, length = 500)
    private String notes;

    @Column(name = "recorded_by_staff_id", nullable = false)
    private Long recordedByStaffId;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    protected WastageLog() {
    }

    public static WastageLog record(
            Long inventoryItemId,
            String itemNameSnapshot,
            String unitSymbolSnapshot,
            BigDecimal quantity,
            BigDecimal estimatedUnitCost,
            WastageReason reasonCode,
            String notes,
            Long staffId,
            Instant now
    ) {
        if (inventoryItemId == null || itemNameSnapshot == null || itemNameSnapshot.isBlank()) {
            throw DomainException.badRequest("INVENTORY_ITEM_REQUIRED", "Valid inventory item is required.");
        }
        if (quantity == null || quantity.compareTo(BigDecimal.ZERO) <= 0) {
            throw DomainException.badRequest("INVALID_WASTAGE_QTY", "Wastage quantity must be positive.");
        }
        if (reasonCode == null) {
            throw DomainException.badRequest("WASTAGE_REASON_REQUIRED", "Wastage reason is required.");
        }
        if (notes == null || notes.isBlank()) {
            throw DomainException.badRequest("WASTAGE_NOTES_REQUIRED", "Mandatory wastage notes are required.");
        }

        BigDecimal qtyScaled = quantity.setScale(3, RoundingMode.HALF_UP);
        BigDecimal unitCostScaled = (estimatedUnitCost != null ? estimatedUnitCost : BigDecimal.ZERO)
                .setScale(2, RoundingMode.HALF_UP);
        if (unitCostScaled.compareTo(BigDecimal.ZERO) < 0) {
            throw DomainException.badRequest("INVALID_UNIT_COST", "Estimated unit cost cannot be negative.");
        }

        WastageLog log = new WastageLog();
        log.publicId = UUID.randomUUID();
        log.inventoryItemId = inventoryItemId;
        log.itemNameSnapshot = itemNameSnapshot.trim();
        log.unitSymbolSnapshot = unitSymbolSnapshot != null ? unitSymbolSnapshot.trim() : "unit";
        log.quantity = qtyScaled;
        log.estimatedUnitCost = unitCostScaled;
        log.estimatedCostLoss = qtyScaled.multiply(unitCostScaled).setScale(2, RoundingMode.HALF_UP);
        log.reasonCode = reasonCode;
        log.notes = notes.trim();
        log.recordedByStaffId = staffId;
        log.occurredAt = now;
        return log;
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

    public BigDecimal getQuantity() {
        return quantity;
    }

    public BigDecimal getEstimatedUnitCost() {
        return estimatedUnitCost;
    }

    public BigDecimal getEstimatedCostLoss() {
        return estimatedCostLoss;
    }

    public WastageReason getReasonCode() {
        return reasonCode;
    }

    public String getNotes() {
        return notes;
    }

    public Long getRecordedByStaffId() {
        return recordedByStaffId;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }
}

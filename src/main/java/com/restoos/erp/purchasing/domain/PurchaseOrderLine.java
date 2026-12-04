package com.restoos.erp.purchasing.domain;

import com.restoos.shared.domain.BaseEntity;
import com.restoos.shared.domain.DomainException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Line item within a PurchaseOrder capturing ingredient snapshot, ordered qty, received qty, and unit cost.
 */
@Entity
@Table(name = "purchase_order_lines")
public class PurchaseOrderLine extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "purchase_order_id", nullable = false)
    private PurchaseOrder purchaseOrder;

    @Column(name = "inventory_item_id", nullable = false)
    private Long inventoryItemId;

    @Column(name = "item_name_snapshot", nullable = false, length = 160)
    private String itemNameSnapshot;

    @Column(name = "unit_symbol_snapshot", nullable = false, length = 32)
    private String unitSymbolSnapshot;

    @Column(name = "ordered_qty", nullable = false, precision = 12, scale = 3)
    private BigDecimal orderedQty;

    @Column(name = "received_qty", nullable = false, precision = 12, scale = 3)
    private BigDecimal receivedQty = BigDecimal.ZERO.setScale(3, RoundingMode.HALF_UP);

    @Column(name = "unit_cost", nullable = false, precision = 12, scale = 2)
    private BigDecimal unitCost;

    @Column(name = "line_total", nullable = false, precision = 12, scale = 2)
    private BigDecimal lineTotal;

    @Version
    @Column(name = "version", nullable = false)
    private Long version = 0L;

    protected PurchaseOrderLine() {
    }

    static PurchaseOrderLine create(
            PurchaseOrder po,
            Long inventoryItemId,
            String itemNameSnapshot,
            String unitSymbolSnapshot,
            BigDecimal orderedQty,
            BigDecimal unitCost
    ) {
        if (inventoryItemId == null || itemNameSnapshot == null || itemNameSnapshot.isBlank()) {
            throw DomainException.badRequest("INVENTORY_ITEM_REQUIRED", "Valid inventory item is required for PO line.");
        }
        if (orderedQty == null || orderedQty.compareTo(BigDecimal.ZERO) <= 0) {
            throw DomainException.badRequest("INVALID_ORDERED_QTY", "Ordered quantity must be greater than zero.");
        }
        if (unitCost == null || unitCost.compareTo(BigDecimal.ZERO) < 0) {
            throw DomainException.badRequest("INVALID_UNIT_COST", "Unit cost must be non-negative.");
        }
        PurchaseOrderLine line = new PurchaseOrderLine();
        line.purchaseOrder = po;
        line.inventoryItemId = inventoryItemId;
        line.itemNameSnapshot = itemNameSnapshot.trim();
        line.unitSymbolSnapshot = unitSymbolSnapshot != null ? unitSymbolSnapshot.trim() : "unit";
        line.orderedQty = orderedQty.setScale(3, RoundingMode.HALF_UP);
        line.receivedQty = BigDecimal.ZERO.setScale(3, RoundingMode.HALF_UP);
        line.unitCost = unitCost.setScale(2, RoundingMode.HALF_UP);
        line.lineTotal = line.orderedQty.multiply(line.unitCost).setScale(2, RoundingMode.HALF_UP);
        return line;
    }

    void recordReceipt(BigDecimal qtyReceivedNow) {
        if (qtyReceivedNow == null || qtyReceivedNow.compareTo(BigDecimal.ZERO) <= 0) {
            throw DomainException.badRequest("INVALID_RECEIPT_QTY", "Received quantity must be positive.");
        }
        BigDecimal normalized = qtyReceivedNow.setScale(3, RoundingMode.HALF_UP);
        BigDecimal updated = this.receivedQty.add(normalized);
        if (updated.compareTo(this.orderedQty) > 0) {
            throw DomainException.conflict("OVER_RECEIPT_NOT_ALLOWED",
                    "Cannot receive " + normalized + " of '" + itemNameSnapshot + "': remaining ordered quantity is "
                            + getRemainingQty());
        }
        this.receivedQty = updated;
    }

    public BigDecimal getRemainingQty() {
        return orderedQty.subtract(receivedQty).setScale(3, RoundingMode.HALF_UP);
    }

    public boolean isFullyReceived() {
        return receivedQty.compareTo(orderedQty) >= 0;
    }

    public PurchaseOrder getPurchaseOrder() {
        return purchaseOrder;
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

    public BigDecimal getOrderedQty() {
        return orderedQty;
    }

    public BigDecimal getReceivedQty() {
        return receivedQty;
    }

    public BigDecimal getUnitCost() {
        return unitCost;
    }

    public BigDecimal getLineTotal() {
        return lineTotal;
    }

    public Long getVersion() {
        return version;
    }
}

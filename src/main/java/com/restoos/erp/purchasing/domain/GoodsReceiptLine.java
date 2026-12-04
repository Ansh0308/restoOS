package com.restoos.erp.purchasing.domain;

import com.restoos.shared.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Line detail inside a GoodsReceipt Note (FR-034).
 */
@Entity
@Table(name = "goods_receipt_lines")
public class GoodsReceiptLine extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "goods_receipt_id", nullable = false)
    private GoodsReceipt goodsReceipt;

    @Column(name = "purchase_order_line_id", nullable = false)
    private Long purchaseOrderLineId;

    @Column(name = "inventory_item_id", nullable = false)
    private Long inventoryItemId;

    @Column(name = "item_name_snapshot", nullable = false, length = 160)
    private String itemNameSnapshot;

    @Column(name = "unit_symbol_snapshot", nullable = false, length = 32)
    private String unitSymbolSnapshot;

    @Column(name = "received_qty", nullable = false, precision = 12, scale = 3)
    private BigDecimal receivedQty;

    @Column(name = "unit_cost", nullable = false, precision = 12, scale = 2)
    private BigDecimal unitCost;

    @Column(name = "line_cost", nullable = false, precision = 12, scale = 2)
    private BigDecimal lineCost;

    protected GoodsReceiptLine() {
    }

    static GoodsReceiptLine create(
            GoodsReceipt receipt,
            PurchaseOrderLine poLine,
            BigDecimal receivedQty,
            BigDecimal actualUnitCost
    ) {
        GoodsReceiptLine line = new GoodsReceiptLine();
        line.goodsReceipt = receipt;
        line.purchaseOrderLineId = poLine.getId();
        line.inventoryItemId = poLine.getInventoryItemId();
        line.itemNameSnapshot = poLine.getItemNameSnapshot();
        line.unitSymbolSnapshot = poLine.getUnitSymbolSnapshot();
        line.receivedQty = receivedQty.setScale(3, RoundingMode.HALF_UP);
        BigDecimal effectiveCost = actualUnitCost != null ? actualUnitCost : poLine.getUnitCost();
        line.unitCost = effectiveCost.setScale(2, RoundingMode.HALF_UP);
        line.lineCost = line.receivedQty.multiply(line.unitCost).setScale(2, RoundingMode.HALF_UP);
        return line;
    }

    public GoodsReceipt getGoodsReceipt() {
        return goodsReceipt;
    }

    public Long getPurchaseOrderLineId() {
        return purchaseOrderLineId;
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

    public BigDecimal getReceivedQty() {
        return receivedQty;
    }

    public BigDecimal getUnitCost() {
        return unitCost;
    }

    public BigDecimal getLineCost() {
        return lineCost;
    }
}

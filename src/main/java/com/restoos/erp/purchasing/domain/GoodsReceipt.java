package com.restoos.erp.purchasing.domain;

import com.restoos.shared.domain.BaseEntity;
import com.restoos.shared.domain.DomainException;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Immutable Goods Receipt Note (GRN) capturing actual delivered stock quantities and costs (FR-034).
 */
@Entity
@Table(name = "goods_receipts")
public class GoodsReceipt extends BaseEntity {

    @Column(name = "public_id", nullable = false, unique = true, updatable = false)
    private UUID publicId;

    @Column(name = "grn_number", nullable = false, unique = true, length = 32)
    private String grnNumber;

    @Column(name = "purchase_order_id", nullable = false)
    private Long purchaseOrderId;

    @Column(name = "vendor_id", nullable = false)
    private Long vendorId;

    @Column(name = "invoice_reference", length = 80)
    private String invoiceReference;

    @Column(name = "total_received_cost", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalReceivedCost = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

    @Column(name = "received_by_staff_id", nullable = false)
    private Long receivedByStaffId;

    @Column(name = "received_at", nullable = false)
    private Instant receivedAt;

    @Column(name = "notes", length = 500)
    private String notes;

    @OneToMany(mappedBy = "goodsReceipt", cascade = CascadeType.ALL)
    private List<GoodsReceiptLine> lines = new ArrayList<>();

    protected GoodsReceipt() {
    }

    public static GoodsReceipt create(
            String grnNumber,
            Long purchaseOrderId,
            Long vendorId,
            String invoiceReference,
            Long receivedByStaffId,
            String notes,
            Instant now
    ) {
        if (purchaseOrderId == null || vendorId == null || receivedByStaffId == null) {
            throw DomainException.badRequest("INVALID_GRN_CONTEXT", "PO, vendor, and staff receiver are required.");
        }
        GoodsReceipt grn = new GoodsReceipt();
        grn.publicId = UUID.randomUUID();
        grn.grnNumber = grnNumber;
        grn.purchaseOrderId = purchaseOrderId;
        grn.vendorId = vendorId;
        grn.invoiceReference = invoiceReference != null && !invoiceReference.isBlank() ? invoiceReference.trim() : null;
        grn.receivedByStaffId = receivedByStaffId;
        grn.receivedAt = now;
        grn.notes = notes != null && !notes.isBlank() ? notes.trim() : null;
        grn.totalReceivedCost = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        return grn;
    }

    public void addLine(
            PurchaseOrderLine poLine,
            BigDecimal receivedQty,
            BigDecimal actualUnitCost
    ) {
        GoodsReceiptLine line = GoodsReceiptLine.create(this, poLine, receivedQty, actualUnitCost);
        this.lines.add(line);
        this.totalReceivedCost = this.totalReceivedCost.add(line.getLineCost()).setScale(2, RoundingMode.HALF_UP);
    }

    public UUID getPublicId() {
        return publicId;
    }

    public String getGrnNumber() {
        return grnNumber;
    }

    public Long getPurchaseOrderId() {
        return purchaseOrderId;
    }

    public Long getVendorId() {
        return vendorId;
    }

    public String getInvoiceReference() {
        return invoiceReference;
    }

    public BigDecimal getTotalReceivedCost() {
        return totalReceivedCost;
    }

    public Long getReceivedByStaffId() {
        return receivedByStaffId;
    }

    public Instant getReceivedAt() {
        return receivedAt;
    }

    public String getNotes() {
        return notes;
    }

    public List<GoodsReceiptLine> getLines() {
        return lines;
    }
}

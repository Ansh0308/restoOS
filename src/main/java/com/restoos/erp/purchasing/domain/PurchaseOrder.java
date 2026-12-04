package com.restoos.erp.purchasing.domain;

import com.restoos.shared.domain.BaseEntity;
import com.restoos.shared.domain.DomainException;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Purchase Order aggregate enforcing lifecycle (DRAFT -> ORDERED -> PARTIALLY_RECEIVED -> RECEIVED / CANCELLED),
 * over-receipt protection, and BigDecimal cost totals (FR-034).
 */
@Entity
@Table(name = "purchase_orders")
public class PurchaseOrder extends BaseEntity {

    @Column(name = "public_id", nullable = false, unique = true, updatable = false)
    private UUID publicId;

    @Column(name = "po_number", nullable = false, unique = true, length = 32)
    private String poNumber;

    @Column(name = "vendor_id", nullable = false)
    private Long vendorId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 25)
    private PurchaseOrderStatus status = PurchaseOrderStatus.DRAFT;

    @Column(name = "expected_delivery_date")
    private LocalDate expectedDeliveryDate;

    @Column(name = "notes", length = 500)
    private String notes;

    @Column(name = "total_estimated_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalEstimatedAmount = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

    @Column(name = "ordered_by_staff_id")
    private Long orderedByStaffId;

    @Column(name = "ordered_at")
    private Instant orderedAt;

    @Column(name = "cancelled_by_staff_id")
    private Long cancelledByStaffId;

    @Column(name = "cancelled_at")
    private Instant cancelledAt;

    @Column(name = "cancel_reason", length = 255)
    private String cancelReason;

    @Version
    @Column(name = "version", nullable = false)
    private Long version = 0L;

    @OneToMany(mappedBy = "purchaseOrder", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<PurchaseOrderLine> lines = new ArrayList<>();

    protected PurchaseOrder() {
    }

    public static PurchaseOrder createDraft(
            String poNumber,
            Long vendorId,
            LocalDate expectedDeliveryDate,
            String notes
    ) {
        if (vendorId == null) {
            throw DomainException.badRequest("VENDOR_REQUIRED", "Vendor is required for a purchase order.");
        }
        PurchaseOrder po = new PurchaseOrder();
        po.publicId = UUID.randomUUID();
        po.poNumber = poNumber;
        po.vendorId = vendorId;
        po.status = PurchaseOrderStatus.DRAFT;
        po.expectedDeliveryDate = expectedDeliveryDate;
        po.notes = notes != null && !notes.isBlank() ? notes.trim() : null;
        po.totalEstimatedAmount = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        return po;
    }

    public PurchaseOrderLine addLine(
            Long inventoryItemId,
            String itemNameSnapshot,
            String unitSymbolSnapshot,
            BigDecimal orderedQty,
            BigDecimal unitCost
    ) {
        if (this.status != PurchaseOrderStatus.DRAFT) {
            throw DomainException.conflict("PO_NOT_EDITABLE",
                    "Lines can only be added while purchase order " + poNumber + " is DRAFT.");
        }
        PurchaseOrderLine line = PurchaseOrderLine.create(
                this, inventoryItemId, itemNameSnapshot, unitSymbolSnapshot, orderedQty, unitCost);
        this.lines.add(line);
        recomputeTotal();
        return line;
    }

    public void placeOrder(Long staffId, Instant now) {
        if (this.status != PurchaseOrderStatus.DRAFT) {
            throw DomainException.conflict("INVALID_PO_TRANSITION",
                    "Purchase order " + poNumber + " cannot be placed from state " + status);
        }
        if (this.lines.isEmpty()) {
            throw DomainException.badRequest("PO_EMPTY_LINES",
                    "Purchase order must contain at least one line item before submitting.");
        }
        this.status = PurchaseOrderStatus.ORDERED;
        this.orderedByStaffId = staffId;
        this.orderedAt = now;
    }

    public void applyGoodsReceipt(Map<Long, BigDecimal> lineIdToReceivedQty) {
        if (!this.status.isReceivable()) {
            throw DomainException.conflict("PO_NOT_RECEIVABLE",
                    "Purchase order " + poNumber + " cannot receive goods in state " + status);
        }
        if (lineIdToReceivedQty == null || lineIdToReceivedQty.isEmpty()) {
            throw DomainException.badRequest("NO_RECEIPT_LINES", "At least one received quantity is required.");
        }

        for (Map.Entry<Long, BigDecimal> entry : lineIdToReceivedQty.entrySet()) {
            PurchaseOrderLine line = lines.stream()
                    .filter(l -> l.getId().equals(entry.getKey()))
                    .findFirst()
                    .orElseThrow(() -> DomainException.notFound("PO_LINE_NOT_FOUND",
                            "PurchaseOrderLine " + entry.getKey() + " does not belong to " + poNumber));
            line.recordReceipt(entry.getValue());
        }

        boolean allReceived = lines.stream().allMatch(PurchaseOrderLine::isFullyReceived);
        this.status = allReceived ? PurchaseOrderStatus.RECEIVED : PurchaseOrderStatus.PARTIALLY_RECEIVED;
    }

    public void cancel(Long staffId, String reason, Instant now) {
        if (this.status != PurchaseOrderStatus.DRAFT && this.status != PurchaseOrderStatus.ORDERED) {
            throw DomainException.conflict("PO_CANNOT_CANCEL",
                    "Purchase order " + poNumber + " cannot be cancelled in state " + status);
        }
        boolean anyReceived = lines.stream().anyMatch(l -> l.getReceivedQty().compareTo(BigDecimal.ZERO) > 0);
        if (anyReceived) {
            throw DomainException.conflict("PO_ALREADY_PARTIALLY_RECEIVED",
                    "Cannot cancel a purchase order after goods have already been received.");
        }
        if (reason == null || reason.isBlank()) {
            throw DomainException.badRequest("CANCEL_REASON_REQUIRED", "Cancellation reason is mandatory.");
        }
        this.status = PurchaseOrderStatus.CANCELLED;
        this.cancelledByStaffId = staffId;
        this.cancelReason = reason.trim();
        this.cancelledAt = now;
    }

    private void recomputeTotal() {
        this.totalEstimatedAmount = lines.stream()
                .map(PurchaseOrderLine::getLineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    public UUID getPublicId() {
        return publicId;
    }

    public String getPoNumber() {
        return poNumber;
    }

    public Long getVendorId() {
        return vendorId;
    }

    public PurchaseOrderStatus getStatus() {
        return status;
    }

    public LocalDate getExpectedDeliveryDate() {
        return expectedDeliveryDate;
    }

    public String getNotes() {
        return notes;
    }

    public BigDecimal getTotalEstimatedAmount() {
        return totalEstimatedAmount;
    }

    public Long getOrderedByStaffId() {
        return orderedByStaffId;
    }

    public Instant getOrderedAt() {
        return orderedAt;
    }

    public Long getCancelledByStaffId() {
        return cancelledByStaffId;
    }

    public Instant getCancelledAt() {
        return cancelledAt;
    }

    public String getCancelReason() {
        return cancelReason;
    }

    public Long getVersion() {
        return version;
    }

    public List<PurchaseOrderLine> getLines() {
        return lines;
    }
}

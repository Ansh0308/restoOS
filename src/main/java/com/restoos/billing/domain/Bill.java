package com.restoos.billing.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Combined table-session bill aggregate with bill_version concurrency/payment guard (ADR-009).
 */
@Entity
@Table(name = "bills")
public class Bill {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "public_id", nullable = false, unique = true, updatable = false)
    private UUID publicId;

    @Column(name = "table_session_id", nullable = false, unique = true)
    private Long tableSessionId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 25)
    private BillStatus status = BillStatus.UNPAID;

    @Column(name = "subtotal", nullable = false, precision = 12, scale = 2)
    private BigDecimal subtotal = scale(BigDecimal.ZERO);

    @Column(name = "discount_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal discountAmount = scale(BigDecimal.ZERO);

    @Column(name = "service_charge", nullable = false, precision = 12, scale = 2)
    private BigDecimal serviceCharge = scale(BigDecimal.ZERO);

    @Column(name = "tax_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal taxAmount = scale(BigDecimal.ZERO);

    @Column(name = "rounding_adjustment", nullable = false, precision = 12, scale = 2)
    private BigDecimal roundingAdjustment = scale(BigDecimal.ZERO);

    @Column(name = "total_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalAmount = scale(BigDecimal.ZERO);

    @Column(name = "bill_version", nullable = false)
    private long billVersion = 1L;

    @Column(name = "paid_at")
    private Instant paidAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @OneToMany(mappedBy = "bill", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<BillLine> lines = new ArrayList<>();

    protected Bill() {
    }

    public Bill(Long tableSessionId) {
        this.publicId = UUID.randomUUID();
        this.tableSessionId = tableSessionId;
        this.status = BillStatus.UNPAID;
        this.billVersion = 1L;
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        if (this.publicId == null) {
            this.publicId = UUID.randomUUID();
        }
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public void applyCalculation(
            BigDecimal subtotal,
            BigDecimal discountAmount,
            BigDecimal serviceCharge,
            BigDecimal taxAmount,
            BigDecimal roundingAdjustment,
            BigDecimal totalAmount,
            BillStatus newStatus,
            List<BillLine> newLines
    ) {
        BigDecimal nextSubtotal = scale(subtotal);
        BigDecimal nextDiscount = scale(discountAmount);
        BigDecimal nextService = scale(serviceCharge);
        BigDecimal nextTax = scale(taxAmount);
        BigDecimal nextRounding = scale(roundingAdjustment);
        BigDecimal nextTotal = scale(totalAmount);

        boolean changed = this.id == null
                || this.subtotal.compareTo(nextSubtotal) != 0
                || this.discountAmount.compareTo(nextDiscount) != 0
                || this.serviceCharge.compareTo(nextService) != 0
                || this.taxAmount.compareTo(nextTax) != 0
                || this.roundingAdjustment.compareTo(nextRounding) != 0
                || this.totalAmount.compareTo(nextTotal) != 0
                || this.status != newStatus
                || this.lines.size() != newLines.size();

        this.subtotal = nextSubtotal;
        this.discountAmount = nextDiscount;
        this.serviceCharge = nextService;
        this.taxAmount = nextTax;
        this.roundingAdjustment = nextRounding;
        this.totalAmount = nextTotal;
        this.status = newStatus;
        if (changed && this.id != null) {
            this.billVersion = this.billVersion + 1L;
        }

        this.lines.clear();
        for (BillLine line : newLines) {
            line.attachTo(this);
            this.lines.add(line);
        }
    }

    public void markPaymentPending() {
        if (this.status == BillStatus.UNPAID) {
            this.status = BillStatus.PAYMENT_PENDING;
        }
    }

    public void markPaid(Instant paidAt) {
        this.status = BillStatus.PAID;
        this.paidAt = paidAt;
    }

    public void markRefunded(boolean fullRefund) {
        this.status = fullRefund ? BillStatus.REFUNDED : BillStatus.PARTIALLY_REFUNDED;
    }

    private static BigDecimal scale(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    public Long getId() {
        return id;
    }

    public UUID getPublicId() {
        return publicId;
    }

    public Long getTableSessionId() {
        return tableSessionId;
    }

    public BillStatus getStatus() {
        return status;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }

    public BigDecimal getDiscountAmount() {
        return discountAmount;
    }

    public BigDecimal getServiceCharge() {
        return serviceCharge;
    }

    public BigDecimal getTaxAmount() {
        return taxAmount;
    }

    public BigDecimal getRoundingAdjustment() {
        return roundingAdjustment;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public long getBillVersion() {
        return billVersion;
    }

    public Instant getPaidAt() {
        return paidAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public List<BillLine> getLines() {
        return lines;
    }
}


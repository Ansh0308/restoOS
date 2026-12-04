package com.restoos.payment.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.UUID;

/**
 * Payment attempt record with bill_version_at_creation guard (ADR-009) and @Version concurrency lock.
 */
@Entity
@Table(name = "payment_attempts")
public class PaymentAttempt {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "public_id", nullable = false, unique = true, updatable = false)
    private UUID publicId;

    @Column(name = "bill_id", nullable = false)
    private Long billId;

    @Column(name = "bill_version_at_creation", nullable = false)
    private long billVersionAtCreation;

    @Enumerated(EnumType.STRING)
    @Column(name = "method", nullable = false, length = 20)
    private PaymentMethod method;

    @Column(name = "provider", nullable = false, length = 20)
    private String provider;

    @Column(name = "gateway_order_id", length = 80)
    private String gatewayOrderId;

    @Column(name = "gateway_payment_id", length = 80)
    private String gatewayPaymentId;

    @Column(name = "amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(name = "currency", nullable = false, length = 3)
    private String currency = "INR";

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 40)
    private PaymentAttemptStatus status;

    @Column(name = "failure_reason", length = 255)
    private String failureReason;

    @Column(name = "recorded_by")
    private Long recordedBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "verified_at")
    private Instant verifiedAt;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    protected PaymentAttempt() {
    }

    public static PaymentAttempt initiatedOnline(
            Long billId,
            long billVersionAtCreation,
            String provider,
            String gatewayOrderId,
            BigDecimal amount,
            String currency
    ) {
        PaymentAttempt attempt = new PaymentAttempt();
        attempt.publicId = UUID.randomUUID();
        attempt.billId = billId;
        attempt.billVersionAtCreation = billVersionAtCreation;
        attempt.method = PaymentMethod.RAZORPAY;
        attempt.provider = provider;
        attempt.gatewayOrderId = gatewayOrderId;
        attempt.amount = amount.setScale(2, RoundingMode.HALF_UP);
        attempt.currency = currency;
        attempt.status = PaymentAttemptStatus.PENDING;
        return attempt;
    }

    public static PaymentAttempt manualCash(
            Long billId,
            long billVersionAtCreation,
            BigDecimal amount,
            String currency,
            Long staffId,
            Instant verifiedAt
    ) {
        PaymentAttempt attempt = new PaymentAttempt();
        attempt.publicId = UUID.randomUUID();
        attempt.billId = billId;
        attempt.billVersionAtCreation = billVersionAtCreation;
        attempt.method = PaymentMethod.CASH;
        attempt.provider = "MANUAL";
        attempt.amount = amount.setScale(2, RoundingMode.HALF_UP);
        attempt.currency = currency;
        attempt.status = PaymentAttemptStatus.SUCCESSFUL;
        attempt.recordedBy = staffId;
        attempt.verifiedAt = verifiedAt;
        return attempt;
    }

    @PrePersist
    void onCreate() {
        if (this.publicId == null) {
            this.publicId = UUID.randomUUID();
        }
        if (this.createdAt == null) {
            this.createdAt = Instant.now();
        }
    }

    public void markSuccessful(String gatewayPaymentId, Instant verifiedAt) {
        this.gatewayPaymentId = gatewayPaymentId;
        this.status = PaymentAttemptStatus.SUCCESSFUL;
        this.verifiedAt = verifiedAt;
    }

    public void markFailed(String gatewayPaymentId, String reason) {
        this.gatewayPaymentId = gatewayPaymentId;
        this.status = PaymentAttemptStatus.FAILED;
        this.failureReason = reason;
    }

    public void markConflictReconciliation(String gatewayPaymentId, String reason) {
        this.gatewayPaymentId = gatewayPaymentId;
        this.status = PaymentAttemptStatus.CONFLICT_RECONCILIATION_REQUIRED;
        this.failureReason = reason;
    }

    public Long getId() {
        return id;
    }

    public UUID getPublicId() {
        return publicId;
    }

    public Long getBillId() {
        return billId;
    }

    public long getBillVersionAtCreation() {
        return billVersionAtCreation;
    }

    public PaymentMethod getMethod() {
        return method;
    }

    public String getProvider() {
        return provider;
    }

    public String getGatewayOrderId() {
        return gatewayOrderId;
    }

    public String getGatewayPaymentId() {
        return gatewayPaymentId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getCurrency() {
        return currency;
    }

    public PaymentAttemptStatus getStatus() {
        return status;
    }

    public String getFailureReason() {
        return failureReason;
    }

    public Long getRecordedBy() {
        return recordedBy;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getVerifiedAt() {
        return verifiedAt;
    }
}


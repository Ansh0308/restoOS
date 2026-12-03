package com.restoos.kitchen.domain;

import com.restoos.shared.domain.BaseEntity;
import com.restoos.shared.domain.DomainException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.util.UUID;

/**
 * Kitchen preparation issue tracked separately from OrderStatus (Q-P2-03, ADR-005).
 * An OPEN issue blocks marking the affected OrderItem (or Order) READY until resolved or cancelled.
 */
@Entity
@Table(name = "preparation_issues")
public class PreparationIssue extends BaseEntity {

    @Column(name = "public_id", nullable = false, unique = true, updatable = false)
    private UUID publicId;

    @Column(name = "order_id", nullable = false)
    private Long orderId;

    @Column(name = "order_item_id")
    private Long orderItemId;

    @Enumerated(EnumType.STRING)
    @Column(name = "issue_type", nullable = false, length = 40)
    private PreparationIssueType issueType;

    @Column(name = "reason", nullable = false, columnDefinition = "TEXT")
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private PreparationIssueStatus status = PreparationIssueStatus.OPEN;

    @Column(name = "reported_by", nullable = false)
    private Long reportedBy;

    @Column(name = "resolved_by")
    private Long resolvedBy;

    @Column(name = "resolution_note", columnDefinition = "TEXT")
    private String resolutionNote;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    @Version
    @Column(name = "version", nullable = false)
    private Long version = 0L;

    protected PreparationIssue() {
    }

    public static PreparationIssue report(
            Long orderId,
            Long orderItemId,
            PreparationIssueType issueType,
            String reason,
            Long reportedBy
    ) {
        if (orderId == null) {
            throw DomainException.badRequest("ORDER_ID_REQUIRED", "Order ID is required when reporting an issue.");
        }
        if (issueType == null) {
            throw DomainException.badRequest("ISSUE_TYPE_REQUIRED", "Preparation issue type is required.");
        }
        if (reason == null || reason.isBlank()) {
            throw DomainException.badRequest("ISSUE_REASON_REQUIRED", "A clear reason is required for a preparation issue.");
        }
        if (reportedBy == null) {
            throw DomainException.badRequest("STAFF_ID_REQUIRED", "Reporting staff identity is required.");
        }
        PreparationIssue issue = new PreparationIssue();
        issue.publicId = UUID.randomUUID();
        issue.orderId = orderId;
        issue.orderItemId = orderItemId;
        issue.issueType = issueType;
        issue.reason = reason.trim();
        issue.status = PreparationIssueStatus.OPEN;
        issue.reportedBy = reportedBy;
        return issue;
    }

    public void resolve(Long staffId, String note, Instant now) {
        if (this.status != PreparationIssueStatus.OPEN) {
            throw DomainException.conflict("PREP_ISSUE_NOT_OPEN",
                    "Preparation issue #" + getId() + " is already " + status);
        }
        this.status = PreparationIssueStatus.RESOLVED;
        this.resolvedBy = staffId;
        this.resolutionNote = note != null && !note.isBlank() ? note.trim() : "Resolved by staff";
        this.resolvedAt = now;
    }

    public void cancel(Long staffId, String note, Instant now) {
        if (this.status != PreparationIssueStatus.OPEN) {
            throw DomainException.conflict("PREP_ISSUE_NOT_OPEN",
                    "Preparation issue #" + getId() + " is already " + status);
        }
        this.status = PreparationIssueStatus.CANCELLED;
        this.resolvedBy = staffId;
        this.resolutionNote = note != null && !note.isBlank() ? note.trim() : "Cancelled";
        this.resolvedAt = now;
    }

    public boolean blocksItem(Long targetOrderItemId) {
        if (!status.isBlocking()) {
            return false;
        }
        return orderItemId == null || orderItemId.equals(targetOrderItemId);
    }

    public UUID getPublicId() {
        return publicId;
    }

    public Long getOrderId() {
        return orderId;
    }

    public Long getOrderItemId() {
        return orderItemId;
    }

    public PreparationIssueType getIssueType() {
        return issueType;
    }

    public String getReason() {
        return reason;
    }

    public PreparationIssueStatus getStatus() {
        return status;
    }

    public Long getReportedBy() {
        return reportedBy;
    }

    public Long getResolvedBy() {
        return resolvedBy;
    }

    public String getResolutionNote() {
        return resolutionNote;
    }

    public Instant getResolvedAt() {
        return resolvedAt;
    }

    public Long getVersion() {
        return version;
    }
}

package com.restoos.service.domain;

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
 * Customer-initiated waiter call or assistance request linked to an active TableSession (FR-014, FR-015).
 */
@Entity
@Table(name = "service_requests")
public class ServiceRequest extends BaseEntity {

    @Column(name = "public_id", nullable = false, unique = true, updatable = false)
    private UUID publicId;

    @Column(name = "table_session_id", nullable = false)
    private Long tableSessionId;

    @Column(name = "dining_table_id", nullable = false)
    private Long diningTableId;

    @Column(name = "table_code", nullable = false, length = 32)
    private String tableCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "request_type", nullable = false, length = 30)
    private ServiceRequestType requestType;

    @Column(name = "note", length = 255)
    private String note;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private ServiceRequestStatus status = ServiceRequestStatus.PENDING;

    @Column(name = "acknowledged_by")
    private Long acknowledgedBy;

    @Column(name = "acknowledged_at")
    private Instant acknowledgedAt;

    @Column(name = "resolved_by")
    private Long resolvedBy;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    @Version
    @Column(name = "version", nullable = false)
    private Long version = 0L;

    protected ServiceRequest() {
    }

    public static ServiceRequest create(
            Long tableSessionId,
            Long diningTableId,
            String tableCode,
            ServiceRequestType requestType,
            String note
    ) {
        if (tableSessionId == null || diningTableId == null || tableCode == null || tableCode.isBlank()) {
            throw DomainException.badRequest("INVALID_SESSION_CONTEXT", "Valid table session context is required");
        }
        if (requestType == null) {
            throw DomainException.badRequest("INVALID_REQUEST_TYPE", "Service request type is required");
        }
        ServiceRequest request = new ServiceRequest();
        request.publicId = UUID.randomUUID();
        request.tableSessionId = tableSessionId;
        request.diningTableId = diningTableId;
        request.tableCode = tableCode.trim();
        request.requestType = requestType;
        request.note = note != null && !note.isBlank() ? note.trim() : null;
        request.status = ServiceRequestStatus.PENDING;
        return request;
    }

    public void acknowledge(Long waiterId, Instant now) {
        if (this.status != ServiceRequestStatus.PENDING) {
            throw DomainException.conflict("INVALID_SERVICE_REQUEST_TRANSITION",
                    "Service request can only be acknowledged when PENDING");
        }
        this.status = ServiceRequestStatus.ACKNOWLEDGED;
        this.acknowledgedBy = waiterId;
        this.acknowledgedAt = now;
    }

    public void resolve(Long waiterId, Instant now) {
        if (this.status == ServiceRequestStatus.RESOLVED) {
            throw DomainException.conflict("SERVICE_REQUEST_ALREADY_RESOLVED",
                    "Service request has already been resolved");
        }
        if (this.acknowledgedBy == null) {
            this.acknowledgedBy = waiterId;
            this.acknowledgedAt = now;
        }
        this.status = ServiceRequestStatus.RESOLVED;
        this.resolvedBy = waiterId;
        this.resolvedAt = now;
    }

    public UUID getPublicId() {
        return publicId;
    }

    public Long getTableSessionId() {
        return tableSessionId;
    }

    public Long getDiningTableId() {
        return diningTableId;
    }

    public String getTableCode() {
        return tableCode;
    }

    public ServiceRequestType getRequestType() {
        return requestType;
    }

    public String getNote() {
        return note;
    }

    public ServiceRequestStatus getStatus() {
        return status;
    }

    public Long getAcknowledgedBy() {
        return acknowledgedBy;
    }

    public Instant getAcknowledgedAt() {
        return acknowledgedAt;
    }

    public Long getResolvedBy() {
        return resolvedBy;
    }

    public Instant getResolvedAt() {
        return resolvedAt;
    }

    public Long getVersion() {
        return version;
    }
}

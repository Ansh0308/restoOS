package com.restoos.dining.domain;

import com.restoos.shared.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * Single authorised customer browser session bound to a TableSession (enforced by uq_session_one_active_customer).
 */
@Entity
@Table(name = "customer_sessions")
public class CustomerSession extends BaseEntity {

    @Column(name = "public_id", nullable = false, unique = true)
    private UUID publicId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "table_session_id", nullable = false)
    private TableSession tableSession;

    @Column(name = "session_token_hash", nullable = false, unique = true, length = 64)
    private String sessionTokenHash;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private CustomerSessionStatus status;

    @Column(name = "joined_at", nullable = false)
    private Instant joinedAt;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    @Column(name = "revoked_by_staff_id")
    private Long revokedByStaffId;

    @Column(name = "revoke_reason", length = 255)
    private String revokeReason;

    protected CustomerSession() {
    }

    public static CustomerSession createActive(
            TableSession tableSession,
            String sessionTokenHash,
            Instant joinedAt
    ) {
        CustomerSession cs = new CustomerSession();
        cs.publicId = UUID.randomUUID();
        cs.tableSession = tableSession;
        cs.sessionTokenHash = sessionTokenHash;
        cs.status = CustomerSessionStatus.ACTIVE;
        cs.joinedAt = joinedAt;
        return cs;
    }

    public void revoke(Long staffId, String reason, Instant now) {
        this.status = CustomerSessionStatus.REVOKED;
        this.revokedByStaffId = staffId;
        this.revokeReason = reason;
        this.revokedAt = now;
    }

    public void close(Long staffId, Instant now) {
        this.status = CustomerSessionStatus.CLOSED;
        this.revokedByStaffId = staffId;
        this.revokeReason = "SESSION_CLOSED";
        this.revokedAt = now;
    }

    public UUID getPublicId() {
        return publicId;
    }

    public TableSession getTableSession() {
        return tableSession;
    }

    public String getSessionTokenHash() {
        return sessionTokenHash;
    }

    public CustomerSessionStatus getStatus() {
        return status;
    }

    public Instant getJoinedAt() {
        return joinedAt;
    }

    public Instant getRevokedAt() {
        return revokedAt;
    }
}


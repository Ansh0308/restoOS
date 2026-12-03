package com.restoos.tablemanagement.domain;

import com.restoos.shared.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * Permanent revocable table QR identity (FR-002, ADR-004).
 * Protected by PostgreSQL partial unique index uq_table_one_active_qr.
 */
@Entity
@Table(name = "table_qr_identities")
public class TableQrIdentity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "dining_table_id", nullable = false)
    private DiningTable diningTable;

    @Column(name = "token_hash", nullable = false, unique = true, length = 64)
    private String tokenHash;

    @Column(name = "qr_token", length = 128)
    private String qrToken;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    @Column(name = "revoked_by_staff_id")
    private Long revokedByStaffId;

    protected TableQrIdentity() {
    }

    public TableQrIdentity(DiningTable diningTable, String tokenHash, String qrToken) {
        this.diningTable = diningTable;
        this.tokenHash = tokenHash;
        this.qrToken = qrToken;
        this.active = true;
    }

    public void revoke(Long staffId, Instant now) {
        this.active = false;
        this.qrToken = null;
        this.revokedAt = now;
        this.revokedByStaffId = staffId;
    }

    public DiningTable getDiningTable() {
        return diningTable;
    }

    public String getTokenHash() {
        return tokenHash;
    }

    public String getQrToken() {
        return qrToken;
    }

    public boolean isActive() {
        return active;
    }

    public Instant getRevokedAt() {
        return revokedAt;
    }

    public Long getRevokedByStaffId() {
        return revokedByStaffId;
    }
}

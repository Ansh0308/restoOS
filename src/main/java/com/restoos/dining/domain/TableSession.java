package com.restoos.dining.domain;

import com.restoos.shared.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.util.UUID;

/**
 * Staff-opened dining session for a physical table (one active session per table via uq_table_one_active_session).
 */
@Entity
@Table(name = "table_sessions")
public class TableSession extends BaseEntity {

    @Column(name = "public_id", nullable = false, unique = true)
    private UUID publicId;

    @Column(name = "dining_table_id", nullable = false)
    private Long diningTableId;

    @Column(name = "table_code", nullable = false, length = 32)
    private String tableCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private TableSessionStatus status;

    @Column(name = "join_code_hash", length = 64)
    private String joinCodeHash;

    @Column(name = "join_code_expires_at")
    private Instant joinCodeExpiresAt;

    @Column(name = "join_code_used_at")
    private Instant joinCodeUsedAt;

    @Column(name = "join_attempt_count", nullable = false)
    private int joinAttemptCount;

    @Column(name = "opened_by_staff_id", nullable = false)
    private Long openedByStaffId;

    @Column(name = "opened_at", nullable = false)
    private Instant openedAt;

    @Column(name = "closed_by_staff_id")
    private Long closedByStaffId;

    @Column(name = "closed_at")
    private Instant closedAt;

    @Version
    @Column(name = "version", nullable = false)
    private Long version = 0L;

    protected TableSession() {
    }

    public static TableSession openNew(
            Long diningTableId,
            String tableCode,
            Long openedByStaffId,
            String joinCodeHash,
            Instant joinCodeExpiresAt,
            Instant now
    ) {
        TableSession session = new TableSession();
        session.publicId = UUID.randomUUID();
        session.diningTableId = diningTableId;
        session.tableCode = tableCode;
        session.status = TableSessionStatus.OPEN;
        session.joinCodeHash = joinCodeHash;
        session.joinCodeExpiresAt = joinCodeExpiresAt;
        session.joinAttemptCount = 0;
        session.openedByStaffId = openedByStaffId;
        session.openedAt = now;
        return session;
    }

    public void issueNewJoinCode(String joinCodeHash, Instant joinCodeExpiresAt) {
        this.joinCodeHash = joinCodeHash;
        this.joinCodeExpiresAt = joinCodeExpiresAt;
        this.joinCodeUsedAt = null;
        this.joinAttemptCount = 0;
    }

    public void markJoinCodeUsed(Instant usedAt) {
        this.joinCodeUsedAt = usedAt;
    }

    public void recordFailedJoinAttempt(int maxAttempts) {
        this.joinAttemptCount += 1;
        if (this.joinAttemptCount >= maxAttempts) {
            this.joinCodeHash = null;
        }
    }

    public void close(Long staffId, Instant closedAt) {
        this.status = TableSessionStatus.CLOSED;
        this.closedByStaffId = staffId;
        this.closedAt = closedAt;
        this.joinCodeHash = null;
    }

    public UUID getPublicId() {
        return publicId;
    }

    public Long getDiningTableId() {
        return diningTableId;
    }

    public String getTableCode() {
        return tableCode;
    }

    public TableSessionStatus getStatus() {
        return status;
    }

    public String getJoinCodeHash() {
        return joinCodeHash;
    }

    public Instant getJoinCodeExpiresAt() {
        return joinCodeExpiresAt;
    }

    public Instant getJoinCodeUsedAt() {
        return joinCodeUsedAt;
    }

    public int getJoinAttemptCount() {
        return joinAttemptCount;
    }

    public Long getOpenedByStaffId() {
        return openedByStaffId;
    }

    public Instant getOpenedAt() {
        return openedAt;
    }

    public Long getClosedByStaffId() {
        return closedByStaffId;
    }

    public Instant getClosedAt() {
        return closedAt;
    }
}


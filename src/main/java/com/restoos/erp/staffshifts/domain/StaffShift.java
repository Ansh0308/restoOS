package com.restoos.erp.staffshifts.domain;

import com.restoos.shared.domain.BaseEntity;
import com.restoos.shared.domain.DomainException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Staff shift schedule, attendance clock-in/clock-out, and shift handover record (FR-036).
 */
@Entity
@Table(name = "staff_shifts")
public class StaffShift extends BaseEntity {

    @Column(name = "public_id", nullable = false, unique = true, updatable = false)
    private UUID publicId;

    @Column(name = "staff_user_id", nullable = false)
    private Long staffUserId;

    @Column(name = "shift_date", nullable = false)
    private LocalDate shiftDate;

    @Column(name = "shift_label", nullable = false, length = 40)
    private String shiftLabel;

    @Column(name = "scheduled_start_time", length = 16)
    private String scheduledStartTime;

    @Column(name = "scheduled_end_time", length = 16)
    private String scheduledEndTime;

    @Column(name = "clock_in_at")
    private Instant clockInAt;

    @Column(name = "clock_out_at")
    private Instant clockOutAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 24)
    private ShiftStatus status;

    @Column(name = "handover_to_staff_id")
    private Long handoverToStaffId;

    @Column(name = "handover_notes", columnDefinition = "text")
    private String handoverNotes;

    @Column(name = "cash_session_id")
    private Long cashSessionId;

    @Column(name = "created_by_staff_id", nullable = false)
    private Long createdByStaffId;

    @Version
    @Column(name = "version", nullable = false)
    private Long version = 0L;

    protected StaffShift() {
    }

    public static StaffShift schedule(
            Long staffUserId,
            LocalDate shiftDate,
            String shiftLabel,
            String scheduledStartTime,
            String scheduledEndTime,
            Long createdByStaffId
    ) {
        validateStaffAndDate(staffUserId, shiftDate, createdByStaffId);
        StaffShift shift = new StaffShift();
        shift.publicId = UUID.randomUUID();
        shift.staffUserId = staffUserId;
        shift.shiftDate = shiftDate;
        shift.shiftLabel = normalizeLabel(shiftLabel);
        shift.scheduledStartTime = trimOrNull(scheduledStartTime);
        shift.scheduledEndTime = trimOrNull(scheduledEndTime);
        shift.status = ShiftStatus.SCHEDULED;
        shift.createdByStaffId = createdByStaffId;
        return shift;
    }

    public static StaffShift startActive(
            Long staffUserId,
            LocalDate shiftDate,
            String shiftLabel,
            Long cashSessionId,
            Long createdByStaffId,
            Instant clockInAt
    ) {
        validateStaffAndDate(staffUserId, shiftDate, createdByStaffId);
        StaffShift shift = new StaffShift();
        shift.publicId = UUID.randomUUID();
        shift.staffUserId = staffUserId;
        shift.shiftDate = shiftDate;
        shift.shiftLabel = normalizeLabel(shiftLabel);
        shift.clockInAt = clockInAt != null ? clockInAt : Instant.now();
        shift.status = ShiftStatus.ACTIVE;
        shift.cashSessionId = cashSessionId;
        shift.createdByStaffId = createdByStaffId;
        return shift;
    }

    public void clockIn(Instant at, Long cashSessionId) {
        if (this.status != ShiftStatus.SCHEDULED) {
            throw DomainException.conflict("SHIFT_NOT_SCHEDULED",
                    "Only SCHEDULED shifts can be clocked in. Current status: " + this.status);
        }
        this.clockInAt = at != null ? at : Instant.now();
        if (cashSessionId != null) {
            this.cashSessionId = cashSessionId;
        }
        this.status = ShiftStatus.ACTIVE;
    }

    public void clockOut(Instant at) {
        if (this.status != ShiftStatus.ACTIVE) {
            throw DomainException.conflict("SHIFT_NOT_ACTIVE",
                    "Only ACTIVE shifts can be clocked out. Current status: " + this.status);
        }
        Instant end = at != null ? at : Instant.now();
        if (this.clockInAt != null && end.isBefore(this.clockInAt)) {
            throw DomainException.badRequest("INVALID_CLOCK_OUT", "Clock-out timestamp cannot precede clock-in.");
        }
        this.clockOutAt = end;
        this.status = ShiftStatus.COMPLETED;
    }

    public void handover(Long successorStaffId, String notes, Instant at) {
        if (this.status != ShiftStatus.ACTIVE) {
            throw DomainException.conflict("SHIFT_NOT_ACTIVE",
                    "Only ACTIVE shifts can be handed over. Current status: " + this.status);
        }
        if (successorStaffId == null) {
            throw DomainException.badRequest("HANDOVER_TARGET_REQUIRED", "Successor staff user is required for handover.");
        }
        if (successorStaffId.equals(this.staffUserId)) {
            throw DomainException.badRequest("INVALID_HANDOVER_TARGET", "Cannot hand over a shift to the same staff user.");
        }
        Instant end = at != null ? at : Instant.now();
        if (this.clockInAt != null && end.isBefore(this.clockInAt)) {
            throw DomainException.badRequest("INVALID_CLOCK_OUT", "Handover timestamp cannot precede clock-in.");
        }
        this.handoverToStaffId = successorStaffId;
        this.handoverNotes = trimOrNull(notes);
        this.clockOutAt = end;
        this.status = ShiftStatus.HANDED_OVER;
    }

    public void cancel() {
        if (this.status != ShiftStatus.SCHEDULED) {
            throw DomainException.conflict("SHIFT_NOT_CANCELLABLE",
                    "Only SCHEDULED shifts can be cancelled. Current status: " + this.status);
        }
        this.status = ShiftStatus.CANCELLED;
    }

    public Long getWorkedMinutes() {
        if (clockInAt == null || clockOutAt == null) {
            return null;
        }
        return Duration.between(clockInAt, clockOutAt).toMinutes();
    }

    private static void validateStaffAndDate(Long staffUserId, LocalDate shiftDate, Long createdByStaffId) {
        if (staffUserId == null) {
            throw DomainException.badRequest("STAFF_REQUIRED", "Staff user is required for shift.");
        }
        if (shiftDate == null) {
            throw DomainException.badRequest("SHIFT_DATE_REQUIRED", "Shift date is required.");
        }
        if (createdByStaffId == null) {
            throw DomainException.badRequest("ACTOR_REQUIRED", "Creator staff user is required.");
        }
    }

    private static String normalizeLabel(String shiftLabel) {
        return (shiftLabel == null || shiftLabel.isBlank()) ? "GENERAL" : shiftLabel.trim().toUpperCase();
    }

    private static String trimOrNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }

    public UUID getPublicId() {
        return publicId;
    }

    public Long getStaffUserId() {
        return staffUserId;
    }

    public LocalDate getShiftDate() {
        return shiftDate;
    }

    public String getShiftLabel() {
        return shiftLabel;
    }

    public String getScheduledStartTime() {
        return scheduledStartTime;
    }

    public String getScheduledEndTime() {
        return scheduledEndTime;
    }

    public Instant getClockInAt() {
        return clockInAt;
    }

    public Instant getClockOutAt() {
        return clockOutAt;
    }

    public ShiftStatus getStatus() {
        return status;
    }

    public Long getHandoverToStaffId() {
        return handoverToStaffId;
    }

    public String getHandoverNotes() {
        return handoverNotes;
    }

    public Long getCashSessionId() {
        return cashSessionId;
    }

    public Long getCreatedByStaffId() {
        return createdByStaffId;
    }

    public Long getVersion() {
        return version;
    }
}

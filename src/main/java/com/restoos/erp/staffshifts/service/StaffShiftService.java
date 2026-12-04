package com.restoos.erp.staffshifts.service;

import com.restoos.audit.ActorType;
import com.restoos.audit.AuditService;
import com.restoos.erp.staffshifts.domain.ShiftStatus;
import com.restoos.erp.staffshifts.domain.StaffShift;
import com.restoos.erp.staffshifts.repository.StaffShiftRepository;
import com.restoos.identity.domain.StaffUser;
import com.restoos.identity.repository.StaffUserRepository;
import com.restoos.shared.domain.DomainException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

/**
 * Staff shift scheduling, attendance clock-in/out, and shift handover service (FR-036, TST-SHF-001).
 */
@Service
public class StaffShiftService {

    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");

    private final StaffShiftRepository staffShiftRepository;
    private final StaffUserRepository staffUserRepository;
    private final AuditService auditService;

    public StaffShiftService(
            StaffShiftRepository staffShiftRepository,
            StaffUserRepository staffUserRepository,
            AuditService auditService
    ) {
        this.staffShiftRepository = staffShiftRepository;
        this.staffUserRepository = staffUserRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<StaffShift> listShifts(LocalDate fromDate, LocalDate toDate) {
        if (fromDate != null && toDate != null) {
            return staffShiftRepository.findByShiftDateBetweenOrderByShiftDateDescIdDesc(fromDate, toDate);
        }
        return staffShiftRepository.findAllByOrderByShiftDateDescIdDesc();
    }

    @Transactional(readOnly = true)
    public List<StaffUser> listStaffMembers() {
        return staffUserRepository.findAll().stream()
                .filter(StaffUser::isActive)
                .toList();
    }

    @Transactional(readOnly = true)
    public StaffShift getShift(Long shiftId) {
        return staffShiftRepository.findById(shiftId)
                .orElseThrow(() -> DomainException.notFound("SHIFT_NOT_FOUND", "Shift not found: " + shiftId));
    }

    @Transactional
    public StaffShift scheduleShift(
            Long staffUserId,
            LocalDate shiftDate,
            String shiftLabel,
            String scheduledStartTime,
            String scheduledEndTime,
            Long actorStaffId
    ) {
        StaffUser staff = requireActiveStaff(staffUserId);
        LocalDate effectiveDate = shiftDate != null ? shiftDate : LocalDate.now(IST);
        StaffShift shift = StaffShift.schedule(
                staff.getId(), effectiveDate, shiftLabel, scheduledStartTime, scheduledEndTime, actorStaffId);
        StaffShift saved = staffShiftRepository.saveAndFlush(shift);

        auditService.record(ActorType.STAFF, actorStaffId, "STAFF_SHIFT_SCHEDULED", "StaffShift",
                String.valueOf(saved.getId()), null,
                "{\"staffUserId\":" + saved.getStaffUserId() + ",\"date\":\"" + saved.getShiftDate()
                        + "\",\"label\":\"" + saved.getShiftLabel() + "\"}",
                "Scheduled shift for " + staff.getFullName());
        return saved;
    }

    @Transactional
    public StaffShift clockInNow(
            Long staffUserId,
            String shiftLabel,
            Long cashSessionId,
            Long actorStaffId
    ) {
        StaffUser staff = requireActiveStaff(staffUserId);
        if (staffShiftRepository.findByStaffUserIdAndStatus(staff.getId(), ShiftStatus.ACTIVE).isPresent()) {
            throw DomainException.conflict("SHIFT_ALREADY_ACTIVE",
                    staff.getFullName() + " already has an active shift.");
        }
        StaffShift shift = StaffShift.startActive(
                staff.getId(), LocalDate.now(IST), shiftLabel, cashSessionId, actorStaffId, Instant.now());
        StaffShift saved = saveWithUniqueActiveGuard(shift, staff);

        auditService.record(ActorType.STAFF, actorStaffId, "STAFF_SHIFT_CLOCKED_IN", "StaffShift",
                String.valueOf(saved.getId()), null,
                "{\"staffUserId\":" + saved.getStaffUserId() + ",\"status\":\"ACTIVE\"}",
                "Clocked in " + staff.getFullName());
        return saved;
    }

    @Transactional
    public StaffShift clockInScheduledShift(Long shiftId, Long cashSessionId, Long actorStaffId) {
        StaffShift shift = getShift(shiftId);
        StaffUser staff = requireActiveStaff(shift.getStaffUserId());
        if (staffShiftRepository.findByStaffUserIdAndStatus(staff.getId(), ShiftStatus.ACTIVE).isPresent()) {
            throw DomainException.conflict("SHIFT_ALREADY_ACTIVE",
                    staff.getFullName() + " already has an active shift.");
        }
        shift.clockIn(Instant.now(), cashSessionId);
        StaffShift saved = saveWithUniqueActiveGuard(shift, staff);

        auditService.record(ActorType.STAFF, actorStaffId, "STAFF_SHIFT_CLOCKED_IN", "StaffShift",
                String.valueOf(saved.getId()), "{\"status\":\"SCHEDULED\"}", "{\"status\":\"ACTIVE\"}",
                "Clocked in scheduled shift for " + staff.getFullName());
        return saved;
    }

    @Transactional
    public StaffShift clockOut(Long shiftId, Long actorStaffId, Long expectedVersion) {
        StaffShift shift = getShift(shiftId);
        if (expectedVersion != null && !expectedVersion.equals(shift.getVersion())) {
            throw DomainException.conflict("OPTIMISTIC_LOCK_CONFLICT", "Shift was modified concurrently.");
        }
        shift.clockOut(Instant.now());
        StaffShift saved = saveWithLockGuard(shift);

        auditService.record(ActorType.STAFF, actorStaffId, "STAFF_SHIFT_CLOCKED_OUT", "StaffShift",
                String.valueOf(saved.getId()), "{\"status\":\"ACTIVE\"}",
                "{\"status\":\"COMPLETED\",\"workedMinutes\":" + saved.getWorkedMinutes() + "}",
                "Staff clocked out");
        return saved;
    }

    @Transactional
    public HandoverResult handoverShift(
            Long shiftId,
            Long successorStaffId,
            String handoverNotes,
            Long cashSessionId,
            boolean startSuccessorShift,
            Long actorStaffId
    ) {
        StaffShift closing = getShift(shiftId);
        StaffUser successor = requireActiveStaff(successorStaffId);
        Instant now = Instant.now();
        closing.handover(successor.getId(), handoverNotes, now);
        StaffShift savedClosing = saveWithLockGuard(closing);

        StaffShift startedSuccessor = null;
        if (startSuccessorShift) {
            if (staffShiftRepository.findByStaffUserIdAndStatus(successor.getId(), ShiftStatus.ACTIVE).isPresent()) {
                throw DomainException.conflict("SHIFT_ALREADY_ACTIVE",
                        successor.getFullName() + " already has an active shift.");
            }
            Long effectiveCashSessionId = cashSessionId != null ? cashSessionId : savedClosing.getCashSessionId();
            StaffShift successorShift = StaffShift.startActive(
                    successor.getId(), LocalDate.now(IST), savedClosing.getShiftLabel(),
                    effectiveCashSessionId, actorStaffId, now);
            startedSuccessor = saveWithUniqueActiveGuard(successorShift, successor);
        }

        auditService.record(ActorType.STAFF, actorStaffId, "STAFF_SHIFT_HANDED_OVER", "StaffShift",
                String.valueOf(savedClosing.getId()), "{\"status\":\"ACTIVE\"}",
                "{\"status\":\"HANDED_OVER\",\"handoverToStaffId\":" + successor.getId()
                        + ",\"successorShiftId\":" + (startedSuccessor != null ? startedSuccessor.getId() : null) + "}",
                handoverNotes != null && !handoverNotes.isBlank() ? handoverNotes : "Shift handover to " + successor.getFullName());

        return new HandoverResult(savedClosing, startedSuccessor);
    }

    private StaffUser requireActiveStaff(Long staffUserId) {
        StaffUser user = staffUserRepository.findById(staffUserId)
                .orElseThrow(() -> DomainException.notFound("STAFF_NOT_FOUND", "Staff user not found: " + staffUserId));
        if (!user.isActive()) {
            throw DomainException.conflict("STAFF_INACTIVE", "Staff account is inactive: " + user.getUsername());
        }
        return user;
    }

    private StaffShift saveWithUniqueActiveGuard(StaffShift shift, StaffUser staff) {
        try {
            return staffShiftRepository.saveAndFlush(shift);
        } catch (DataIntegrityViolationException ex) {
            throw DomainException.conflict("SHIFT_ALREADY_ACTIVE",
                    staff.getFullName() + " already has an active shift.");
        } catch (OptimisticLockingFailureException ex) {
            throw DomainException.conflict("OPTIMISTIC_LOCK_CONFLICT", "Shift was modified concurrently.");
        }
    }

    private StaffShift saveWithLockGuard(StaffShift shift) {
        try {
            return staffShiftRepository.saveAndFlush(shift);
        } catch (OptimisticLockingFailureException ex) {
            throw DomainException.conflict("OPTIMISTIC_LOCK_CONFLICT", "Shift was modified concurrently.");
        }
    }

    public record HandoverResult(StaffShift closedShift, StaffShift successorShift) {
    }
}

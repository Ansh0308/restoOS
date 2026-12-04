package com.restoos.erp.staffshifts.repository;

import com.restoos.erp.staffshifts.domain.ShiftStatus;
import com.restoos.erp.staffshifts.domain.StaffShift;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface StaffShiftRepository extends JpaRepository<StaffShift, Long> {

    Optional<StaffShift> findByStaffUserIdAndStatus(Long staffUserId, ShiftStatus status);

    List<StaffShift> findAllByOrderByShiftDateDescIdDesc();

    List<StaffShift> findByShiftDateBetweenOrderByShiftDateDescIdDesc(LocalDate fromDate, LocalDate toDate);
}

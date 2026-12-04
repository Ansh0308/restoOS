package com.restoos.erp.expenses.repository;

import com.restoos.erp.expenses.domain.CashSession;
import com.restoos.erp.expenses.domain.CashSessionStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface CashSessionRepository extends JpaRepository<CashSession, Long> {

    Optional<CashSession> findByRegisterNameIgnoreCaseAndStatus(String registerName, CashSessionStatus status);

    List<CashSession> findByStatusOrderByOpenedAtDesc(CashSessionStatus status);

    List<CashSession> findAllByOrderByOpenedAtDesc();

    List<CashSession> findByOpenedAtBetweenOrderByOpenedAtDesc(Instant from, Instant to);
}

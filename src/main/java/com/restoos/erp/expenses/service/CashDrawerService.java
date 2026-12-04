package com.restoos.erp.expenses.service;

import com.restoos.audit.ActorType;
import com.restoos.audit.AuditService;
import com.restoos.erp.expenses.domain.CashSession;
import com.restoos.erp.expenses.domain.CashSessionStatus;
import com.restoos.erp.expenses.repository.CashSessionRepository;
import com.restoos.erp.expenses.repository.ExpenseRepository;
import com.restoos.shared.domain.DomainException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Counter cash drawer open/close lifecycle & reconciliation against payment_attempts (FR-036, SUP-INV-001).
 */
@Service
public class CashDrawerService {

    private final CashSessionRepository cashSessionRepository;
    private final ExpenseRepository expenseRepository;
    private final JdbcTemplate jdbcTemplate;
    private final AuditService auditService;

    public CashDrawerService(
            CashSessionRepository cashSessionRepository,
            ExpenseRepository expenseRepository,
            JdbcTemplate jdbcTemplate,
            AuditService auditService
    ) {
        this.cashSessionRepository = cashSessionRepository;
        this.expenseRepository = expenseRepository;
        this.jdbcTemplate = jdbcTemplate;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<CashSession> listSessions() {
        return cashSessionRepository.findAllByOrderByOpenedAtDesc();
    }

    @Transactional(readOnly = true)
    public Optional<CashSession> findOpenSession(String registerName) {
        String normalized = (registerName == null || registerName.isBlank())
                ? "MAIN_COUNTER"
                : registerName.trim().toUpperCase();
        return cashSessionRepository.findByRegisterNameIgnoreCaseAndStatus(normalized, CashSessionStatus.OPEN);
    }

    @Transactional(readOnly = true)
    public CashSession getSession(Long sessionId) {
        return cashSessionRepository.findById(sessionId)
                .orElseThrow(() -> DomainException.notFound("CASH_SESSION_NOT_FOUND",
                        "Cash session not found: " + sessionId));
    }

    @Transactional(readOnly = true)
    public CashSessionLiveSummary getLiveSummary(Long sessionId) {
        CashSession session = getSession(sessionId);
        if (session.getStatus() == CashSessionStatus.CLOSED) {
            return new CashSessionLiveSummary(
                    session,
                    session.getExpectedCashSales(),
                    session.getCashExpensesPaid(),
                    session.getExpectedClosingCash()
            );
        }
        Instant asOf = Instant.now();
        BigDecimal cashSales = queryExpectedCashSales(session.getOpenedAt(), asOf);
        BigDecimal cashExpenses = scale2(expenseRepository.sumCashDrawerExpensesForSession(session.getId()));
        BigDecimal expectedClosing = session.getOpeningFloat().add(cashSales).subtract(cashExpenses)
                .setScale(2, RoundingMode.HALF_UP);
        return new CashSessionLiveSummary(session, cashSales, cashExpenses, expectedClosing);
    }

    @Transactional
    public CashSession openSession(String registerName, BigDecimal openingFloat, Long staffId) {
        String normalizedRegister = (registerName == null || registerName.isBlank())
                ? "MAIN_COUNTER"
                : registerName.trim().toUpperCase();
        if (cashSessionRepository.findByRegisterNameIgnoreCaseAndStatus(normalizedRegister, CashSessionStatus.OPEN)
                .isPresent()) {
            throw DomainException.conflict("CASH_SESSION_ALREADY_OPEN",
                    "An open cash session already exists for register " + normalizedRegister);
        }

        String code = "CASH-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        CashSession session = CashSession.open(code, normalizedRegister, openingFloat, staffId, Instant.now());
        CashSession saved;
        try {
            saved = cashSessionRepository.saveAndFlush(session);
        } catch (DataIntegrityViolationException ex) {
            throw DomainException.conflict("CASH_SESSION_ALREADY_OPEN",
                    "An open cash session already exists for register " + normalizedRegister);
        }

        auditService.record(ActorType.STAFF, staffId, "CASH_SESSION_OPENED", "CashSession",
                String.valueOf(saved.getId()), null,
                "{\"sessionCode\":\"" + saved.getSessionCode() + "\",\"register\":\"" + saved.getRegisterName()
                        + "\",\"openingFloat\":" + saved.getOpeningFloat() + "}",
                "Opened cash drawer " + saved.getRegisterName());
        return saved;
    }

    @Transactional
    public CashSession closeSession(
            Long sessionId,
            BigDecimal actualClosingCash,
            String closingNotes,
            Long staffId,
            Long expectedVersion
    ) {
        CashSession session = getSession(sessionId);
        if (expectedVersion != null && !expectedVersion.equals(session.getVersion())) {
            throw DomainException.conflict("OPTIMISTIC_LOCK_CONFLICT",
                    "Cash session " + session.getSessionCode() + " was modified concurrently.");
        }

        Instant closedAt = Instant.now();
        BigDecimal cashSales = queryExpectedCashSales(session.getOpenedAt(), closedAt);
        BigDecimal cashExpenses = scale2(expenseRepository.sumCashDrawerExpensesForSession(session.getId()));
        session.close(cashSales, cashExpenses, actualClosingCash, closingNotes, staffId, closedAt);

        CashSession saved;
        try {
            saved = cashSessionRepository.saveAndFlush(session);
        } catch (OptimisticLockingFailureException ex) {
            throw DomainException.conflict("OPTIMISTIC_LOCK_CONFLICT",
                    "Cash session " + session.getSessionCode() + " was modified concurrently.");
        }

        auditService.record(ActorType.STAFF, staffId, "CASH_SESSION_CLOSED", "CashSession",
                String.valueOf(saved.getId()),
                "{\"status\":\"OPEN\"}",
                "{\"status\":\"CLOSED\",\"expectedClosing\":" + saved.getExpectedClosingCash()
                        + ",\"actualClosing\":" + saved.getActualClosingCash()
                        + ",\"variance\":" + saved.getVarianceAmount() + "}",
                closingNotes != null && !closingNotes.isBlank() ? closingNotes : "Closed and reconciled cash drawer");
        return saved;
    }

    private BigDecimal queryExpectedCashSales(Instant openedAt, Instant closedAt) {
        BigDecimal result = jdbcTemplate.queryForObject("""
                SELECT COALESCE(SUM(amount), 0.00)
                FROM payment_attempts
                WHERE method = 'CASH'
                  AND status = 'SUCCESSFUL'
                  AND COALESCE(verified_at, created_at) >= ?
                  AND COALESCE(verified_at, created_at) <= ?
                """, BigDecimal.class, Timestamp.from(openedAt), Timestamp.from(closedAt));
        return scale2(result);
    }

    private static BigDecimal scale2(BigDecimal value) {
        return (value != null ? value : BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
    }

    public record CashSessionLiveSummary(
            CashSession session,
            BigDecimal expectedCashSales,
            BigDecimal cashExpensesPaid,
            BigDecimal expectedClosingCash
    ) {
    }
}

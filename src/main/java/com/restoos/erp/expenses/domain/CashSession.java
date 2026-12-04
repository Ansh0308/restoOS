package com.restoos.erp.expenses.domain;

import com.restoos.shared.domain.BaseEntity;
import com.restoos.shared.domain.DomainException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.UUID;

/**
 * Counter cash register session tracking opening float, expected cash sales,
 * cash-drawer expenses, actual closing count, and reconciliation variance.
 */
@Entity
@Table(name = "cash_sessions")
public class CashSession extends BaseEntity {

    @Column(name = "public_id", nullable = false, unique = true, updatable = false)
    private UUID publicId;

    @Column(name = "session_code", nullable = false, unique = true, length = 32)
    private String sessionCode;

    @Column(name = "register_name", nullable = false, length = 60)
    private String registerName;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 16)
    private CashSessionStatus status;

    @Column(name = "opened_by_staff_id", nullable = false)
    private Long openedByStaffId;

    @Column(name = "opened_at", nullable = false)
    private Instant openedAt;

    @Column(name = "opening_float", nullable = false, precision = 12, scale = 2)
    private BigDecimal openingFloat;

    @Column(name = "expected_cash_sales", nullable = false, precision = 12, scale = 2)
    private BigDecimal expectedCashSales;

    @Column(name = "cash_expenses_paid", nullable = false, precision = 12, scale = 2)
    private BigDecimal cashExpensesPaid;

    @Column(name = "expected_closing_cash", nullable = false, precision = 12, scale = 2)
    private BigDecimal expectedClosingCash;

    @Column(name = "actual_closing_cash", precision = 12, scale = 2)
    private BigDecimal actualClosingCash;

    @Column(name = "variance_amount", precision = 12, scale = 2)
    private BigDecimal varianceAmount;

    @Column(name = "closed_by_staff_id")
    private Long closedByStaffId;

    @Column(name = "closed_at")
    private Instant closedAt;

    @Column(name = "closing_notes", columnDefinition = "text")
    private String closingNotes;

    @Version
    @Column(name = "version", nullable = false)
    private Long version = 0L;

    protected CashSession() {
    }

    public static CashSession open(
            String sessionCode,
            String registerName,
            BigDecimal openingFloat,
            Long openedByStaffId,
            Instant openedAt
    ) {
        if (openedByStaffId == null) {
            throw DomainException.badRequest("STAFF_REQUIRED", "Opening staff user is required.");
        }
        BigDecimal safeFloat = openingFloat != null
                ? openingFloat.setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        if (safeFloat.compareTo(BigDecimal.ZERO) < 0) {
            throw DomainException.badRequest("INVALID_OPENING_FLOAT", "Opening cash float cannot be negative.");
        }
        String normalizedRegister = (registerName == null || registerName.isBlank())
                ? "MAIN_COUNTER"
                : registerName.trim().toUpperCase();

        CashSession session = new CashSession();
        session.publicId = UUID.randomUUID();
        session.sessionCode = sessionCode.trim().toUpperCase();
        session.registerName = normalizedRegister;
        session.status = CashSessionStatus.OPEN;
        session.openedByStaffId = openedByStaffId;
        session.openedAt = openedAt != null ? openedAt : Instant.now();
        session.openingFloat = safeFloat;
        session.expectedCashSales = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        session.cashExpensesPaid = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        session.expectedClosingCash = safeFloat;
        return session;
    }

    public void close(
            BigDecimal computedCashSales,
            BigDecimal computedCashExpenses,
            BigDecimal countedClosingCash,
            String notes,
            Long closedByStaffId,
            Instant closedAt
    ) {
        if (this.status != CashSessionStatus.OPEN) {
            throw DomainException.conflict("CASH_SESSION_ALREADY_CLOSED",
                    "Cash session " + this.sessionCode + " is already closed.");
        }
        if (countedClosingCash == null || countedClosingCash.compareTo(BigDecimal.ZERO) < 0) {
            throw DomainException.badRequest("INVALID_CLOSING_CASH",
                    "Actual closing cash count must be non-negative.");
        }
        if (closedByStaffId == null) {
            throw DomainException.badRequest("STAFF_REQUIRED", "Closing staff user is required.");
        }
        BigDecimal sales = scale2(computedCashSales);
        BigDecimal expenses = scale2(computedCashExpenses);
        BigDecimal expectedClosing = this.openingFloat.add(sales).subtract(expenses).setScale(2, RoundingMode.HALF_UP);
        BigDecimal actualClosing = scale2(countedClosingCash);
        BigDecimal variance = actualClosing.subtract(expectedClosing).setScale(2, RoundingMode.HALF_UP);

        this.expectedCashSales = sales;
        this.cashExpensesPaid = expenses;
        this.expectedClosingCash = expectedClosing;
        this.actualClosingCash = actualClosing;
        this.varianceAmount = variance;
        this.closedByStaffId = closedByStaffId;
        this.closedAt = closedAt != null ? closedAt : Instant.now();
        this.closingNotes = notes != null ? notes.trim() : null;
        this.status = CashSessionStatus.CLOSED;
    }

    private static BigDecimal scale2(BigDecimal value) {
        return (value != null ? value : BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
    }

    public UUID getPublicId() {
        return publicId;
    }

    public String getSessionCode() {
        return sessionCode;
    }

    public String getRegisterName() {
        return registerName;
    }

    public CashSessionStatus getStatus() {
        return status;
    }

    public Long getOpenedByStaffId() {
        return openedByStaffId;
    }

    public Instant getOpenedAt() {
        return openedAt;
    }

    public BigDecimal getOpeningFloat() {
        return openingFloat;
    }

    public BigDecimal getExpectedCashSales() {
        return expectedCashSales;
    }

    public BigDecimal getCashExpensesPaid() {
        return cashExpensesPaid;
    }

    public BigDecimal getExpectedClosingCash() {
        return expectedClosingCash;
    }

    public BigDecimal getActualClosingCash() {
        return actualClosingCash;
    }

    public BigDecimal getVarianceAmount() {
        return varianceAmount;
    }

    public Long getClosedByStaffId() {
        return closedByStaffId;
    }

    public Instant getClosedAt() {
        return closedAt;
    }

    public String getClosingNotes() {
        return closingNotes;
    }

    public Long getVersion() {
        return version;
    }
}

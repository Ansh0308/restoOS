package com.restoos.erp.expenses.service;

import com.restoos.audit.ActorType;
import com.restoos.audit.AuditService;
import com.restoos.erp.expenses.domain.CashSession;
import com.restoos.erp.expenses.domain.CashSessionStatus;
import com.restoos.erp.expenses.domain.Expense;
import com.restoos.erp.expenses.domain.ExpenseCategory;
import com.restoos.erp.expenses.domain.ExpensePaymentMethod;
import com.restoos.erp.expenses.repository.CashSessionRepository;
import com.restoos.erp.expenses.repository.ExpenseRepository;
import com.restoos.shared.domain.DomainException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

/**
 * Operating expense recording & querying service (FR-036, FR-039).
 */
@Service
public class ExpenseService {

    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");

    private final ExpenseRepository expenseRepository;
    private final CashSessionRepository cashSessionRepository;
    private final AuditService auditService;

    public ExpenseService(
            ExpenseRepository expenseRepository,
            CashSessionRepository cashSessionRepository,
            AuditService auditService
    ) {
        this.expenseRepository = expenseRepository;
        this.cashSessionRepository = cashSessionRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<Expense> listExpenses(LocalDate fromDate, LocalDate toDate) {
        if (fromDate != null && toDate != null) {
            return expenseRepository.findByExpenseDateBetweenOrderByExpenseDateDescIdDesc(fromDate, toDate);
        }
        return expenseRepository.findAllByOrderByExpenseDateDescIdDesc();
    }

    @Transactional
    public Expense recordExpense(
            LocalDate expenseDate,
            ExpenseCategory category,
            String description,
            String vendorName,
            String invoiceReference,
            BigDecimal amount,
            BigDecimal taxAmount,
            ExpensePaymentMethod paymentMethod,
            Long cashSessionId,
            Long staffId
    ) {
        Long resolvedSessionId = resolveCashSessionId(paymentMethod, cashSessionId);
        LocalDate effectiveDate = expenseDate != null ? expenseDate : LocalDate.now(IST);
        String expenseNumber = "EXP-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

        Expense expense = Expense.record(
                expenseNumber,
                effectiveDate,
                category,
                description,
                vendorName,
                invoiceReference,
                amount,
                taxAmount,
                paymentMethod,
                resolvedSessionId,
                staffId
        );
        Expense saved = expenseRepository.saveAndFlush(expense);

        auditService.record(ActorType.STAFF, staffId, "EXPENSE_RECORDED", "Expense",
                String.valueOf(saved.getId()), null,
                "{\"expenseNumber\":\"" + saved.getExpenseNumber() + "\",\"category\":\"" + saved.getCategory()
                        + "\",\"amount\":" + saved.getAmount() + ",\"method\":\"" + saved.getPaymentMethod() + "\"}",
                saved.getDescription());
        return saved;
    }

    private Long resolveCashSessionId(ExpensePaymentMethod paymentMethod, Long explicitCashSessionId) {
        if (paymentMethod != ExpensePaymentMethod.CASH_DRAWER) {
            return null;
        }
        if (explicitCashSessionId != null) {
            CashSession session = cashSessionRepository.findById(explicitCashSessionId)
                    .orElseThrow(() -> DomainException.notFound("CASH_SESSION_NOT_FOUND",
                            "Cash session not found: " + explicitCashSessionId));
            if (session.getStatus() != CashSessionStatus.OPEN) {
                throw DomainException.conflict("CASH_SESSION_CLOSED",
                        "Cannot charge a cash drawer expense to a CLOSED session.");
            }
            return session.getId();
        }
        return cashSessionRepository.findByRegisterNameIgnoreCaseAndStatus("MAIN_COUNTER", CashSessionStatus.OPEN)
                .map(CashSession::getId)
                .orElseThrow(() -> DomainException.conflict("OPEN_CASH_SESSION_REQUIRED",
                        "Open a cash drawer session before recording a CASH_DRAWER expense."));
    }
}

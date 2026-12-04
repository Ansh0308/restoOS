package com.restoos.erp.expenses.domain;

import com.restoos.shared.domain.BaseEntity;
import com.restoos.shared.domain.DomainException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Operating expense voucher entry for accounting and cash-drawer reconciliation (FR-036, FR-039).
 */
@Entity
@Table(name = "expenses")
public class Expense extends BaseEntity {

    @Column(name = "public_id", nullable = false, unique = true, updatable = false)
    private UUID publicId;

    @Column(name = "expense_number", nullable = false, unique = true, length = 32)
    private String expenseNumber;

    @Column(name = "expense_date", nullable = false)
    private LocalDate expenseDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false, length = 32)
    private ExpenseCategory category;

    @Column(name = "description", nullable = false, length = 255)
    private String description;

    @Column(name = "vendor_name", length = 120)
    private String vendorName;

    @Column(name = "invoice_reference", length = 80)
    private String invoiceReference;

    @Column(name = "amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(name = "tax_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal taxAmount;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method", nullable = false, length = 24)
    private ExpensePaymentMethod paymentMethod;

    @Column(name = "cash_session_id")
    private Long cashSessionId;

    @Column(name = "recorded_by_staff_id", nullable = false)
    private Long recordedByStaffId;

    protected Expense() {
    }

    public static Expense record(
            String expenseNumber,
            LocalDate expenseDate,
            ExpenseCategory category,
            String description,
            String vendorName,
            String invoiceReference,
            BigDecimal amount,
            BigDecimal taxAmount,
            ExpensePaymentMethod paymentMethod,
            Long cashSessionId,
            Long recordedByStaffId
    ) {
        if (expenseDate == null) {
            throw DomainException.badRequest("EXPENSE_DATE_REQUIRED", "Expense date is required.");
        }
        if (category == null) {
            throw DomainException.badRequest("EXPENSE_CATEGORY_REQUIRED", "Expense category is required.");
        }
        if (description == null || description.isBlank()) {
            throw DomainException.badRequest("EXPENSE_DESCRIPTION_REQUIRED", "Expense description is required.");
        }
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw DomainException.badRequest("INVALID_EXPENSE_AMOUNT", "Expense amount must be positive.");
        }
        BigDecimal safeTax = taxAmount != null
                ? taxAmount.setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        if (safeTax.compareTo(BigDecimal.ZERO) < 0) {
            throw DomainException.badRequest("INVALID_TAX_AMOUNT", "Expense tax amount cannot be negative.");
        }
        if (paymentMethod == null) {
            throw DomainException.badRequest("PAYMENT_METHOD_REQUIRED", "Expense payment method is required.");
        }
        if (paymentMethod == ExpensePaymentMethod.CASH_DRAWER && cashSessionId == null) {
            throw DomainException.conflict("OPEN_CASH_SESSION_REQUIRED",
                    "An open cash drawer session is required to record a cash drawer expense.");
        }
        if (recordedByStaffId == null) {
            throw DomainException.badRequest("STAFF_REQUIRED", "Recording staff user is required.");
        }

        Expense expense = new Expense();
        expense.publicId = UUID.randomUUID();
        expense.expenseNumber = expenseNumber.trim().toUpperCase();
        expense.expenseDate = expenseDate;
        expense.category = category;
        expense.description = description.trim();
        expense.vendorName = trimOrNull(vendorName);
        expense.invoiceReference = trimOrNull(invoiceReference);
        expense.amount = amount.setScale(2, RoundingMode.HALF_UP);
        expense.taxAmount = safeTax;
        expense.paymentMethod = paymentMethod;
        expense.cashSessionId = paymentMethod == ExpensePaymentMethod.CASH_DRAWER ? cashSessionId : null;
        expense.recordedByStaffId = recordedByStaffId;
        return expense;
    }

    private static String trimOrNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    public UUID getPublicId() {
        return publicId;
    }

    public String getExpenseNumber() {
        return expenseNumber;
    }

    public LocalDate getExpenseDate() {
        return expenseDate;
    }

    public ExpenseCategory getCategory() {
        return category;
    }

    public String getDescription() {
        return description;
    }

    public String getVendorName() {
        return vendorName;
    }

    public String getInvoiceReference() {
        return invoiceReference;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public BigDecimal getTaxAmount() {
        return taxAmount;
    }

    public ExpensePaymentMethod getPaymentMethod() {
        return paymentMethod;
    }

    public Long getCashSessionId() {
        return cashSessionId;
    }

    public Long getRecordedByStaffId() {
        return recordedByStaffId;
    }
}

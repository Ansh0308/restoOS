package com.restoos.erp.expenses.domain;

/**
 * Settlement channel for operating expenses. CASH_DRAWER links to an open CashSession.
 */
public enum ExpensePaymentMethod {
    CASH_DRAWER,
    BANK_TRANSFER,
    UPI,
    CARD,
    PETTY_CASH
}

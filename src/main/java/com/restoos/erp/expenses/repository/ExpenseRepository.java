package com.restoos.erp.expenses.repository;

import com.restoos.erp.expenses.domain.Expense;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface ExpenseRepository extends JpaRepository<Expense, Long> {

    List<Expense> findAllByOrderByExpenseDateDescIdDesc();

    List<Expense> findByExpenseDateBetweenOrderByExpenseDateDescIdDesc(LocalDate fromDate, LocalDate toDate);

    @Query("""
            SELECT COALESCE(SUM(e.amount), 0)
            FROM Expense e
            WHERE e.cashSessionId = :cashSessionId
              AND e.paymentMethod = com.restoos.erp.expenses.domain.ExpensePaymentMethod.CASH_DRAWER
            """)
    BigDecimal sumCashDrawerExpensesForSession(@Param("cashSessionId") Long cashSessionId);
}

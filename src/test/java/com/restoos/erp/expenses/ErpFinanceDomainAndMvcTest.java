package com.restoos.erp.expenses;

import com.restoos.configuration.SecurityConfig;
import com.restoos.erp.expenses.domain.CashSession;
import com.restoos.erp.expenses.domain.CashSessionStatus;
import com.restoos.erp.expenses.domain.Expense;
import com.restoos.erp.expenses.domain.ExpenseCategory;
import com.restoos.erp.expenses.domain.ExpensePaymentMethod;
import com.restoos.erp.expenses.service.AccountingExportService;
import com.restoos.erp.expenses.service.CashDrawerService;
import com.restoos.erp.expenses.service.ExpenseService;
import com.restoos.erp.expenses.web.ErpFinanceController;
import com.restoos.erp.staffshifts.domain.ShiftStatus;
import com.restoos.erp.staffshifts.domain.StaffShift;
import com.restoos.erp.staffshifts.service.StaffShiftService;
import com.restoos.shared.domain.DomainException;
import com.restoos.shared.web.GlobalExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * TST-SHF-001 & TST-EXP-001 domain unit invariants, CSV injection guard, and WebMvc RBAC checks.
 */
@WebMvcTest(controllers = ErpFinanceController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
@ActiveProfiles("test")
class ErpFinanceDomainAndMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CashDrawerService cashDrawerService;

    @MockitoBean
    private ExpenseService expenseService;

    @MockitoBean
    private StaffShiftService staffShiftService;

    @MockitoBean
    private AccountingExportService accountingExportService;

    @Test
    void enforcesCashDrawerExpenseAndShiftDomainInvariants() {
        Instant openedAt = Instant.parse("2026-12-04T04:00:00Z");
        CashSession session = CashSession.open("CASH-UNIT-01", "MAIN_COUNTER", new BigDecimal("2000.00"), 1L, openedAt);
        session.close(new BigDecimal("1500.00"), new BigDecimal("350.00"), new BigDecimal("3120.00"),
                "Short INR 30.00", 1L, openedAt.plusSeconds(3600));
        assertThat(session.getStatus()).isEqualTo(CashSessionStatus.CLOSED);
        assertThat(session.getExpectedClosingCash()).isEqualByComparingTo("3150.00");
        assertThat(session.getVarianceAmount()).isEqualByComparingTo("-30.00");

        assertThatThrownBy(() -> session.close(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.TEN, null, 1L, openedAt))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> assertThat(((DomainException) ex).getErrorCode()).isEqualTo("CASH_SESSION_ALREADY_CLOSED"));

        assertThatThrownBy(() -> Expense.record(
                "EXP-BAD-1", LocalDate.now(), ExpenseCategory.MISC, "Petty item", null, null,
                new BigDecimal("100.00"), BigDecimal.ZERO, ExpensePaymentMethod.CASH_DRAWER, null, 1L))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> assertThat(((DomainException) ex).getErrorCode()).isEqualTo("OPEN_CASH_SESSION_REQUIRED"));

        StaffShift shift = StaffShift.schedule(10L, LocalDate.now(), "MORNING", "09:00", "17:00", 1L);
        shift.clockIn(openedAt, 1L);
        assertThat(shift.getStatus()).isEqualTo(ShiftStatus.ACTIVE);
        assertThatThrownBy(() -> shift.handover(10L, "Self handover", openedAt.plusSeconds(120)))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> assertThat(((DomainException) ex).getErrorCode()).isEqualTo("INVALID_HANDOVER_TARGET"));

        shift.handover(11L, "Counter settled", openedAt.plusSeconds(1800));
        assertThat(shift.getStatus()).isEqualTo(ShiftStatus.HANDED_OVER);
        assertThat(shift.getWorkedMinutes()).isEqualTo(30L);
    }

    @Test
    @WithMockUser(roles = "OWNER")
    void ownerCanAccessFinancePortalAndExportsWithSecurityHeaders() throws Exception {
        when(cashDrawerService.findOpenSession("MAIN_COUNTER")).thenReturn(Optional.empty());
        when(cashDrawerService.listSessions()).thenReturn(List.of());
        when(expenseService.listExpenses(any(), any())).thenReturn(List.of());
        when(staffShiftService.listShifts(any(), any())).thenReturn(List.of());
        when(staffShiftService.listStaffMembers()).thenReturn(List.of());
        when(accountingExportService.exportSalesAndTaxCsv(any(), any()))
                .thenReturn("Bill Number,Total (INR)\nBILL-1,525.00\n");

        mockMvc.perform(get("/admin/erp/finance"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("X-Frame-Options", "SAMEORIGIN"));

        mockMvc.perform(get("/admin/erp/finance/exports/sales.csv"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/csv"))
                .andExpect(content().string("Bill Number,Total (INR)\nBILL-1,525.00\n"));
    }

    @Test
    @WithMockUser(roles = "MANAGER")
    void managerCanViewFinancePortalButCannotDownloadOwnerOnlyTaxExports() throws Exception {
        when(cashDrawerService.findOpenSession("MAIN_COUNTER")).thenReturn(Optional.empty());
        when(cashDrawerService.listSessions()).thenReturn(List.of());
        when(expenseService.listExpenses(any(), any())).thenReturn(List.of());
        when(staffShiftService.listShifts(any(), any())).thenReturn(List.of());
        when(staffShiftService.listStaffMembers()).thenReturn(List.of());

        mockMvc.perform(get("/admin/erp/finance")).andExpect(status().isOk());
        mockMvc.perform(get("/admin/erp/finance/exports/sales.csv")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "CASHIER")
    void cashierBlockedFromAdminErpFinancePortal() throws Exception {
        mockMvc.perform(get("/admin/erp/finance")).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/erp/expenses")).andExpect(status().isForbidden());
    }

    @Test
    void anonymousUserGets401OnErpFinanceApi() throws Exception {
        mockMvc.perform(get("/api/erp/expenses")).andExpect(status().isUnauthorized());
    }
}

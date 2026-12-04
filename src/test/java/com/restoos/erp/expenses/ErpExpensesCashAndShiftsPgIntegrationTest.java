package com.restoos.erp.expenses;

import com.restoos.audit.AuditQueryService;
import com.restoos.billing.domain.Bill;
import com.restoos.billing.service.BillService;
import com.restoos.dining.service.TableSessionService;
import com.restoos.erp.expenses.domain.CashSession;
import com.restoos.erp.expenses.domain.CashSessionStatus;
import com.restoos.erp.expenses.domain.Expense;
import com.restoos.erp.expenses.domain.ExpenseCategory;
import com.restoos.erp.expenses.domain.ExpensePaymentMethod;
import com.restoos.erp.expenses.service.AccountingExportService;
import com.restoos.erp.expenses.service.CashDrawerService;
import com.restoos.erp.expenses.service.ExpenseService;
import com.restoos.erp.staffshifts.domain.ShiftStatus;
import com.restoos.erp.staffshifts.domain.StaffShift;
import com.restoos.erp.staffshifts.service.StaffShiftService;
import com.restoos.identity.domain.StaffRole;
import com.restoos.identity.domain.StaffUser;
import com.restoos.identity.service.StaffUserService;
import com.restoos.menu.domain.DietaryTag;
import com.restoos.menu.domain.MenuCategory;
import com.restoos.menu.domain.MenuItem;
import com.restoos.menu.service.MenuManagementService;
import com.restoos.ordering.service.CartService;
import com.restoos.ordering.service.OrderPlacementService;
import com.restoos.payment.service.PaymentService;
import com.restoos.shared.domain.DomainException;
import com.restoos.tablemanagement.domain.DiningArea;
import com.restoos.tablemanagement.domain.DiningTable;
import com.restoos.tablemanagement.service.TableManagementService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * TST-SHF-001 & TST-EXP-001 PostgreSQL 16 integration suite:
 * verifies Flyway V12, CashSession open/close reconciliation against real CASH payment_attempts,
 * CashDrawer Expenses, Staff Shifts + Handover, Accounting CSV Exports (CWE-1236 safe), and AuditEvents.
 */
@SpringBootTest
@Testcontainers
@ActiveProfiles("test")
class ErpExpensesCashAndShiftsPgIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired private StaffUserService staffUserService;
    @Autowired private CashDrawerService cashDrawerService;
    @Autowired private ExpenseService expenseService;
    @Autowired private StaffShiftService staffShiftService;
    @Autowired private AccountingExportService accountingExportService;
    @Autowired private TableManagementService tableManagementService;
    @Autowired private MenuManagementService menuManagementService;
    @Autowired private TableSessionService tableSessionService;
    @Autowired private CartService cartService;
    @Autowired private OrderPlacementService orderPlacementService;
    @Autowired private BillService billService;
    @Autowired private PaymentService paymentService;
    @Autowired private AuditQueryService auditQueryService;
    @Autowired private JdbcTemplate jdbcTemplate;

    @Test
    void tstShf001AndExp001CashReconciliationExpensesShiftsAndAccountingCsv() {
        Integer v12Count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM flyway_schema_history WHERE version = '12' AND success = TRUE",
                Integer.class
        );
        assertThat(v12Count).isEqualTo(1);

        String suffix = String.valueOf(System.nanoTime());
        StaffUser manager = staffUserService.createStaff(
                "fin_mgr_" + suffix, "Riya Sharma", "Manager@123", StaffRole.MANAGER, null);
        StaffUser morningCashier = staffUserService.createStaff(
                "cash_morn_" + suffix, "Amit Patel", "Cashier@123", StaffRole.CASHIER, null);
        StaffUser eveningCashier = staffUserService.createStaff(
                "cash_eve_" + suffix, "Neha Joshi", "Cashier@123", StaffRole.CASHIER, null);

        // 1. Open Cash Drawer with INR 2000.00 opening float; block duplicate open on same register (409)
        CashSession openSession = cashDrawerService.openSession("MAIN_COUNTER", new BigDecimal("2000.00"), morningCashier.getId());
        assertThat(openSession.getStatus()).isEqualTo(CashSessionStatus.OPEN);
        assertThatThrownBy(() -> cashDrawerService.openSession("MAIN_COUNTER", new BigDecimal("500.00"), manager.getId()))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> assertThat(((DomainException) ex).getStatus()).isEqualTo(HttpStatus.CONFLICT));

        // 2. Clock-in Cashier, prevent double active clock-in (409)
        StaffShift activeShift = staffShiftService.clockInNow(
                morningCashier.getId(), "MORNING", openSession.getId(), manager.getId());
        assertThat(activeShift.getStatus()).isEqualTo(ShiftStatus.ACTIVE);
        assertThatThrownBy(() -> staffShiftService.clockInNow(
                morningCashier.getId(), "EVENING", openSession.getId(), manager.getId()))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> assertThat(((DomainException) ex).getErrorCode()).isEqualTo("SHIFT_ALREADY_ACTIVE"));

        // 3. Record Cash Drawer Expense (INR 450.00) + UPI Expense with formula-like description (CWE-1236 test)
        LocalDate todayIst = LocalDate.now(ZoneId.of("Asia/Kolkata"));
        Expense drawerExpense = expenseService.recordExpense(
                todayIst, ExpenseCategory.UTILITIES, "Commercial LPG emergency refill", "Indane Agency", "INV-LPG-9",
                new BigDecimal("450.00"), BigDecimal.ZERO, ExpensePaymentMethod.CASH_DRAWER, openSession.getId(), manager.getId());
        assertThat(drawerExpense.getCashSessionId()).isEqualTo(openSession.getId());

        Expense upiExpense = expenseService.recordExpense(
                todayIst, ExpenseCategory.PACKAGING, "=1+1 packaging formula check", "PackCo", "INV-PK-2",
                new BigDecimal("1050.00"), new BigDecimal("50.00"), ExpensePaymentMethod.UPI, null, manager.getId());
        assertThat(upiExpense.getCashSessionId()).isNull();

        // 4. Create real customer order -> Bill -> Manual CASH Payment inside this CashSession window
        DiningArea area = tableManagementService.createArea("Finance Hall-" + suffix, 1, manager.getId());
        DiningTable table = tableManagementService.createTable("FIN-T1", 4, area.getId(), manager.getId());
        MenuCategory category = menuManagementService.createCategory("Fin Mains-" + suffix, 1, manager.getId());
        MenuItem thali = menuManagementService.createItem(new MenuManagementService.SaveMenuItemCommand(
                category.getId(), "Executive Thali", "Special lunch",
                new BigDecimal("1000.00"), DietaryTag.VEG, null, true), null, manager.getId());
        var openedTable = tableSessionService.openSession(table.getId(), table.getTableCode(), manager.getId());
        var joined = tableSessionService.joinTable(table.getId(), openedTable.rawJoinCode());
        cartService.addItem(openedTable.session().getId(), thali.getId(), 1, null);
        orderPlacementService.placeOrderFromCart(
                openedTable.session().getId(), joined.customerSession().getId(), "fin-ord-" + suffix, null);
        Bill bill = billService.getOrCalculateForSession(openedTable.session().getId());
        BigDecimal cashCollected = bill.getTotalAmount();
        paymentService.recordManualCashPayment(bill.getId(), cashCollected, morningCashier.getId());

        // 5. Close & Reconcile Cash Drawer (short by INR 50.00 -> negative variance -50.00)
        BigDecimal expectedClosing = new BigDecimal("2000.00").add(cashCollected).subtract(new BigDecimal("450.00"));
        BigDecimal countedClosing = expectedClosing.subtract(new BigDecimal("50.00"));
        CashSession closedSession = cashDrawerService.closeSession(
                openSession.getId(), countedClosing, "INR 50 loose change variance", manager.getId(), openSession.getVersion());

        assertThat(closedSession.getStatus()).isEqualTo(CashSessionStatus.CLOSED);
        assertThat(closedSession.getExpectedCashSales()).isEqualByComparingTo(cashCollected);
        assertThat(closedSession.getCashExpensesPaid()).isEqualByComparingTo("450.00");
        assertThat(closedSession.getExpectedClosingCash()).isEqualByComparingTo(expectedClosing);
        assertThat(closedSession.getActualClosingCash()).isEqualByComparingTo(countedClosing);
        assertThat(closedSession.getVarianceAmount()).isEqualByComparingTo("-50.00");

        // 6. Handover shift to evening cashier -> morning shift HANDED_OVER, evening shift ACTIVE
        StaffShiftService.HandoverResult handover = staffShiftService.handoverShift(
                activeShift.getId(), eveningCashier.getId(), "Drawer closed; handed key to Neha",
                null, true, manager.getId());
        assertThat(handover.closedShift().getStatus()).isEqualTo(ShiftStatus.HANDED_OVER);
        assertThat(handover.closedShift().getHandoverToStaffId()).isEqualTo(eveningCashier.getId());
        assertThat(handover.successorShift()).isNotNull();
        assertThat(handover.successorShift().getStatus()).isEqualTo(ShiftStatus.ACTIVE);

        // 7. Verify FR-039 Accounting & Tax CSV Exports + formula neutralization
        String salesCsv = accountingExportService.exportSalesAndTaxCsv(todayIst, todayIst);
        assertThat(salesCsv).contains("Bill ID,Public Ref,Status,");
        assertThat(salesCsv).contains(bill.getPublicId().toString());

        String expensesCsv = accountingExportService.exportExpensesCsv(todayIst, todayIst);
        assertThat(expensesCsv).contains(drawerExpense.getExpenseNumber());
        assertThat(expensesCsv).contains("'=1+1 packaging formula check");

        String cashCsv = accountingExportService.exportCashSessionsCsv(todayIst, todayIst);
        assertThat(cashCsv).contains(closedSession.getSessionCode());
        assertThat(cashCsv).contains(",-50.00\n");

        String shiftsCsv = accountingExportService.exportStaffShiftsCsv(todayIst, todayIst);
        assertThat(shiftsCsv).contains("HANDED_OVER");
        assertThat(shiftsCsv).contains("Amit Patel");
        assertThat(shiftsCsv).contains("Neha Joshi");

        // 8. Verify immutable AuditEvents
        assertThat(auditQueryService.search("CashSession", "CASH_SESSION_CLOSED", null, 0, 10).events()).isNotEmpty();
        assertThat(auditQueryService.search("Expense", "EXPENSE_RECORDED", null, 0, 10).events()).isNotEmpty();
        assertThat(auditQueryService.search("StaffShift", "STAFF_SHIFT_HANDED_OVER", null, 0, 10).events()).isNotEmpty();
    }
}

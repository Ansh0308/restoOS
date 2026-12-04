package com.restoos.erp.expenses.service;

import com.restoos.erp.expenses.domain.CashSession;
import com.restoos.erp.expenses.domain.Expense;
import com.restoos.erp.expenses.repository.CashSessionRepository;
import com.restoos.erp.expenses.repository.ExpenseRepository;
import com.restoos.erp.staffshifts.domain.StaffShift;
import com.restoos.erp.staffshifts.repository.StaffShiftRepository;
import com.restoos.identity.domain.StaffUser;
import com.restoos.identity.repository.StaffUserRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Accounting & tax CSV export service with formula-injection neutralization (FR-039, TST-EXP-001).
 */
@Service
@Transactional(readOnly = true)
public class AccountingExportService {

    private static final DateTimeFormatter TS_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final JdbcTemplate jdbcTemplate;
    private final ExpenseRepository expenseRepository;
    private final CashSessionRepository cashSessionRepository;
    private final StaffShiftRepository staffShiftRepository;
    private final StaffUserRepository staffUserRepository;

    public AccountingExportService(
            JdbcTemplate jdbcTemplate,
            ExpenseRepository expenseRepository,
            CashSessionRepository cashSessionRepository,
            StaffShiftRepository staffShiftRepository,
            StaffUserRepository staffUserRepository
    ) {
        this.jdbcTemplate = jdbcTemplate;
        this.expenseRepository = expenseRepository;
        this.cashSessionRepository = cashSessionRepository;
        this.staffShiftRepository = staffShiftRepository;
        this.staffUserRepository = staffUserRepository;
    }

    public String exportSalesAndTaxCsv(LocalDate fromDate, LocalDate toDate) {
        ZoneId zone = resolveZone();
        LocalDate end = toDate != null ? toDate : LocalDate.now(zone);
        LocalDate start = fromDate != null ? fromDate : end.minusDays(29);
        Timestamp fromTs = Timestamp.from(start.atStartOfDay(zone).toInstant());
        Timestamp toTs = Timestamp.from(end.plusDays(1).atStartOfDay(zone).toInstant());

        StringBuilder sb = new StringBuilder();
        sb.append("Bill ID,Public Ref,Status,Created At (").append(zone.getId()).append("),Paid At (")
                .append(zone.getId()).append("),Subtotal (INR),Discount (INR),Tax (INR),Service Charge (INR),Rounding (INR),Total (INR)\n");

        jdbcTemplate.query("""
                SELECT id, public_id, status, created_at, paid_at,
                       subtotal, discount_amount, tax_amount, service_charge, rounding_adjustment, total_amount
                FROM bills
                WHERE created_at >= ? AND created_at < ?
                ORDER BY created_at DESC, id DESC
                """, rs -> {
            appendRow(sb,
                    String.valueOf(rs.getLong("id")),
                    rs.getString("public_id"),
                    rs.getString("status"),
                    formatTs(rs.getTimestamp("created_at"), zone),
                    formatTs(rs.getTimestamp("paid_at"), zone),
                    formatMoney(rs.getBigDecimal("subtotal")),
                    formatMoney(rs.getBigDecimal("discount_amount")),
                    formatMoney(rs.getBigDecimal("tax_amount")),
                    formatMoney(rs.getBigDecimal("service_charge")),
                    formatMoney(rs.getBigDecimal("rounding_adjustment")),
                    formatMoney(rs.getBigDecimal("total_amount"))
            );
        }, fromTs, toTs);
        return sb.toString();
    }

    public String exportExpensesCsv(LocalDate fromDate, LocalDate toDate) {
        ZoneId zone = resolveZone();
        LocalDate end = toDate != null ? toDate : LocalDate.now(zone);
        LocalDate start = fromDate != null ? fromDate : end.minusDays(29);
        List<Expense> expenses = expenseRepository.findByExpenseDateBetweenOrderByExpenseDateDescIdDesc(start, end);

        StringBuilder sb = new StringBuilder();
        sb.append("Expense Number,Date,Category,Description,Vendor,Invoice Reference,Payment Method,Tax (INR),Amount (INR),Cash Session ID\n");
        for (Expense expense : expenses) {
            appendRow(sb,
                    expense.getExpenseNumber(),
                    expense.getExpenseDate().toString(),
                    expense.getCategory().name(),
                    expense.getDescription(),
                    expense.getVendorName(),
                    expense.getInvoiceReference(),
                    expense.getPaymentMethod().name(),
                    formatMoney(expense.getTaxAmount()),
                    formatMoney(expense.getAmount()),
                    expense.getCashSessionId() != null ? String.valueOf(expense.getCashSessionId()) : ""
            );
        }
        return sb.toString();
    }

    public String exportCashSessionsCsv(LocalDate fromDate, LocalDate toDate) {
        ZoneId zone = resolveZone();
        LocalDate end = toDate != null ? toDate : LocalDate.now(zone);
        LocalDate start = fromDate != null ? fromDate : end.minusDays(29);
        Instant fromInstant = start.atStartOfDay(zone).toInstant();
        Instant toInstant = end.plusDays(1).atStartOfDay(zone).toInstant();
        List<CashSession> sessions = cashSessionRepository.findByOpenedAtBetweenOrderByOpenedAtDesc(fromInstant, toInstant);

        StringBuilder sb = new StringBuilder();
        sb.append("Session Code,Register,Status,Opened At (").append(zone.getId()).append("),Closed At (")
                .append(zone.getId()).append("),Opening Float (INR),Expected Cash Sales (INR),Cash Expenses (INR),Expected Closing (INR),Actual Closing (INR),Variance (INR)\n");
        for (CashSession s : sessions) {
            appendRow(sb,
                    s.getSessionCode(),
                    s.getRegisterName(),
                    s.getStatus().name(),
                    formatInstant(s.getOpenedAt(), zone),
                    formatInstant(s.getClosedAt(), zone),
                    formatMoney(s.getOpeningFloat()),
                    formatMoney(s.getExpectedCashSales()),
                    formatMoney(s.getCashExpensesPaid()),
                    formatMoney(s.getExpectedClosingCash()),
                    formatMoney(s.getActualClosingCash()),
                    formatMoney(s.getVarianceAmount())
            );
        }
        return sb.toString();
    }

    public String exportStaffShiftsCsv(LocalDate fromDate, LocalDate toDate) {
        ZoneId zone = resolveZone();
        LocalDate end = toDate != null ? toDate : LocalDate.now(zone);
        LocalDate start = fromDate != null ? fromDate : end.minusDays(29);
        List<StaffShift> shifts = staffShiftRepository.findByShiftDateBetweenOrderByShiftDateDescIdDesc(start, end);
        Map<Long, StaffUser> staffMap = staffUserRepository.findAll().stream()
                .collect(Collectors.toMap(StaffUser::getId, u -> u, (a, b) -> a));

        StringBuilder sb = new StringBuilder();
        sb.append("Shift ID,Staff Username,Staff Name,Role,Shift Date,Label,Status,Clock In (")
                .append(zone.getId()).append("),Clock Out (").append(zone.getId())
                .append("),Worked Minutes,Handover To,Handover Notes\n");
        for (StaffShift shift : shifts) {
            StaffUser staff = staffMap.get(shift.getStaffUserId());
            StaffUser handoverTarget = shift.getHandoverToStaffId() != null
                    ? staffMap.get(shift.getHandoverToStaffId())
                    : null;
            appendRow(sb,
                    String.valueOf(shift.getId()),
                    staff != null ? staff.getUsername() : "",
                    staff != null ? staff.getFullName() : "",
                    staff != null ? staff.getRole().name() : "",
                    shift.getShiftDate().toString(),
                    shift.getShiftLabel(),
                    shift.getStatus().name(),
                    formatInstant(shift.getClockInAt(), zone),
                    formatInstant(shift.getClockOutAt(), zone),
                    shift.getWorkedMinutes() != null ? String.valueOf(shift.getWorkedMinutes()) : "",
                    handoverTarget != null ? handoverTarget.getFullName() : "",
                    shift.getHandoverNotes()
            );
        }
        return sb.toString();
    }

    private ZoneId resolveZone() {
        try {
            List<String> rows = jdbcTemplate.queryForList(
                    "SELECT timezone FROM restaurant_profiles WHERE singleton_key = 1", String.class);
            if (!rows.isEmpty() && rows.getFirst() != null && !rows.getFirst().isBlank()) {
                return ZoneId.of(rows.getFirst());
            }
        } catch (Exception ignored) {
        }
        return ZoneId.of("Asia/Kolkata");
    }

    private static String formatTs(Timestamp ts, ZoneId zone) {
        return ts == null ? "" : formatInstant(ts.toInstant(), zone);
    }

    private static String formatInstant(Instant instant, ZoneId zone) {
        return instant == null ? "" : TS_FORMAT.format(instant.atZone(zone));
    }

    private static String formatMoney(BigDecimal value) {
        return value == null ? "" : value.toPlainString();
    }

    private static void appendRow(StringBuilder sb, String... cells) {
        for (int i = 0; i < cells.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(escapeCsv(cells[i]));
        }
        sb.append('\n');
    }

    /**
     * RFC-4180 CSV quoting with CWE-1236 formula-injection neutralization for non-numeric strings.
     */
    static String escapeCsv(String raw) {
        if (raw == null) {
            return "";
        }
        String value = raw;
        if (!value.isEmpty() && !value.matches("^-?[0-9]+(\\.[0-9]+)?$")) {
            char first = value.charAt(0);
            if (first == '=' || first == '+' || first == '-' || first == '@' || first == '\t' || first == '\r') {
                value = "'" + value;
            }
        }
        boolean needsQuotes = value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r");
        if (!needsQuotes) {
            return value;
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}

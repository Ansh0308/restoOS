package com.restoos.erp.expenses.web;

import com.restoos.erp.expenses.domain.CashSession;
import com.restoos.erp.expenses.domain.Expense;
import com.restoos.erp.expenses.domain.ExpenseCategory;
import com.restoos.erp.expenses.domain.ExpensePaymentMethod;
import com.restoos.erp.expenses.service.AccountingExportService;
import com.restoos.erp.expenses.service.CashDrawerService;
import com.restoos.erp.expenses.service.ExpenseService;
import com.restoos.erp.staffshifts.domain.StaffShift;
import com.restoos.erp.staffshifts.service.StaffShiftService;
import com.restoos.identity.domain.StaffUser;
import com.restoos.identity.service.StaffPrincipal;
import com.restoos.shared.domain.DomainException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Phase 3 ERP Expenses, Cash Drawer Reconciliation, Staff Shifts & Accounting CSV Exports (FR-036, FR-039).
 */
@Controller
@PreAuthorize("hasAnyRole('OWNER', 'MANAGER')")
public class ErpFinanceController {

    private final CashDrawerService cashDrawerService;
    private final ExpenseService expenseService;
    private final StaffShiftService staffShiftService;
    private final AccountingExportService accountingExportService;

    public ErpFinanceController(
            CashDrawerService cashDrawerService,
            ExpenseService expenseService,
            StaffShiftService staffShiftService,
            AccountingExportService accountingExportService
    ) {
        this.cashDrawerService = cashDrawerService;
        this.expenseService = expenseService;
        this.staffShiftService = staffShiftService;
        this.accountingExportService = accountingExportService;
    }

    @GetMapping("/admin/erp/finance")
    public String financeDashboard(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            Model model,
            @AuthenticationPrincipal StaffPrincipal principal
    ) {
        CashSession openSession = cashDrawerService.findOpenSession("MAIN_COUNTER").orElse(null);
        CashDrawerService.CashSessionLiveSummary openSummary = openSession != null
                ? cashDrawerService.getLiveSummary(openSession.getId())
                : null;
        List<StaffUser> staffMembers = staffShiftService.listStaffMembers();
        Map<Long, String> staffNames = staffMembers.stream()
                .collect(Collectors.toMap(StaffUser::getId, StaffUser::getFullName, (a, b) -> a));

        model.addAttribute("openCashSession", openSession);
        model.addAttribute("openCashSummary", openSummary);
        model.addAttribute("cashSessions", cashDrawerService.listSessions());
        model.addAttribute("expenses", expenseService.listExpenses(fromDate, toDate));
        model.addAttribute("shifts", staffShiftService.listShifts(fromDate, toDate));
        model.addAttribute("staffMembers", staffMembers);
        model.addAttribute("staffNames", staffNames);
        model.addAttribute("expenseCategories", ExpenseCategory.values());
        model.addAttribute("paymentMethods", ExpensePaymentMethod.values());
        model.addAttribute("staffName", principal != null ? principal.getFullName() : "Owner");
        model.addAttribute("roleLabel", principal != null ? principal.getRole().getDisplayName() : "Finance");
        return "erp/finance/dashboard";
    }

    @PostMapping("/admin/erp/finance/cash/open")
    public String openCashDrawerForm(
            @RequestParam(defaultValue = "MAIN_COUNTER") String registerName,
            @RequestParam BigDecimal openingFloat,
            @AuthenticationPrincipal StaffPrincipal principal,
            RedirectAttributes redirectAttributes
    ) {
        try {
            CashSession opened = cashDrawerService.openSession(registerName, openingFloat, resolveStaffId(principal));
            redirectAttributes.addFlashAttribute("successMessage",
                    "Opened cash drawer " + opened.getSessionCode() + " with INR " + opened.getOpeningFloat());
        } catch (DomainException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/erp/finance";
    }

    @PostMapping("/admin/erp/finance/cash/{sessionId}/close")
    public String closeCashDrawerForm(
            @PathVariable Long sessionId,
            @RequestParam BigDecimal actualClosingCash,
            @RequestParam(required = false) String closingNotes,
            @RequestParam(required = false) Long version,
            @AuthenticationPrincipal StaffPrincipal principal,
            RedirectAttributes redirectAttributes
    ) {
        try {
            CashSession closed = cashDrawerService.closeSession(
                    sessionId, actualClosingCash, closingNotes, resolveStaffId(principal), version);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Closed cash drawer " + closed.getSessionCode() + " (Variance: INR " + closed.getVarianceAmount() + ")");
        } catch (DomainException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/erp/finance";
    }

    @PostMapping("/admin/erp/finance/expenses")
    public String recordExpenseForm(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate expenseDate,
            @RequestParam ExpenseCategory category,
            @RequestParam String description,
            @RequestParam(required = false) String vendorName,
            @RequestParam(required = false) String invoiceReference,
            @RequestParam BigDecimal amount,
            @RequestParam(defaultValue = "0.00") BigDecimal taxAmount,
            @RequestParam ExpensePaymentMethod paymentMethod,
            @AuthenticationPrincipal StaffPrincipal principal,
            RedirectAttributes redirectAttributes
    ) {
        try {
            Expense saved = expenseService.recordExpense(
                    expenseDate, category, description, vendorName, invoiceReference,
                    amount, taxAmount, paymentMethod, null, resolveStaffId(principal));
            redirectAttributes.addFlashAttribute("successMessage",
                    "Recorded expense " + saved.getExpenseNumber() + " (INR " + saved.getAmount() + ")");
        } catch (DomainException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/erp/finance";
    }

    @PostMapping("/admin/erp/finance/shifts/clock-in")
    public String clockInForm(
            @RequestParam Long staffUserId,
            @RequestParam(defaultValue = "GENERAL") String shiftLabel,
            @AuthenticationPrincipal StaffPrincipal principal,
            RedirectAttributes redirectAttributes
    ) {
        try {
            Long openCashId = cashDrawerService.findOpenSession("MAIN_COUNTER").map(CashSession::getId).orElse(null);
            StaffShift shift = staffShiftService.clockInNow(staffUserId, shiftLabel, openCashId, resolveStaffId(principal));
            redirectAttributes.addFlashAttribute("successMessage", "Clocked in shift #" + shift.getId());
        } catch (DomainException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/erp/finance";
    }

    @PostMapping("/admin/erp/finance/shifts/{shiftId}/clock-out")
    public String clockOutForm(
            @PathVariable Long shiftId,
            @RequestParam(required = false) Long version,
            @AuthenticationPrincipal StaffPrincipal principal,
            RedirectAttributes redirectAttributes
    ) {
        try {
            staffShiftService.clockOut(shiftId, resolveStaffId(principal), version);
            redirectAttributes.addFlashAttribute("successMessage", "Completed shift #" + shiftId);
        } catch (DomainException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/erp/finance";
    }

    @PostMapping("/admin/erp/finance/shifts/{shiftId}/handover")
    public String handoverForm(
            @PathVariable Long shiftId,
            @RequestParam Long handoverToStaffId,
            @RequestParam(required = false) String handoverNotes,
            @RequestParam(defaultValue = "true") boolean startSuccessorShift,
            @AuthenticationPrincipal StaffPrincipal principal,
            RedirectAttributes redirectAttributes
    ) {
        try {
            Long openCashId = cashDrawerService.findOpenSession("MAIN_COUNTER").map(CashSession::getId).orElse(null);
            staffShiftService.handoverShift(
                    shiftId, handoverToStaffId, handoverNotes, openCashId, startSuccessorShift, resolveStaffId(principal));
            redirectAttributes.addFlashAttribute("successMessage", "Shift #" + shiftId + " handed over cleanly");
        } catch (DomainException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/erp/finance";
    }

    // --- FR-039 Owner-Only Accounting & Tax CSV Exports ---

    @GetMapping("/admin/erp/finance/exports/sales.csv")
    @PreAuthorize("hasRole('OWNER')")
    public ResponseEntity<byte[]> exportSalesCsv(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate
    ) {
        return csvResponse("restoos-sales-tax.csv", accountingExportService.exportSalesAndTaxCsv(fromDate, toDate));
    }

    @GetMapping("/admin/erp/finance/exports/expenses.csv")
    @PreAuthorize("hasRole('OWNER')")
    public ResponseEntity<byte[]> exportExpensesCsv(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate
    ) {
        return csvResponse("restoos-expenses.csv", accountingExportService.exportExpensesCsv(fromDate, toDate));
    }

    @GetMapping("/admin/erp/finance/exports/cash-sessions.csv")
    @PreAuthorize("hasRole('OWNER')")
    public ResponseEntity<byte[]> exportCashSessionsCsv(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate
    ) {
        return csvResponse("restoos-cash-sessions.csv", accountingExportService.exportCashSessionsCsv(fromDate, toDate));
    }

    @GetMapping("/admin/erp/finance/exports/shifts.csv")
    @PreAuthorize("hasRole('OWNER')")
    public ResponseEntity<byte[]> exportShiftsCsv(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate
    ) {
        return csvResponse("restoos-staff-shifts.csv", accountingExportService.exportStaffShiftsCsv(fromDate, toDate));
    }

    // --- JSON APIs ---

    @GetMapping("/api/erp/cash-sessions")
    @ResponseBody
    public List<CashSessionResponse> listCashSessionsApi() {
        return cashDrawerService.listSessions().stream().map(CashSessionResponse::from).toList();
    }

    @PostMapping("/api/erp/cash-sessions/open")
    @ResponseBody
    public ResponseEntity<CashSessionResponse> openCashSessionApi(
            @Valid @RequestBody OpenCashSessionRequest request,
            @AuthenticationPrincipal StaffPrincipal principal
    ) {
        CashSession opened = cashDrawerService.openSession(
                request.registerName(), request.openingFloat(), resolveStaffId(principal));
        return ResponseEntity.status(HttpStatus.CREATED).body(CashSessionResponse.from(opened));
    }

    @PostMapping("/api/erp/cash-sessions/{sessionId}/close")
    @ResponseBody
    public CashSessionResponse closeCashSessionApi(
            @PathVariable Long sessionId,
            @Valid @RequestBody CloseCashSessionRequest request,
            @AuthenticationPrincipal StaffPrincipal principal
    ) {
        return CashSessionResponse.from(cashDrawerService.closeSession(
                sessionId, request.actualClosingCash(), request.closingNotes(),
                resolveStaffId(principal), request.expectedVersion()));
    }

    @GetMapping("/api/erp/expenses")
    @ResponseBody
    public List<ExpenseResponse> listExpensesApi(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate
    ) {
        return expenseService.listExpenses(fromDate, toDate).stream().map(ExpenseResponse::from).toList();
    }

    @PostMapping("/api/erp/expenses")
    @ResponseBody
    public ResponseEntity<ExpenseResponse> recordExpenseApi(
            @Valid @RequestBody RecordExpenseRequest request,
            @AuthenticationPrincipal StaffPrincipal principal
    ) {
        Expense saved = expenseService.recordExpense(
                request.expenseDate(),
                request.category(),
                request.description(),
                request.vendorName(),
                request.invoiceReference(),
                request.amount(),
                request.taxAmount(),
                request.paymentMethod(),
                request.cashSessionId(),
                resolveStaffId(principal)
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(ExpenseResponse.from(saved));
    }

    @GetMapping("/api/erp/shifts")
    @ResponseBody
    public List<ShiftResponse> listShiftsApi(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate
    ) {
        return staffShiftService.listShifts(fromDate, toDate).stream().map(ShiftResponse::from).toList();
    }

    @PostMapping("/api/erp/shifts/clock-in")
    @ResponseBody
    public ResponseEntity<ShiftResponse> clockInApi(
            @Valid @RequestBody ClockInRequest request,
            @AuthenticationPrincipal StaffPrincipal principal
    ) {
        StaffShift saved = staffShiftService.clockInNow(
                request.staffUserId(), request.shiftLabel(), request.cashSessionId(), resolveStaffId(principal));
        return ResponseEntity.status(HttpStatus.CREATED).body(ShiftResponse.from(saved));
    }

    @PostMapping("/api/erp/shifts/{shiftId}/clock-out")
    @ResponseBody
    public ShiftResponse clockOutApi(
            @PathVariable Long shiftId,
            @RequestBody(required = false) ClockOutRequest request,
            @AuthenticationPrincipal StaffPrincipal principal
    ) {
        return ShiftResponse.from(staffShiftService.clockOut(
                shiftId, resolveStaffId(principal), request != null ? request.expectedVersion() : null));
    }

    @PostMapping("/api/erp/shifts/{shiftId}/handover")
    @ResponseBody
    public HandoverResponse handoverApi(
            @PathVariable Long shiftId,
            @Valid @RequestBody HandoverRequest request,
            @AuthenticationPrincipal StaffPrincipal principal
    ) {
        var result = staffShiftService.handoverShift(
                shiftId,
                request.handoverToStaffId(),
                request.handoverNotes(),
                request.cashSessionId(),
                request.startSuccessorShift(),
                resolveStaffId(principal)
        );
        return new HandoverResponse(
                ShiftResponse.from(result.closedShift()),
                result.successorShift() != null ? ShiftResponse.from(result.successorShift()) : null
        );
    }

    private static ResponseEntity<byte[]> csvResponse(String filename, String content) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(new MediaType("text", "csv", StandardCharsets.UTF_8));
        headers.setContentDisposition(ContentDisposition.attachment().filename(filename).build());
        return ResponseEntity.ok().headers(headers).body(content.getBytes(StandardCharsets.UTF_8));
    }

    private static Long resolveStaffId(StaffPrincipal principal) {
        return principal != null ? principal.getStaffId() : 1L;
    }

    public record OpenCashSessionRequest(
            @Size(max = 60) String registerName,
            @NotNull @DecimalMin("0.00") BigDecimal openingFloat
    ) {
    }

    public record CloseCashSessionRequest(
            @NotNull @DecimalMin("0.00") BigDecimal actualClosingCash,
            @Size(max = 500) String closingNotes,
            Long expectedVersion
    ) {
    }

    public record RecordExpenseRequest(
            LocalDate expenseDate,
            @NotNull ExpenseCategory category,
            @NotBlank @Size(max = 255) String description,
            @Size(max = 120) String vendorName,
            @Size(max = 80) String invoiceReference,
            @NotNull @DecimalMin("0.01") BigDecimal amount,
            BigDecimal taxAmount,
            @NotNull ExpensePaymentMethod paymentMethod,
            Long cashSessionId
    ) {
    }

    public record ClockInRequest(
            @NotNull Long staffUserId,
            @Size(max = 40) String shiftLabel,
            Long cashSessionId
    ) {
    }

    public record ClockOutRequest(Long expectedVersion) {
    }

    public record HandoverRequest(
            @NotNull Long handoverToStaffId,
            @Size(max = 500) String handoverNotes,
            Long cashSessionId,
            boolean startSuccessorShift
    ) {
    }

    public record CashSessionResponse(
            Long id, String sessionCode, String registerName, String status,
            BigDecimal openingFloat, BigDecimal expectedCashSales, BigDecimal cashExpensesPaid,
            BigDecimal expectedClosingCash, BigDecimal actualClosingCash, BigDecimal varianceAmount, Long version
    ) {
        static CashSessionResponse from(CashSession s) {
            return new CashSessionResponse(
                    s.getId(), s.getSessionCode(), s.getRegisterName(), s.getStatus().name(),
                    s.getOpeningFloat(), s.getExpectedCashSales(), s.getCashExpensesPaid(),
                    s.getExpectedClosingCash(), s.getActualClosingCash(), s.getVarianceAmount(), s.getVersion()
            );
        }
    }

    public record ExpenseResponse(
            Long id, String expenseNumber, LocalDate expenseDate, String category,
            String description, BigDecimal amount, BigDecimal taxAmount, String paymentMethod, Long cashSessionId
    ) {
        static ExpenseResponse from(Expense e) {
            return new ExpenseResponse(
                    e.getId(), e.getExpenseNumber(), e.getExpenseDate(), e.getCategory().name(),
                    e.getDescription(), e.getAmount(), e.getTaxAmount(), e.getPaymentMethod().name(), e.getCashSessionId()
            );
        }
    }

    public record ShiftResponse(
            Long id, Long staffUserId, LocalDate shiftDate, String shiftLabel,
            String status, Long workedMinutes, Long handoverToStaffId, Long cashSessionId, Long version
    ) {
        static ShiftResponse from(StaffShift s) {
            return new ShiftResponse(
                    s.getId(), s.getStaffUserId(), s.getShiftDate(), s.getShiftLabel(),
                    s.getStatus().name(), s.getWorkedMinutes(), s.getHandoverToStaffId(), s.getCashSessionId(), s.getVersion()
            );
        }
    }

    public record HandoverResponse(ShiftResponse closedShift, ShiftResponse successorShift) {
    }
}

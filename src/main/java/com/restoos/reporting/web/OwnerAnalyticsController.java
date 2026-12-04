package com.restoos.reporting.web;

import com.restoos.identity.service.StaffPrincipal;
import com.restoos.reporting.service.AnalyticsReportService;
import com.restoos.reporting.service.LiveOpsService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import java.time.LocalDate;

/**
 * Owner Dashboard (OWN-01) and Chart.js 4.x Analytics Reports (OWN-15..17, FR-025).
 */
@Controller
@PreAuthorize("hasAnyRole('OWNER', 'MANAGER')")
public class OwnerAnalyticsController {

    private final AnalyticsReportService analyticsReportService;
    private final LiveOpsService liveOpsService;

    public OwnerAnalyticsController(
            AnalyticsReportService analyticsReportService,
            LiveOpsService liveOpsService
    ) {
        this.analyticsReportService = analyticsReportService;
        this.liveOpsService = liveOpsService;
    }

    @GetMapping("/admin/dashboard")
    public String ownerDashboard(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            Model model,
            @AuthenticationPrincipal StaffPrincipal principal
    ) {
        populateCommon(from, to, model, principal);
        model.addAttribute("liveOps", liveOpsService.getSnapshot());
        return "reporting/dashboard";
    }

    @GetMapping("/admin/reports/sales")
    public String salesReport(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            Model model,
            @AuthenticationPrincipal StaffPrincipal principal
    ) {
        populateCommon(from, to, model, principal);
        return "reporting/reports-sales";
    }

    @GetMapping("/admin/reports/menu")
    public String menuReport(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            Model model,
            @AuthenticationPrincipal StaffPrincipal principal
    ) {
        populateCommon(from, to, model, principal);
        return "reporting/reports-menu";
    }

    @GetMapping("/admin/reports/operations")
    public String operationsReport(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            Model model,
            @AuthenticationPrincipal StaffPrincipal principal
    ) {
        populateCommon(from, to, model, principal);
        return "reporting/reports-operations";
    }

    @GetMapping("/api/admin/analytics/summary")
    @ResponseBody
    public ResponseEntity<AnalyticsReportService.AnalyticsSnapshot> analyticsSummaryApi(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        return ResponseEntity.ok(analyticsReportService.getReport(from, to));
    }

    private void populateCommon(
            LocalDate from,
            LocalDate to,
            Model model,
            StaffPrincipal principal
    ) {
        AnalyticsReportService.AnalyticsSnapshot report = analyticsReportService.getReport(from, to);
        model.addAttribute("report", report);
        model.addAttribute("staffName", principal != null ? principal.getFullName() : "Owner");
        model.addAttribute("roleLabel", principal != null ? principal.getRole().getDisplayName() : "Owner");
    }
}


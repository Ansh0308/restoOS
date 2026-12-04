package com.restoos.payment.web;

import com.restoos.billing.service.BillService;
import com.restoos.identity.service.StaffPrincipal;
import com.restoos.payment.service.PaymentService;
import com.restoos.restaurant.service.RestaurantProfileService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;

/**
 * Staff Payment & Reconciliation (OWN-13) and Refund Management (OWN-14).
 */
@Controller
public class AdminPaymentController {

    private final PaymentService paymentService;
    private final BillService billService;
    private final RestaurantProfileService restaurantProfileService;

    public AdminPaymentController(
            PaymentService paymentService,
            BillService billService,
            RestaurantProfileService restaurantProfileService
    ) {
        this.paymentService = paymentService;
        this.billService = billService;
        this.restaurantProfileService = restaurantProfileService;
    }

    @GetMapping("/admin/payments")
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER', 'CASHIER')")
    public String paymentsAndReconciliation(Model model, @AuthenticationPrincipal StaffPrincipal principal) {
        model.addAttribute("attempts", paymentService.listAllAttempts());
        model.addAttribute("conflicts", paymentService.listReconciliationConflicts());
        model.addAttribute("bills", billService.listAllBills());
        model.addAttribute("currency", restaurantProfileService.getOrCreateProfile().getCurrency());
        populateStaffHeader(model, principal);
        return "payment/admin-payments";
    }

    @PostMapping("/admin/bills/{billId}/cash-payment")
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER', 'CASHIER')")
    public String recordCashPayment(
            @PathVariable Long billId,
            @RequestParam BigDecimal amount,
            @AuthenticationPrincipal StaffPrincipal principal,
            RedirectAttributes redirectAttributes
    ) {
        paymentService.recordManualCashPayment(
                billId,
                amount,
                principal != null ? principal.getStaffId() : null
        );
        redirectAttributes.addFlashAttribute("successMessage",
                "Recorded full manual cash payment for Bill #" + billId);
        return "redirect:/admin/payments";
    }

    @GetMapping("/admin/refunds")
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER')")
    public String refundsPage(Model model, @AuthenticationPrincipal StaffPrincipal principal) {
        model.addAttribute("refunds", paymentService.listAllRefunds());
        model.addAttribute("attempts", paymentService.listAllAttempts());
        model.addAttribute("currency", restaurantProfileService.getOrCreateProfile().getCurrency());
        populateStaffHeader(model, principal);
        return "payment/admin-refunds";
    }

    @PostMapping("/admin/payments/{attemptId}/refund")
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER')")
    public String initiateRefund(
            @PathVariable Long attemptId,
            @RequestParam BigDecimal amount,
            @RequestParam String reason,
            @AuthenticationPrincipal StaffPrincipal principal,
            RedirectAttributes redirectAttributes
    ) {
        paymentService.initiateRefund(
                attemptId,
                amount,
                reason,
                principal != null ? principal.getStaffId() : 1L
        );
        redirectAttributes.addFlashAttribute("successMessage",
                "Initiated refund for PaymentAttempt #" + attemptId);
        return "redirect:/admin/refunds";
    }

    private void populateStaffHeader(Model model, StaffPrincipal principal) {
        model.addAttribute("staffName", principal != null ? principal.getFullName() : "Staff");
        model.addAttribute("roleLabel", principal != null ? principal.getRole().getDisplayName() : "Operations");
    }
}


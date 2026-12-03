package com.restoos.billing.web;

import com.restoos.billing.domain.Bill;
import com.restoos.billing.service.BillService;
import com.restoos.billing.service.StaffCancellationService;
import com.restoos.dining.domain.TableSession;
import com.restoos.dining.service.TableSessionService;
import com.restoos.identity.service.StaffPrincipal;
import com.restoos.restaurant.domain.RestaurantProfile;
import com.restoos.restaurant.service.RestaurantProfileService;
import com.restoos.shared.contract.OrderContract;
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
import java.util.List;

/**
 * Staff/Owner basic order view (OWN-11), combined billing management (OWN-12),
 * and browser-printable receipt (OWN-20).
 */
@Controller
public class AdminBillingAndOrderController {

    private final BillService billService;
    private final StaffCancellationService staffCancellationService;
    private final OrderContract orderContract;
    private final TableSessionService tableSessionService;
    private final RestaurantProfileService restaurantProfileService;

    public AdminBillingAndOrderController(
            BillService billService,
            StaffCancellationService staffCancellationService,
            OrderContract orderContract,
            TableSessionService tableSessionService,
            RestaurantProfileService restaurantProfileService
    ) {
        this.billService = billService;
        this.staffCancellationService = staffCancellationService;
        this.orderContract = orderContract;
        this.tableSessionService = tableSessionService;
        this.restaurantProfileService = restaurantProfileService;
    }

    @GetMapping("/admin/orders")
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER')")
    public String adminOrders(Model model, @AuthenticationPrincipal StaffPrincipal principal) {
        List<TableSession> activeSessions = tableSessionService.listActiveSessions();
        List<SessionOrdersView> sessionOrders = activeSessions.stream()
                .map(s -> new SessionOrdersView(s.getId(), s.getTableCode(), s.getStatus().name(),
                        orderContract.findOrdersBySession(s.getId())))
                .toList();

        model.addAttribute("sessionOrders", sessionOrders);
        populateStaffHeader(model, principal);
        return "billing/admin-orders";
    }

    @PostMapping("/admin/orders/{orderId}/cancel")
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER')")
    public String cancelOrder(
            @PathVariable Long orderId,
            @RequestParam String reason,
            @AuthenticationPrincipal StaffPrincipal principal,
            RedirectAttributes redirectAttributes
    ) {
        StaffCancellationService.CancellationResult result = staffCancellationService.cancelOrderAndRecalculateBill(
                orderId,
                principal != null ? principal.getStaffId() : null,
                reason
        );
        redirectAttributes.addFlashAttribute("successMessage",
                "Cancelled Order #" + orderId + " and recalculated Bill #"
                        + result.recalculatedBill().getId()
                        + " (" + result.recalculatedBill().getStatus() + ")");
        return "redirect:/admin/orders";
    }

    @GetMapping("/admin/bills")
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER', 'CASHIER')")
    public String adminBills(Model model, @AuthenticationPrincipal StaffPrincipal principal) {
        RestaurantProfile profile = restaurantProfileService.getOrCreateProfile();
        model.addAttribute("bills", billService.listAllBills());
        model.addAttribute("currency", profile.getCurrency());
        populateStaffHeader(model, principal);
        return "billing/admin-bills";
    }

    @PostMapping("/admin/bills/session/{tableSessionId}/recalculate")
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER', 'CASHIER')")
    public String recalculateBill(
            @PathVariable Long tableSessionId,
            @RequestParam(defaultValue = "0.00") BigDecimal discountAmount,
            @AuthenticationPrincipal StaffPrincipal principal,
            RedirectAttributes redirectAttributes
    ) {
        Bill updated = billService.recalculateForSession(
                tableSessionId,
                discountAmount,
                principal != null ? principal.getStaffId() : null
        );
        redirectAttributes.addFlashAttribute("successMessage",
                "Recalculated Bill #" + updated.getId() + " (v" + updated.getBillVersion()
                        + ", Total: " + updated.getTotalAmount() + ")");
        return "redirect:/admin/bills";
    }

    @GetMapping("/staff/bills/{id}/receipt")
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER', 'CASHIER')")
    public String printableReceipt(
            @PathVariable Long id,
            Model model,
            @AuthenticationPrincipal StaffPrincipal principal
    ) {
        Bill bill = billService.getBillById(id);
        RestaurantProfile profile = restaurantProfileService.getOrCreateProfile();
        model.addAttribute("bill", bill);
        model.addAttribute("profile", profile);
        populateStaffHeader(model, principal);
        return "billing/receipt";
    }

    private void populateStaffHeader(Model model, StaffPrincipal principal) {
        model.addAttribute("staffName", principal != null ? principal.getFullName() : "Staff");
        model.addAttribute("roleLabel", principal != null ? principal.getRole().getDisplayName() : "Operations");
    }

    public record SessionOrdersView(
            Long tableSessionId,
            String tableCode,
            String sessionStatus,
            List<OrderContract.OrderView> orders
    ) {
    }
}


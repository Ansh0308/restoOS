package com.restoos.payment.web;

import com.restoos.billing.domain.Bill;
import com.restoos.billing.domain.BillStatus;
import com.restoos.billing.service.BillService;
import com.restoos.dining.service.TableSessionService;
import com.restoos.dining.web.CustomerDiningController;
import com.restoos.payment.RazorpayProperties;
import com.restoos.payment.domain.PaymentAttempt;
import com.restoos.payment.service.PaymentService;
import com.restoos.restaurant.domain.RestaurantProfile;
import com.restoos.restaurant.service.RestaurantProfileService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

import java.util.Optional;

/**
 * Customer Razorpay checkout/status (CUS-09) and verified paid receipt (CUS-10).
 */
@Controller
public class CustomerPaymentController {

    private final TableSessionService sessionService;
    private final PaymentService paymentService;
    private final BillService billService;
    private final RestaurantProfileService restaurantProfileService;
    private final RazorpayProperties razorpayProperties;

    public CustomerPaymentController(
            TableSessionService sessionService,
            PaymentService paymentService,
            BillService billService,
            RestaurantProfileService restaurantProfileService,
            RazorpayProperties razorpayProperties
    ) {
        this.sessionService = sessionService;
        this.paymentService = paymentService;
        this.billService = billService;
        this.restaurantProfileService = restaurantProfileService;
        this.razorpayProperties = razorpayProperties;
    }

    @PostMapping("/customer/bill/pay")
    public String initiatePay(
            @CookieValue(name = CustomerDiningController.CUSTOMER_COOKIE_NAME, required = false) String customerToken,
            Model model,
            HttpServletResponse response
    ) {
        Optional<TableSessionService.CustomerSessionContext> customerOpt =
                sessionService.resolveActiveCustomer(customerToken);
        if (customerOpt.isEmpty()) {
            response.setStatus(HttpStatus.UNAUTHORIZED.value());
            model.addAttribute("blockTitle", "Dining Session Required");
            model.addAttribute("blockMessage", "Please scan your table QR and join before paying.");
            model.addAttribute("tableLabel", "Guest");
            return "dining/customer-blocked";
        }

        PaymentAttempt attempt = paymentService.initiateOnlinePayment(customerOpt.get().tableSessionId());
        return "redirect:/customer/payment/" + attempt.getId();
    }

    @GetMapping("/customer/payment/{attemptId}")
    public String paymentStatus(
            @PathVariable Long attemptId,
            @CookieValue(name = CustomerDiningController.CUSTOMER_COOKIE_NAME, required = false) String customerToken,
            Model model,
            HttpServletResponse response
    ) {
        Optional<TableSessionService.CustomerSessionContext> customerOpt =
                sessionService.resolveActiveCustomer(customerToken);
        if (customerOpt.isEmpty()) {
            response.setStatus(HttpStatus.UNAUTHORIZED.value());
            model.addAttribute("blockTitle", "Dining Session Required");
            model.addAttribute("blockMessage", "Session closed or unavailable.");
            model.addAttribute("tableLabel", "Guest");
            return "dining/customer-blocked";
        }

        TableSessionService.CustomerSessionContext ctx = customerOpt.get();
        PaymentAttempt attempt = paymentService.getAttempt(attemptId);
        Bill bill = billService.getBillById(attempt.getBillId());
        if (!bill.getTableSessionId().equals(ctx.tableSessionId())) {
            response.setStatus(HttpStatus.FORBIDDEN.value());
            model.addAttribute("blockTitle", "Access Denied");
            model.addAttribute("blockMessage", "This payment belongs to a different table session.");
            model.addAttribute("tableLabel", "Table " + ctx.tableCode());
            return "dining/customer-blocked";
        }

        RestaurantProfile profile = restaurantProfileService.getOrCreateProfile();
        model.addAttribute("restaurantName", profile.getName());
        model.addAttribute("tableLabel", "Table " + ctx.tableCode());
        model.addAttribute("currency", profile.getCurrency());
        model.addAttribute("attempt", attempt);
        model.addAttribute("bill", bill);
        model.addAttribute("testMode", !razorpayProperties.isEnabled()
                || razorpayProperties.getKeyId().startsWith("rzp_test_"));
        return "payment/customer-payment";
    }

    @GetMapping("/customer/receipt")
    public String customerReceipt(
            @CookieValue(name = CustomerDiningController.CUSTOMER_COOKIE_NAME, required = false) String customerToken,
            Model model,
            HttpServletResponse response
    ) {
        Optional<TableSessionService.CustomerSessionContext> customerOpt =
                sessionService.resolveActiveCustomer(customerToken);
        if (customerOpt.isEmpty()) {
            response.setStatus(HttpStatus.UNAUTHORIZED.value());
            model.addAttribute("blockTitle", "Session Closed");
            model.addAttribute("blockMessage", "This dining session has closed. Please request a printed receipt from staff.");
            model.addAttribute("tableLabel", "Guest");
            return "dining/customer-blocked";
        }

        TableSessionService.CustomerSessionContext ctx = customerOpt.get();
        Bill bill = billService.getOrCalculateForSession(ctx.tableSessionId());
        if (bill.getStatus() != BillStatus.PAID && bill.getStatus() != BillStatus.SETTLED_ZERO) {
            return "redirect:/customer/bill";
        }

        RestaurantProfile profile = restaurantProfileService.getOrCreateProfile();
        model.addAttribute("bill", bill);
        model.addAttribute("profile", profile);
        return "billing/receipt";
    }
}


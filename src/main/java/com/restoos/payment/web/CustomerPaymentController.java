package com.restoos.payment.web;

import com.restoos.billing.domain.Bill;
import com.restoos.billing.domain.BillStatus;
import com.restoos.billing.service.BillService;
import com.restoos.dining.service.TableSessionService;
import com.restoos.dining.web.CustomerDiningController;
import com.restoos.payment.MockPaymentGateway;
import com.restoos.payment.RazorpayProperties;
import com.restoos.payment.domain.PaymentAttempt;
import com.restoos.payment.service.PaymentService;
import com.restoos.restaurant.domain.RestaurantProfile;
import com.restoos.restaurant.service.RestaurantProfileService;
import com.restoos.shared.domain.DomainException;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.UUID;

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
        model.addAttribute("razorpayEnabled", razorpayProperties.isEnabled());
        model.addAttribute("razorpayKeyId", razorpayProperties.getKeyId());
        model.addAttribute("testMode", !razorpayProperties.isEnabled()
                || razorpayProperties.getKeyId().startsWith("rzp_test_"));
        return "payment/customer-payment";
    }

    @PostMapping("/customer/payment/{attemptId}/simulate-mock")
    public String simulateMockSuccess(
            @PathVariable Long attemptId,
            @CookieValue(name = CustomerDiningController.CUSTOMER_COOKIE_NAME, required = false) String customerToken
    ) {
        if (razorpayProperties.isEnabled()) {
            throw DomainException.forbidden("MOCK_DISABLED", "Simulated payment is disabled when Razorpay is enabled.");
        }
        TableSessionService.CustomerSessionContext ctx = sessionService.resolveActiveCustomer(customerToken)
                .orElseThrow(() -> DomainException.unauthorized("SESSION_REQUIRED", "Active customer session required."));
        PaymentAttempt attempt = paymentService.getAttempt(attemptId);
        Bill bill = billService.getBillById(attempt.getBillId());
        if (!bill.getTableSessionId().equals(ctx.tableSessionId())) {
            throw DomainException.forbidden("SESSION_MISMATCH", "Payment belongs to a different table session.");
        }
        long amountPaise = attempt.getAmount().multiply(new BigDecimal("100")).longValue();
        String eventId = "evt_mock_" + UUID.randomUUID().toString().substring(0, 12);
        String paymentId = "pay_mock_" + UUID.randomUUID().toString().substring(0, 12);
        String payload = """
                {"event":"payment.captured","payload":{"payment":{"entity":{"id":"%s","order_id":"%s","amount":%d,"currency":"INR"}}}}
                """.formatted(paymentId, attempt.getGatewayOrderId(), amountPaise);
        byte[] raw = payload.getBytes(StandardCharsets.UTF_8);
        String sig = MockPaymentGateway.computeHmacSha256Hex(raw, MockPaymentGateway.MOCK_WEBHOOK_SECRET);
        paymentService.processWebhook("MOCK", eventId, "payment.captured", raw, sig);
        return "redirect:/customer/payment/" + attemptId;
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


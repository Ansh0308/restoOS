package com.restoos.billing.web;

import com.restoos.billing.domain.Bill;
import com.restoos.billing.service.BillService;
import com.restoos.dining.service.TableSessionService;
import com.restoos.dining.web.CustomerDiningController;
import com.restoos.restaurant.domain.RestaurantProfile;
import com.restoos.restaurant.service.RestaurantProfileService;
import com.restoos.shared.domain.DomainException;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * Customer combined bill view (CUS-08, FR-017).
 */
@Controller
public class CustomerBillController {

    private final TableSessionService sessionService;
    private final BillService billService;
    private final RestaurantProfileService restaurantProfileService;

    public CustomerBillController(
            TableSessionService sessionService,
            BillService billService,
            RestaurantProfileService restaurantProfileService
    ) {
        this.sessionService = sessionService;
        this.billService = billService;
        this.restaurantProfileService = restaurantProfileService;
    }

    @GetMapping("/customer/bill")
    public String customerBillPage(
            @CookieValue(name = CustomerDiningController.CUSTOMER_COOKIE_NAME, required = false) String customerToken,
            Model model,
            HttpServletResponse response
    ) {
        Optional<TableSessionService.CustomerSessionContext> customerOpt =
                sessionService.resolveActiveCustomer(customerToken);
        if (customerOpt.isEmpty()) {
            response.setStatus(HttpStatus.UNAUTHORIZED.value());
            model.addAttribute("blockTitle", "Dining Session Required");
            model.addAttribute("blockMessage", "Please scan your table QR and enter the 15-minute joining code.");
            model.addAttribute("tableLabel", "Guest");
            return "dining/customer-blocked";
        }

        TableSessionService.CustomerSessionContext ctx = customerOpt.get();
        Bill bill = billService.getOrCalculateForSession(ctx.tableSessionId());
        RestaurantProfile profile = restaurantProfileService.getOrCreateProfile();

        model.addAttribute("restaurantName", profile.getName());
        model.addAttribute("currency", profile.getCurrency());
        model.addAttribute("tableLabel", "Table " + ctx.tableCode());
        model.addAttribute("bill", bill);
        return "billing/customer-bill";
    }

    @GetMapping("/api/customer/bill")
    @ResponseBody
    public ResponseEntity<BillSummaryResponse> customerBillApi(
            @CookieValue(name = CustomerDiningController.CUSTOMER_COOKIE_NAME, required = false) String customerToken
    ) {
        TableSessionService.CustomerSessionContext ctx = sessionService.resolveActiveCustomer(customerToken)
                .orElseThrow(() -> DomainException.unauthorized("CUSTOMER_SESSION_REQUIRED",
                        "Active customer dining session cookie required."));

        Bill bill = billService.getOrCalculateForSession(ctx.tableSessionId());
        List<BillLineDto> lineDtos = bill.getLines().stream()
                .map(l -> new BillLineDto(l.getOrderId(), l.getDescription(), l.getQuantity(), l.getUnitPrice(), l.getLineTotal()))
                .toList();

        return ResponseEntity.ok(new BillSummaryResponse(
                bill.getId(),
                bill.getTableSessionId(),
                bill.getStatus().name(),
                bill.getSubtotal(),
                bill.getDiscountAmount(),
                bill.getServiceCharge(),
                bill.getTaxAmount(),
                bill.getRoundingAdjustment(),
                bill.getTotalAmount(),
                bill.getBillVersion(),
                lineDtos
        ));
    }

    public record BillSummaryResponse(
            Long billId,
            Long tableSessionId,
            String status,
            BigDecimal subtotal,
            BigDecimal discountAmount,
            BigDecimal serviceCharge,
            BigDecimal taxAmount,
            BigDecimal roundingAdjustment,
            BigDecimal totalAmount,
            long billVersion,
            List<BillLineDto> lines
    ) {
    }

    public record BillLineDto(
            Long orderId,
            String description,
            int quantity,
            BigDecimal unitPrice,
            BigDecimal lineTotal
    ) {
    }
}


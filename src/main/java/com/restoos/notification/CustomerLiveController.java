package com.restoos.notification;

import com.restoos.dining.service.TableSessionService;
import com.restoos.dining.web.CustomerDiningController;
import com.restoos.service.domain.ServiceRequest;
import com.restoos.service.domain.ServiceRequestType;
import com.restoos.service.service.ServiceRequestService;
import com.restoos.shared.contract.OrderContract;
import com.restoos.shared.domain.DomainException;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Customer Live Order Tracking with item-level readiness (CUS-06), HTTP reconnect resync,
 * and Call Waiter assistance UI (CUS-07).
 */
@Controller
public class CustomerLiveController {

    private final TableSessionService sessionService;
    private final OrderContract orderContract;
    private final ServiceRequestService serviceRequestService;

    public CustomerLiveController(
            TableSessionService sessionService,
            OrderContract orderContract,
            ServiceRequestService serviceRequestService
    ) {
        this.sessionService = sessionService;
        this.orderContract = orderContract;
        this.serviceRequestService = serviceRequestService;
    }

    @GetMapping("/customer/orders/live")
    public String liveTrackingPage(
            @CookieValue(name = CustomerDiningController.CUSTOMER_COOKIE_NAME, required = false) String customerToken,
            Model model,
            HttpServletResponse response
    ) {
        Optional<TableSessionService.CustomerSessionContext> ctx = sessionService.resolveActiveCustomer(customerToken);
        if (ctx.isEmpty()) {
            return unauthorizedBlocked(model, response);
        }
        TableSessionService.CustomerSessionContext session = ctx.get();
        List<LiveOrderView> orders = buildLiveOrders(session.tableSessionId());
        model.addAttribute("tableLabel", session.tableCode());
        model.addAttribute("tableSessionId", session.tableSessionId());
        model.addAttribute("orders", orders);
        return "notification/customer-live-orders";
    }

    @GetMapping("/api/customer/orders/live")
    @ResponseBody
    public ResponseEntity<LiveResyncResponse> liveOrdersResync(
            @CookieValue(name = CustomerDiningController.CUSTOMER_COOKIE_NAME, required = false) String customerToken
    ) {
        TableSessionService.CustomerSessionContext session = sessionService.resolveActiveCustomer(customerToken)
                .orElseThrow(() -> DomainException.unauthorized("SESSION_INVALID", "Active customer session required"));
        return ResponseEntity.ok(new LiveResyncResponse(
                session.tableSessionId(),
                session.tableCode(),
                buildLiveOrders(session.tableSessionId())
        ));
    }

    @GetMapping("/customer/call-waiter")
    public String callWaiterPage(
            @CookieValue(name = CustomerDiningController.CUSTOMER_COOKIE_NAME, required = false) String customerToken,
            Model model,
            HttpServletResponse response
    ) {
        Optional<TableSessionService.CustomerSessionContext> ctx = sessionService.resolveActiveCustomer(customerToken);
        if (ctx.isEmpty()) {
            return unauthorizedBlocked(model, response);
        }
        TableSessionService.CustomerSessionContext session = ctx.get();
        List<ServiceRequest> requests = serviceRequestService.listForSession(session.tableSessionId());
        model.addAttribute("tableLabel", session.tableCode());
        model.addAttribute("tableSessionId", session.tableSessionId());
        model.addAttribute("requests", requests);
        model.addAttribute("requestTypes", ServiceRequestType.values());
        return "notification/customer-call-waiter";
    }

    @PostMapping("/customer/call-waiter")
    public String submitWaiterCall(
            @CookieValue(name = CustomerDiningController.CUSTOMER_COOKIE_NAME, required = false) String customerToken,
            @RequestParam ServiceRequestType requestType,
            @RequestParam(required = false) String note,
            Model model,
            HttpServletResponse response,
            RedirectAttributes redirectAttributes
    ) {
        Optional<TableSessionService.CustomerSessionContext> ctx = sessionService.resolveActiveCustomer(customerToken);
        if (ctx.isEmpty()) {
            return unauthorizedBlocked(model, response);
        }
        try {
            serviceRequestService.createCustomerRequest(ctx.get().tableSessionId(), requestType, note);
            redirectAttributes.addFlashAttribute("successBanner", "Waiter notified! Someone will be with your table shortly.");
        } catch (DomainException ex) {
            redirectAttributes.addFlashAttribute("errorBanner", ex.getMessage());
        }
        return "redirect:/customer/call-waiter";
    }

    private List<LiveOrderView> buildLiveOrders(Long tableSessionId) {
        return orderContract.findOrdersBySession(tableSessionId).stream()
                .map(o -> new LiveOrderView(
                        o.orderId(),
                        o.status(),
                        o.subtotalAmount(),
                        o.placedAt(),
                        computeCustomerDeliveryCopy(o),
                        o.items()
                ))
                .toList();
    }

    /**
     * Accurate customer copy: distinguishes full order readiness vs partial item readiness (SUP-OPS-002).
     */
    public static String computeCustomerDeliveryCopy(OrderContract.OrderView order) {
        if ("SERVED".equals(order.status())) {
            return "All items served";
        }
        if ("CANCELLED".equals(order.status()) || "REJECTED".equals(order.status())) {
            return "Order " + order.status().toLowerCase();
        }
        List<OrderContract.OrderItemView> activeItems = order.items().stream()
                .filter(i -> !"CANCELLED".equals(i.itemStatus()) && !"REJECTED".equals(i.itemStatus()))
                .toList();
        long readyOrServedCount = activeItems.stream()
                .filter(i -> "READY".equals(i.itemStatus()) || "SERVED".equals(i.itemStatus()))
                .count();
        if (!activeItems.isEmpty() && readyOrServedCount == activeItems.size()) {
            return "Your order is on its way";
        }
        if (readyOrServedCount > 0) {
            return "Some items are on their way to your table";
        }
        return switch (order.status()) {
            case "ACCEPTED" -> "Kitchen accepted your order";
            case "PREPARING" -> "Kitchen is preparing your order";
            default -> "Waiting for kitchen acceptance";
        };
    }

    private String unauthorizedBlocked(Model model, HttpServletResponse response) {
        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        model.addAttribute("blockTitle", "Dining Session Closed or Revoked");
        model.addAttribute("blockMessage", "Your table session is no longer active.");
        model.addAttribute("tableLabel", "Guest");
        return "dining/customer-blocked";
    }

    public record LiveOrderView(
            Long orderId,
            String status,
            BigDecimal subtotalAmount,
            Instant placedAt,
            String deliveryCopy,
            List<OrderContract.OrderItemView> items
    ) {
    }

    public record LiveResyncResponse(
            Long tableSessionId,
            String tableCode,
            List<LiveOrderView> orders
    ) {
    }
}


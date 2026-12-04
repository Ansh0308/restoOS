package com.restoos.ordering.web;

import com.restoos.dining.service.TableSessionService;
import com.restoos.dining.web.CustomerDiningController;
import com.restoos.ordering.domain.Order;
import com.restoos.ordering.service.CartService;
import com.restoos.ordering.service.OrderPlacementService;
import com.restoos.shared.contract.OrderContract;
import com.restoos.shared.domain.DomainException;
import com.restoos.shared.web.ApiErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Customer Cart (CUS-04), Idempotent Order Placement, and Order Confirmation / Pre-Accept Cancel (CUS-05).
 */
@Controller
public class CustomerOrderController {

    private final TableSessionService sessionService;
    private final CartService cartService;
    private final OrderPlacementService orderPlacementService;

    public CustomerOrderController(
            TableSessionService sessionService,
            CartService cartService,
            OrderPlacementService orderPlacementService
    ) {
        this.sessionService = sessionService;
        this.cartService = cartService;
        this.orderPlacementService = orderPlacementService;
    }

    @GetMapping("/customer/cart")
    public String viewCart(
            @CookieValue(name = CustomerDiningController.CUSTOMER_COOKIE_NAME, required = false) String customerToken,
            Model model,
            HttpServletResponse response
    ) {
        Optional<TableSessionService.CustomerSessionContext> ctx = sessionService.resolveActiveCustomer(customerToken);
        if (ctx.isEmpty()) {
            return unauthorizedBlocked(model, response);
        }
        TableSessionService.CustomerSessionContext session = ctx.get();
        model.addAttribute("tableLabel", session.tableCode());
        model.addAttribute("cart", cartService.getCartSummary(session.tableSessionId()));
        model.addAttribute("idempotencyKey", UUID.randomUUID().toString());
        return "ordering/customer-cart";
    }

    @PostMapping("/customer/cart/add")
    public String addToCart(
            @CookieValue(name = CustomerDiningController.CUSTOMER_COOKIE_NAME, required = false) String customerToken,
            @RequestParam Long menuItemId,
            @RequestParam(defaultValue = "1") int quantity,
            @RequestParam(required = false) String specialInstructions,
            Model model,
            HttpServletResponse response
    ) {
        Optional<TableSessionService.CustomerSessionContext> ctx = sessionService.resolveActiveCustomer(customerToken);
        if (ctx.isEmpty()) {
            return unauthorizedBlocked(model, response);
        }
        cartService.addItem(ctx.get().tableSessionId(), menuItemId, quantity, specialInstructions);
        return "redirect:/customer/cart";
    }

    @GetMapping("/api/customer/cart")
    @ResponseBody
    public ResponseEntity<?> getCartApi(
            @CookieValue(name = CustomerDiningController.CUSTOMER_COOKIE_NAME, required = false) String customerToken,
            HttpServletRequest request
    ) {
        Optional<TableSessionService.CustomerSessionContext> ctx = sessionService.resolveActiveCustomer(customerToken);
        if (ctx.isEmpty()) {
            return unauthorizedApi(request);
        }
        CartService.CartSummary summary = cartService.getCartSummary(ctx.get().tableSessionId());
        return ResponseEntity.ok(CartApiResponse.from(summary, null, 0));
    }

    @PostMapping("/api/customer/cart/add")
    @ResponseBody
    public ResponseEntity<?> addToCartApi(
            @CookieValue(name = CustomerDiningController.CUSTOMER_COOKIE_NAME, required = false) String customerToken,
            @RequestBody CartMutationRequest payload,
            HttpServletRequest request
    ) {
        Optional<TableSessionService.CustomerSessionContext> ctx = sessionService.resolveActiveCustomer(customerToken);
        if (ctx.isEmpty()) {
            return unauthorizedApi(request);
        }
        try {
            int qty = payload.quantity() != null ? payload.quantity() : 1;
            cartService.addItem(ctx.get().tableSessionId(), payload.menuItemId(), qty, payload.specialInstructions());
            CartService.CartSummary summary = cartService.getCartSummary(ctx.get().tableSessionId());
            String addedName = summary.lines().stream()
                    .filter(l -> l.menuItemId().equals(payload.menuItemId()))
                    .map(CartService.CartLineView::name)
                    .findFirst()
                    .orElse("Item");
            return ResponseEntity.ok(CartApiResponse.from(summary, addedName, qty));
        } catch (DomainException ex) {
            return ResponseEntity.status(ex.getStatus()).body(new ApiErrorResponse(
                    Instant.now(), ex.getStatus().value(), ex.getErrorCode(), ex.getMessage(), request.getRequestURI(), Map.of()));
        }
    }

    @PostMapping("/api/customer/cart/update")
    @ResponseBody
    public ResponseEntity<?> updateCartApi(
            @CookieValue(name = CustomerDiningController.CUSTOMER_COOKIE_NAME, required = false) String customerToken,
            @RequestBody CartMutationRequest payload,
            HttpServletRequest request
    ) {
        Optional<TableSessionService.CustomerSessionContext> ctx = sessionService.resolveActiveCustomer(customerToken);
        if (ctx.isEmpty()) {
            return unauthorizedApi(request);
        }
        try {
            int qty = payload.quantity() != null ? payload.quantity() : 0;
            cartService.updateQuantity(ctx.get().tableSessionId(), payload.menuItemId(), qty, payload.specialInstructions());
            CartService.CartSummary summary = cartService.getCartSummary(ctx.get().tableSessionId());
            return ResponseEntity.ok(CartApiResponse.from(summary, null, qty));
        } catch (DomainException ex) {
            return ResponseEntity.status(ex.getStatus()).body(new ApiErrorResponse(
                    Instant.now(), ex.getStatus().value(), ex.getErrorCode(), ex.getMessage(), request.getRequestURI(), Map.of()));
        }
    }

    @PostMapping("/customer/cart/place")
    public String placeOrder(
            @CookieValue(name = CustomerDiningController.CUSTOMER_COOKIE_NAME, required = false) String customerToken,
            @RequestParam String idempotencyKey,
            @RequestParam(required = false) String specialInstructions,
            Model model,
            HttpServletResponse response
    ) {
        Optional<TableSessionService.CustomerSessionContext> ctx = sessionService.resolveActiveCustomer(customerToken);
        if (ctx.isEmpty()) {
            return unauthorizedBlocked(model, response);
        }
        TableSessionService.CustomerSessionContext session = ctx.get();
        Order placed = orderPlacementService.placeOrderFromCart(
                session.tableSessionId(),
                session.customerSessionId(),
                idempotencyKey,
                specialInstructions
        );
        return "redirect:/customer/orders/" + placed.getId();
    }

    @GetMapping("/customer/orders")
    public String listOrders(
            @CookieValue(name = CustomerDiningController.CUSTOMER_COOKIE_NAME, required = false) String customerToken,
            Model model,
            HttpServletResponse response
    ) {
        Optional<TableSessionService.CustomerSessionContext> ctx = sessionService.resolveActiveCustomer(customerToken);
        if (ctx.isEmpty()) {
            return unauthorizedBlocked(model, response);
        }
        TableSessionService.CustomerSessionContext session = ctx.get();
        model.addAttribute("tableLabel", session.tableCode());
        model.addAttribute("orders", orderPlacementService.findOrdersBySession(session.tableSessionId()));
        return "ordering/customer-orders";
    }

    @GetMapping("/customer/orders/{orderId}")
    public String viewOrderConfirmation(
            @PathVariable Long orderId,
            @CookieValue(name = CustomerDiningController.CUSTOMER_COOKIE_NAME, required = false) String customerToken,
            Model model,
            HttpServletResponse response
    ) {
        Optional<TableSessionService.CustomerSessionContext> ctx = sessionService.resolveActiveCustomer(customerToken);
        if (ctx.isEmpty()) {
            return unauthorizedBlocked(model, response);
        }
        TableSessionService.CustomerSessionContext session = ctx.get();
        OrderContract.OrderView order = orderPlacementService.findOrder(orderId)
                .filter(o -> o.tableSessionId().equals(session.tableSessionId()))
                .orElseThrow(() -> DomainException.notFound("ORDER_NOT_FOUND", "Order not found"));
        model.addAttribute("tableLabel", session.tableCode());
        model.addAttribute("order", order);
        return "ordering/customer-order-confirm";
    }

    @PostMapping("/customer/orders/{orderId}/cancel")
    public String cancelPreAcceptOrder(
            @PathVariable Long orderId,
            @CookieValue(name = CustomerDiningController.CUSTOMER_COOKIE_NAME, required = false) String customerToken,
            @RequestParam(required = false) String reason,
            Model model,
            HttpServletResponse response
    ) {
        Optional<TableSessionService.CustomerSessionContext> ctx = sessionService.resolveActiveCustomer(customerToken);
        if (ctx.isEmpty()) {
            return unauthorizedBlocked(model, response);
        }
        TableSessionService.CustomerSessionContext session = ctx.get();
        orderPlacementService.cancelByCustomer(
                session.tableSessionId(), orderId, session.customerSessionId(), reason);
        return "redirect:/customer/orders/" + orderId;
    }

    private String unauthorizedBlocked(Model model, HttpServletResponse response) {
        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        model.addAttribute("blockTitle", "Dining Session Closed or Revoked");
        model.addAttribute("blockMessage", "Your table session is no longer active.");
        model.addAttribute("tableLabel", "Guest");
        return "dining/customer-blocked";
    }

    private ResponseEntity<ApiErrorResponse> unauthorizedApi(HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(new ApiErrorResponse(
                Instant.now(), HttpStatus.UNAUTHORIZED.value(), "SESSION_INACTIVE",
                "Your table session is no longer active.", request.getRequestURI(), Map.of()));
    }

    public record CartMutationRequest(Long menuItemId, Integer quantity, String specialInstructions) {
    }

    public record CartApiResponse(
            List<CartService.CartLineView> lines,
            BigDecimal subtotalAmount,
            int totalQuantity,
            String lastAddedName,
            int lastAddedQty
    ) {
        public static CartApiResponse from(CartService.CartSummary summary, String lastAddedName, int lastAddedQty) {
            int totalQty = summary.lines().stream().mapToInt(CartService.CartLineView::quantity).sum();
            return new CartApiResponse(summary.lines(), summary.subtotalAmount(), totalQty, lastAddedName, lastAddedQty);
        }
    }
}


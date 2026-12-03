package com.restoos.kitchen.web;

import com.restoos.identity.domain.StaffRole;
import com.restoos.identity.service.StaffPrincipal;
import com.restoos.kitchen.domain.PreparationIssue;
import com.restoos.kitchen.domain.PreparationIssueType;
import com.restoos.kitchen.service.KdsService;
import com.restoos.ordering.domain.Order;
import com.restoos.ordering.domain.OrderItem;
import com.restoos.shared.domain.DomainException;
import com.restoos.shared.web.ApiErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseBody;

import java.time.Instant;
import java.util.Map;

/**
 * Kitchen Display System controller (KIT-02..KIT-08, API-KDS-01, API-KDS-02).
 * Enforces KITCHEN_STAFF / MANAGER / OWNER access; provides zero financial/payment data and zero SERVED controls.
 */
@Controller
@PreAuthorize("hasAnyRole('KITCHEN_STAFF', 'MANAGER', 'OWNER')")
public class KdsController {

    private final KdsService kdsService;

    public KdsController(KdsService kdsService) {
        this.kdsService = kdsService;
    }

    @GetMapping("/kds")
    public String kdsBoard(Model model, @AuthenticationPrincipal StaffPrincipal principal) {
        KdsService.KdsBoardSnapshot snapshot = kdsService.getBoardSnapshot();
        model.addAttribute("board", snapshot);
        model.addAttribute("issueTypes", PreparationIssueType.values());
        model.addAttribute("staffName", principal != null ? principal.getFullName() : "Kitchen Staff");
        model.addAttribute("staffId", principal != null ? principal.getStaffId() : 1L);
        boolean isManagerOrOwner = principal != null
                && (principal.getRole() == StaffRole.OWNER || principal.getRole() == StaffRole.MANAGER);
        model.addAttribute("isManagerOrOwner", isManagerOrOwner);
        return "kitchen/kds-board";
    }

    @GetMapping("/api/kds/board")
    @ResponseBody
    public ResponseEntity<KdsService.KdsBoardSnapshot> boardApi() {
        return ResponseEntity.ok(kdsService.getBoardSnapshot());
    }

    @GetMapping("/api/kds/orders/{orderId}")
    @ResponseBody
    public ResponseEntity<KdsService.KdsTicketDetailView> ticketDetail(@PathVariable Long orderId) {
        return ResponseEntity.ok(kdsService.getTicketDetail(orderId));
    }

    @PostMapping("/api/kds/orders/{orderId}/accept")
    @ResponseBody
    public ResponseEntity<OrderTransitionResponse> acceptOrder(
            @PathVariable Long orderId,
            @RequestBody(required = false) VersionedRequest request,
            @AuthenticationPrincipal StaffPrincipal principal
    ) {
        Long staffId = resolveStaffId(principal);
        Long expectedVersion = request != null ? request.expectedVersion() : null;
        Order updated = kdsService.acceptOrder(orderId, staffId, expectedVersion);
        return ResponseEntity.ok(OrderTransitionResponse.from(updated));
    }

    @PostMapping("/api/kds/orders/{orderId}/reject")
    @ResponseBody
    public ResponseEntity<OrderTransitionResponse> rejectOrder(
            @PathVariable Long orderId,
            @Valid @RequestBody RejectOrderRequest request,
            @AuthenticationPrincipal StaffPrincipal principal
    ) {
        Long staffId = resolveStaffId(principal);
        Order updated = kdsService.rejectOrder(orderId, staffId, request.reason(), request.expectedVersion());
        return ResponseEntity.ok(OrderTransitionResponse.from(updated));
    }

    @PostMapping("/api/kds/orders/{orderId}/prepare")
    @ResponseBody
    public ResponseEntity<OrderTransitionResponse> startPreparingOrder(
            @PathVariable Long orderId,
            @RequestBody(required = false) VersionedRequest request,
            @AuthenticationPrincipal StaffPrincipal principal
    ) {
        Long staffId = resolveStaffId(principal);
        Long expectedVersion = request != null ? request.expectedVersion() : null;
        Order updated = kdsService.startPreparingOrder(orderId, staffId, expectedVersion);
        return ResponseEntity.ok(OrderTransitionResponse.from(updated));
    }

    @PostMapping("/api/kds/orders/{orderId}/ready")
    @ResponseBody
    public ResponseEntity<OrderTransitionResponse> markOrderReady(
            @PathVariable Long orderId,
            @RequestBody(required = false) VersionedRequest request,
            @AuthenticationPrincipal StaffPrincipal principal
    ) {
        Long staffId = resolveStaffId(principal);
        Long expectedVersion = request != null ? request.expectedVersion() : null;
        Order updated = kdsService.markOrderReady(orderId, staffId, expectedVersion);
        return ResponseEntity.ok(OrderTransitionResponse.from(updated));
    }

    @PostMapping("/api/kds/order-items/{orderItemId}/prepare")
    @ResponseBody
    public ResponseEntity<ItemTransitionResponse> startPreparingItem(
            @PathVariable Long orderItemId,
            @RequestBody(required = false) VersionedRequest request,
            @AuthenticationPrincipal StaffPrincipal principal
    ) {
        Long staffId = resolveStaffId(principal);
        Long expectedVersion = request != null ? request.expectedVersion() : null;
        OrderItem item = kdsService.startPreparingItem(orderItemId, staffId, expectedVersion);
        return ResponseEntity.ok(new ItemTransitionResponse(
                item.getOrder().getId(),
                item.getId(),
                item.getItemStatus().name(),
                item.getOrder().getStatus().name(),
                item.getVersion()
        ));
    }

    @PostMapping("/api/kds/order-items/{orderItemId}/ready")
    @ResponseBody
    public ResponseEntity<ItemTransitionResponse> markItemReady(
            @PathVariable Long orderItemId,
            @RequestBody(required = false) VersionedRequest request,
            @AuthenticationPrincipal StaffPrincipal principal
    ) {
        Long staffId = resolveStaffId(principal);
        Long expectedVersion = request != null ? request.expectedVersion() : null;
        Order updatedOrder = kdsService.markItemReady(orderItemId, staffId, expectedVersion);
        OrderItem item = updatedOrder.getItems().stream()
                .filter(i -> i.getId().equals(orderItemId))
                .findFirst()
                .orElseThrow(() -> DomainException.notFound("ORDER_ITEM_NOT_FOUND", "Order item not found"));
        return ResponseEntity.ok(new ItemTransitionResponse(
                updatedOrder.getId(),
                item.getId(),
                item.getItemStatus().name(),
                updatedOrder.getStatus().name(),
                item.getVersion()
        ));
    }

    @PostMapping("/api/kds/issues")
    @ResponseBody
    public ResponseEntity<PreparationIssueResponse> flagIssue(
            @Valid @RequestBody FlagIssueRequest request,
            @AuthenticationPrincipal StaffPrincipal principal
    ) {
        Long staffId = resolveStaffId(principal);
        PreparationIssue issue = kdsService.flagIssue(
                request.orderId(), request.orderItemId(), request.issueType(), request.reason(), staffId);
        return ResponseEntity.status(HttpStatus.CREATED).body(PreparationIssueResponse.from(issue));
    }

    @PostMapping("/api/kds/issues/{issueId}/resolve")
    @ResponseBody
    public ResponseEntity<PreparationIssueResponse> resolveIssue(
            @PathVariable Long issueId,
            @RequestBody(required = false) IssueResolutionRequest request,
            @AuthenticationPrincipal StaffPrincipal principal
    ) {
        Long staffId = resolveStaffId(principal);
        String note = request != null ? request.resolutionNote() : null;
        Long expectedVersion = request != null ? request.expectedVersion() : null;
        PreparationIssue issue = kdsService.resolveIssue(issueId, staffId, note, expectedVersion);
        return ResponseEntity.ok(PreparationIssueResponse.from(issue));
    }

    @PostMapping("/api/kds/issues/{issueId}/cancel")
    @ResponseBody
    public ResponseEntity<PreparationIssueResponse> cancelIssue(
            @PathVariable Long issueId,
            @RequestBody(required = false) IssueResolutionRequest request,
            @AuthenticationPrincipal StaffPrincipal principal
    ) {
        Long staffId = resolveStaffId(principal);
        String note = request != null ? request.resolutionNote() : null;
        Long expectedVersion = request != null ? request.expectedVersion() : null;
        PreparationIssue issue = kdsService.cancelIssue(issueId, staffId, note, expectedVersion);
        return ResponseEntity.ok(PreparationIssueResponse.from(issue));
    }

    @PostMapping("/api/kds/order-items/{orderItemId}/cancel-blocked")
    @PreAuthorize("hasAnyRole('MANAGER', 'OWNER')")
    @ResponseBody
    public ResponseEntity<OrderTransitionResponse> cancelBlockedItem(
            @PathVariable Long orderItemId,
            @Valid @RequestBody RejectOrderRequest request,
            @AuthenticationPrincipal StaffPrincipal principal
    ) {
        Long staffId = resolveStaffId(principal);
        Order updated = kdsService.cancelBlockedOrderItem(
                orderItemId, staffId, request.reason(), request.expectedVersion());
        return ResponseEntity.ok(OrderTransitionResponse.from(updated));
    }

    @ExceptionHandler({ObjectOptimisticLockingFailureException.class, OptimisticLockingFailureException.class})
    @ResponseBody
    public ResponseEntity<ApiErrorResponse> handleOptimisticLock(HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new ApiErrorResponse(
                Instant.now(),
                HttpStatus.CONFLICT.value(),
                "OPTIMISTIC_LOCK_CONFLICT",
                "Ticket was modified by another kitchen operator. Please refresh.",
                request.getRequestURI(),
                Map.of()
        ));
    }

    private Long resolveStaffId(StaffPrincipal principal) {
        return principal != null && principal.getStaffId() != null ? principal.getStaffId() : 1L;
    }

    public record VersionedRequest(Long expectedVersion) {
    }

    public record RejectOrderRequest(
            @NotBlank(message = "Reason is required") @Size(max = 255) String reason,
            Long expectedVersion
    ) {
    }

    public record FlagIssueRequest(
            @NotNull Long orderId,
            Long orderItemId,
            @NotNull PreparationIssueType issueType,
            @NotBlank(message = "Reason is required") @Size(max = 500) String reason
    ) {
    }

    public record IssueResolutionRequest(
            @Size(max = 500) String resolutionNote,
            Long expectedVersion
    ) {
    }

    public record OrderTransitionResponse(
            Long orderId,
            String orderNumber,
            String status,
            Long version
    ) {
        static OrderTransitionResponse from(Order order) {
            return new OrderTransitionResponse(
                    order.getId(),
                    order.getOrderNumber(),
                    order.getStatus().name(),
                    order.getVersion()
            );
        }
    }

    public record ItemTransitionResponse(
            Long orderId,
            Long orderItemId,
            String itemStatus,
            String orderStatus,
            Long version
    ) {
    }

    public record PreparationIssueResponse(
            Long issueId,
            Long orderId,
            Long orderItemId,
            String issueType,
            String status,
            String reason,
            Long version
    ) {
        static PreparationIssueResponse from(PreparationIssue issue) {
            return new PreparationIssueResponse(
                    issue.getId(),
                    issue.getOrderId(),
                    issue.getOrderItemId(),
                    issue.getIssueType().name(),
                    issue.getStatus().name(),
                    issue.getReason(),
                    issue.getVersion()
            );
        }
    }
}

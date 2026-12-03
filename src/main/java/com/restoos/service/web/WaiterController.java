package com.restoos.service.web;

import com.restoos.identity.domain.StaffRole;
import com.restoos.identity.service.StaffPrincipal;
import com.restoos.ordering.domain.Order;
import com.restoos.service.domain.DeliveryClaim;
import com.restoos.service.domain.ServiceRequest;
import com.restoos.service.service.DeliveryClaimService;
import com.restoos.service.service.ServiceRequestService;
import com.restoos.shared.web.ApiErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.dao.DataIntegrityViolationException;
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
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Generalised Waiter Operations controller (WTR-01..WTR-06, API-WTR-01, API-SR-01).
 * Enforces mandatory DeliveryClaim before SERVED and optimistic lock concurrency protection.
 */
@Controller
@PreAuthorize("hasAnyRole('WAITER', 'MANAGER', 'OWNER')")
public class WaiterController {

    private final DeliveryClaimService deliveryClaimService;
    private final ServiceRequestService serviceRequestService;

    public WaiterController(
            DeliveryClaimService deliveryClaimService,
            ServiceRequestService serviceRequestService
    ) {
        this.deliveryClaimService = deliveryClaimService;
        this.serviceRequestService = serviceRequestService;
    }

    @GetMapping({"/waiter", "/waiter/overview"})
    public String waiterOverview(Model model, @AuthenticationPrincipal StaffPrincipal principal) {
        populateWaiterModel(model, principal);
        return "service/waiter-overview";
    }

    @GetMapping("/waiter/ready")
    public String waiterReadyQueue(Model model, @AuthenticationPrincipal StaffPrincipal principal) {
        populateWaiterModel(model, principal);
        return "service/waiter-ready";
    }

    @GetMapping("/waiter/claims")
    public String waiterClaims(Model model, @AuthenticationPrincipal StaffPrincipal principal) {
        populateWaiterModel(model, principal);
        return "service/waiter-claims";
    }

    @GetMapping("/waiter/calls")
    public String waiterCalls(Model model, @AuthenticationPrincipal StaffPrincipal principal) {
        populateWaiterModel(model, principal);
        return "service/waiter-calls";
    }

    @GetMapping("/api/waiter/state")
    @ResponseBody
    public ResponseEntity<DeliveryClaimService.WaiterDashboardSnapshot> waiterState(
            @AuthenticationPrincipal StaffPrincipal principal
    ) {
        return ResponseEntity.ok(deliveryClaimService.getDashboardSnapshot(resolveStaffId(principal)));
    }

    @PostMapping("/api/waiter/orders/{orderId}/collect")
    @ResponseBody
    public ResponseEntity<DeliveryClaimResponse> collectOrderOrItems(
            @PathVariable Long orderId,
            @RequestBody(required = false) CollectItemsRequest request,
            @AuthenticationPrincipal StaffPrincipal principal
    ) {
        Long waiterId = resolveStaffId(principal);
        String waiterName = resolveStaffName(principal);
        List<Long> itemIds = request != null ? request.orderItemIds() : null;
        DeliveryClaim claim = deliveryClaimService.collectOrderOrItems(orderId, itemIds, waiterId, waiterName);
        return ResponseEntity.status(HttpStatus.CREATED).body(DeliveryClaimResponse.from(claim));
    }

    @PostMapping("/api/waiter/claims/{claimId}/release")
    @ResponseBody
    public ResponseEntity<DeliveryClaimResponse> releaseClaim(
            @PathVariable Long claimId,
            @RequestBody(required = false) ReleaseClaimRequest request,
            @AuthenticationPrincipal StaffPrincipal principal
    ) {
        Long staffId = resolveStaffId(principal);
        boolean override = isManagerOrOwner(principal);
        String reason = request != null ? request.reason() : null;
        Long expectedVersion = request != null ? request.expectedVersion() : null;
        DeliveryClaim released = deliveryClaimService.releaseClaim(claimId, staffId, override, reason, expectedVersion);
        return ResponseEntity.ok(DeliveryClaimResponse.from(released));
    }

    @PostMapping("/api/waiter/claims/{claimId}/reassign")
    @PreAuthorize("hasAnyRole('MANAGER', 'OWNER')")
    @ResponseBody
    public ResponseEntity<DeliveryClaimResponse> reassignClaim(
            @PathVariable Long claimId,
            @Valid @RequestBody ReassignClaimRequest request,
            @AuthenticationPrincipal StaffPrincipal principal
    ) {
        Long managerId = resolveStaffId(principal);
        DeliveryClaim reassigned = deliveryClaimService.reassignClaim(
                claimId, managerId, request.targetWaiterId(), request.reason(), request.expectedVersion());
        return ResponseEntity.ok(DeliveryClaimResponse.from(reassigned));
    }

    @PostMapping("/api/waiter/claims/{claimId}/served")
    @ResponseBody
    public ResponseEntity<ServedOrderResponse> markClaimServed(
            @PathVariable Long claimId,
            @RequestBody(required = false) MarkServedRequest request,
            @AuthenticationPrincipal StaffPrincipal principal
    ) {
        Long staffId = resolveStaffId(principal);
        boolean override = isManagerOrOwner(principal);
        Long expectedClaimVersion = request != null ? request.expectedClaimVersion() : null;
        Order order = deliveryClaimService.markClaimServed(claimId, staffId, override, expectedClaimVersion);
        return ResponseEntity.ok(new ServedOrderResponse(
                order.getId(),
                order.getOrderNumber(),
                order.getStatus().name(),
                staffId
        ));
    }

    @PostMapping("/api/waiter/order-items/{orderItemId}/served")
    @ResponseBody
    public ResponseEntity<ServedOrderResponse> markItemServed(
            @PathVariable Long orderItemId,
            @RequestBody(required = false) MarkServedRequest request,
            @AuthenticationPrincipal StaffPrincipal principal
    ) {
        Long staffId = resolveStaffId(principal);
        boolean override = isManagerOrOwner(principal);
        Long expectedClaimVersion = request != null ? request.expectedClaimVersion() : null;
        Long expectedItemVersion = request != null ? request.expectedItemVersion() : null;
        Order order = deliveryClaimService.markItemServed(
                orderItemId, staffId, override, expectedClaimVersion, expectedItemVersion);
        return ResponseEntity.ok(new ServedOrderResponse(
                order.getId(),
                order.getOrderNumber(),
                order.getStatus().name(),
                staffId
        ));
    }

    @PostMapping("/api/waiter/service-requests/{requestId}/ack")
    @ResponseBody
    public ResponseEntity<WaiterServiceRequestResponse> acknowledgeCall(
            @PathVariable Long requestId,
            @RequestBody(required = false) VersionedRequest request,
            @AuthenticationPrincipal StaffPrincipal principal
    ) {
        Long waiterId = resolveStaffId(principal);
        Long expectedVersion = request != null ? request.expectedVersion() : null;
        ServiceRequest updated = serviceRequestService.acknowledgeRequest(requestId, waiterId, expectedVersion);
        return ResponseEntity.ok(WaiterServiceRequestResponse.from(updated));
    }

    @PostMapping("/api/waiter/service-requests/{requestId}/resolve")
    @ResponseBody
    public ResponseEntity<WaiterServiceRequestResponse> resolveCall(
            @PathVariable Long requestId,
            @RequestBody(required = false) VersionedRequest request,
            @AuthenticationPrincipal StaffPrincipal principal
    ) {
        Long waiterId = resolveStaffId(principal);
        Long expectedVersion = request != null ? request.expectedVersion() : null;
        ServiceRequest updated = serviceRequestService.resolveRequest(requestId, waiterId, expectedVersion);
        return ResponseEntity.ok(WaiterServiceRequestResponse.from(updated));
    }

    @ExceptionHandler({
            ObjectOptimisticLockingFailureException.class,
            OptimisticLockingFailureException.class,
            DataIntegrityViolationException.class
    })
    @ResponseBody
    public ResponseEntity<ApiErrorResponse> handleConcurrencyConflict(HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new ApiErrorResponse(
                Instant.now(),
                HttpStatus.CONFLICT.value(),
                "CONCURRENCY_CONFLICT",
                "Another staff member updated this record first. Please refresh the waiter view.",
                request.getRequestURI(),
                Map.of()
        ));
    }

    private void populateWaiterModel(Model model, StaffPrincipal principal) {
        Long staffId = resolveStaffId(principal);
        DeliveryClaimService.WaiterDashboardSnapshot snapshot = deliveryClaimService.getDashboardSnapshot(staffId);
        model.addAttribute("dashboard", snapshot);
        model.addAttribute("staffName", resolveStaffName(principal));
        model.addAttribute("staffId", staffId);
        model.addAttribute("isManagerOrOwner", isManagerOrOwner(principal));
    }

    private Long resolveStaffId(StaffPrincipal principal) {
        return principal != null && principal.getStaffId() != null ? principal.getStaffId() : 1L;
    }

    private String resolveStaffName(StaffPrincipal principal) {
        return principal != null && principal.getFullName() != null ? principal.getFullName() : "Floor Staff";
    }

    private boolean isManagerOrOwner(StaffPrincipal principal) {
        return principal != null
                && (principal.getRole() == StaffRole.OWNER || principal.getRole() == StaffRole.MANAGER);
    }

    public record CollectItemsRequest(List<Long> orderItemIds) {
    }

    public record ReleaseClaimRequest(@Size(max = 255) String reason, Long expectedVersion) {
    }

    public record ReassignClaimRequest(
            @NotNull Long targetWaiterId,
            @Size(max = 255) String reason,
            Long expectedVersion
    ) {
    }

    public record MarkServedRequest(Long expectedClaimVersion, Long expectedItemVersion) {
    }

    public record VersionedRequest(Long expectedVersion) {
    }

    public record DeliveryClaimResponse(
            Long claimId,
            UUID publicId,
            Long orderId,
            Long waiterId,
            String waiterName,
            String status,
            Long version,
            List<Long> orderItemIds
    ) {
        static DeliveryClaimResponse from(DeliveryClaim claim) {
            List<Long> itemIds = claim.getItems().stream()
                    .map(i -> i.getOrderItemId())
                    .toList();
            return new DeliveryClaimResponse(
                    claim.getId(),
                    claim.getPublicId(),
                    claim.getOrderId(),
                    claim.getWaiterId(),
                    claim.getWaiterName(),
                    claim.getStatus().name(),
                    claim.getVersion(),
                    itemIds
            );
        }
    }

    public record ServedOrderResponse(
            Long orderId,
            String orderNumber,
            String orderStatus,
            Long servedByWaiterId
    ) {
    }

    public record WaiterServiceRequestResponse(
            Long requestId,
            UUID publicId,
            Long tableSessionId,
            String tableCode,
            String requestType,
            String status,
            Long acknowledgedBy,
            Long resolvedBy,
            Long version
    ) {
        static WaiterServiceRequestResponse from(ServiceRequest sr) {
            return new WaiterServiceRequestResponse(
                    sr.getId(),
                    sr.getPublicId(),
                    sr.getTableSessionId(),
                    sr.getTableCode(),
                    sr.getRequestType().name(),
                    sr.getStatus().name(),
                    sr.getAcknowledgedBy(),
                    sr.getResolvedBy(),
                    sr.getVersion()
            );
        }
    }
}

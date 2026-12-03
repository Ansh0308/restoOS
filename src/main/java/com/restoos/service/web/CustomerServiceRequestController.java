package com.restoos.service.web;

import com.restoos.dining.service.TableSessionService;
import com.restoos.dining.web.CustomerDiningController;
import com.restoos.service.domain.ServiceRequest;
import com.restoos.service.domain.ServiceRequestType;
import com.restoos.service.service.ServiceRequestService;
import com.restoos.shared.domain.DomainException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Customer waiter-call API endpoint (API-SR-01, FR-014).
 */
@RestController
@RequestMapping("/api/customer/service-requests")
public class CustomerServiceRequestController {

    private final TableSessionService sessionService;
    private final ServiceRequestService serviceRequestService;

    public CustomerServiceRequestController(
            TableSessionService sessionService,
            ServiceRequestService serviceRequestService
    ) {
        this.sessionService = sessionService;
        this.serviceRequestService = serviceRequestService;
    }

    @PostMapping
    public ResponseEntity<ServiceRequestResponse> create(
            @CookieValue(name = CustomerDiningController.CUSTOMER_COOKIE_NAME, required = false) String customerToken,
            @Valid @RequestBody CreateServiceRequestPayload payload
    ) {
        TableSessionService.CustomerSessionContext ctx = requireActiveCustomer(customerToken);
        ServiceRequest created = serviceRequestService.createCustomerRequest(
                ctx.tableSessionId(), payload.requestType(), payload.note());
        return ResponseEntity.status(HttpStatus.CREATED).body(ServiceRequestResponse.from(created));
    }

    @GetMapping
    public ResponseEntity<List<ServiceRequestResponse>> list(
            @CookieValue(name = CustomerDiningController.CUSTOMER_COOKIE_NAME, required = false) String customerToken
    ) {
        TableSessionService.CustomerSessionContext ctx = requireActiveCustomer(customerToken);
        List<ServiceRequestResponse> responses = serviceRequestService.listForSession(ctx.tableSessionId())
                .stream()
                .map(ServiceRequestResponse::from)
                .toList();
        return ResponseEntity.ok(responses);
    }

    private TableSessionService.CustomerSessionContext requireActiveCustomer(String customerToken) {
        return sessionService.resolveActiveCustomer(customerToken)
                .orElseThrow(() -> DomainException.unauthorized(
                        "CUSTOMER_SESSION_REQUIRED",
                        "Your table session is no longer active. Please scan the table QR again."));
    }

    public record CreateServiceRequestPayload(
            @NotNull ServiceRequestType requestType,
            @Size(max = 255) String note
    ) {
    }

    public record ServiceRequestResponse(
            Long id,
            UUID publicId,
            Long tableSessionId,
            String tableCode,
            String requestType,
            String status,
            String note,
            Instant createdAt
    ) {
        static ServiceRequestResponse from(ServiceRequest entity) {
            return new ServiceRequestResponse(
                    entity.getId(),
                    entity.getPublicId(),
                    entity.getTableSessionId(),
                    entity.getTableCode(),
                    entity.getRequestType().name(),
                    entity.getStatus().name(),
                    entity.getNote(),
                    entity.getCreatedAt()
            );
        }
    }
}

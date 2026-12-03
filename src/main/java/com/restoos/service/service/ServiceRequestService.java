package com.restoos.service.service;

import com.restoos.audit.ActorType;
import com.restoos.audit.AuditService;
import com.restoos.service.domain.ServiceRequest;
import com.restoos.service.domain.ServiceRequestStatus;
import com.restoos.service.domain.ServiceRequestType;
import com.restoos.service.repository.ServiceRequestRepository;
import com.restoos.shared.contract.SessionReadContract;
import com.restoos.shared.domain.DomainException;
import com.restoos.shared.event.ServiceRequestEvent;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Customer waiter-call creation with rate-limiting and burst guard (FR-014, BR-SR-01).
 */
@Service
public class ServiceRequestService {

    private static final List<ServiceRequestStatus> OPEN_STATUSES =
            List.of(ServiceRequestStatus.PENDING, ServiceRequestStatus.ACKNOWLEDGED);

    private final ServiceRequestRepository repository;
    private final SessionReadContract sessionReadContract;
    private final AuditService auditService;
    private final ApplicationEventPublisher eventPublisher;
    private final long cooldownSeconds;
    private final int maxBurstPerFiveMinutes;

    public ServiceRequestService(
            ServiceRequestRepository repository,
            SessionReadContract sessionReadContract,
            AuditService auditService,
            ApplicationEventPublisher eventPublisher,
            @Value("${restoos.service-request.cooldown-seconds:60}") long cooldownSeconds,
            @Value("${restoos.service-request.max-burst-5m:5}") int maxBurstPerFiveMinutes
    ) {
        this.repository = repository;
        this.sessionReadContract = sessionReadContract;
        this.auditService = auditService;
        this.eventPublisher = eventPublisher;
        this.cooldownSeconds = cooldownSeconds;
        this.maxBurstPerFiveMinutes = maxBurstPerFiveMinutes;
    }

    @Transactional
    public ServiceRequest createCustomerRequest(
            Long tableSessionId,
            ServiceRequestType requestType,
            String note
    ) {
        SessionReadContract.ActiveSessionView session = sessionReadContract.findSessionById(tableSessionId)
                .orElseThrow(() -> DomainException.conflict("SESSION_NOT_OPEN",
                        "This table session is no longer active. Please ask a waiter for assistance."));

        Instant now = Instant.now();
        Instant cooldownCutoff = now.minus(cooldownSeconds, ChronoUnit.SECONDS);
        boolean duplicateTap = repository.existsByTableSessionIdAndRequestTypeAndStatusInAndCreatedAtAfter(
                tableSessionId, requestType, OPEN_STATUSES, cooldownCutoff);
        if (duplicateTap) {
            throw new DomainException(
                    "SERVICE_REQUEST_RATE_LIMITED",
                    HttpStatus.TOO_MANY_REQUESTS,
                    "A waiter has already been notified for this request. Please wait a moment before calling again."
            );
        }

        Instant burstCutoff = now.minus(5, ChronoUnit.MINUTES);
        long recentCount = repository.countByTableSessionIdAndCreatedAtAfter(tableSessionId, burstCutoff);
        if (recentCount >= maxBurstPerFiveMinutes) {
            throw new DomainException(
                    "SERVICE_REQUEST_BURST_LIMITED",
                    HttpStatus.TOO_MANY_REQUESTS,
                    "Too many service requests sent recently. Please allow staff a moment to assist your table."
            );
        }

        ServiceRequest saved = repository.save(ServiceRequest.create(
                session.tableSessionId(),
                session.tableId(),
                session.tableCode(),
                requestType,
                note
        ));

        auditService.record(
                ActorType.CUSTOMER,
                session.tableSessionId(),
                "SERVICE_REQUEST_CREATED",
                "ServiceRequest",
                saved.getId().toString(),
                null,
                "{\"requestType\":\"" + saved.getRequestType().name() + "\",\"status\":\"PENDING\"}",
                saved.getNote()
        );

        eventPublisher.publishEvent(new ServiceRequestEvent(
                saved.getId(),
                saved.getTableSessionId(),
                saved.getDiningTableId(),
                saved.getRequestType().name(),
                saved.getStatus().name(),
                now
        ));

        return saved;
    }

    @Transactional(readOnly = true)
    public List<ServiceRequest> listForSession(Long tableSessionId) {
        return repository.findByTableSessionIdOrderByCreatedAtDesc(tableSessionId);
    }

    @Transactional(readOnly = true)
    public List<ServiceRequest> listOpenRequests() {
        return repository.findByStatusInOrderByCreatedAtAsc(OPEN_STATUSES);
    }

    @Transactional
    public ServiceRequest acknowledgeRequest(Long requestId, Long waiterId, Long expectedVersion) {
        if (waiterId == null) {
            throw DomainException.badRequest("WAITER_ID_REQUIRED", "Waiter identity is required.");
        }
        ServiceRequest request = repository.findById(requestId)
                .orElseThrow(() -> DomainException.notFound("SERVICE_REQUEST_NOT_FOUND",
                        "Service request not found: " + requestId));
        if (expectedVersion != null && !expectedVersion.equals(request.getVersion())) {
            throw DomainException.conflict("OPTIMISTIC_LOCK_CONFLICT",
                    "Service request #" + requestId + " was updated by another waiter.");
        }
        String previousStatus = request.getStatus().name();
        Instant now = Instant.now();
        request.acknowledge(waiterId, now);
        ServiceRequest saved = saveWithLockGuard(request);

        auditService.record(
                ActorType.STAFF,
                waiterId,
                "SERVICE_REQUEST_ACKNOWLEDGED",
                "ServiceRequest",
                saved.getId().toString(),
                "{\"status\":\"" + previousStatus + "\"}",
                "{\"status\":\"ACKNOWLEDGED\"}",
                "Acknowledged by waiter"
        );
        eventPublisher.publishEvent(new ServiceRequestEvent(
                saved.getId(),
                saved.getTableSessionId(),
                saved.getDiningTableId(),
                saved.getRequestType().name(),
                saved.getStatus().name(),
                now
        ));
        return saved;
    }

    @Transactional
    public ServiceRequest resolveRequest(Long requestId, Long waiterId, Long expectedVersion) {
        if (waiterId == null) {
            throw DomainException.badRequest("WAITER_ID_REQUIRED", "Waiter identity is required.");
        }
        ServiceRequest request = repository.findById(requestId)
                .orElseThrow(() -> DomainException.notFound("SERVICE_REQUEST_NOT_FOUND",
                        "Service request not found: " + requestId));
        if (expectedVersion != null && !expectedVersion.equals(request.getVersion())) {
            throw DomainException.conflict("OPTIMISTIC_LOCK_CONFLICT",
                    "Service request #" + requestId + " was updated by another waiter.");
        }
        String previousStatus = request.getStatus().name();
        Instant now = Instant.now();
        request.resolve(waiterId, now);
        ServiceRequest saved = saveWithLockGuard(request);

        auditService.record(
                ActorType.STAFF,
                waiterId,
                "SERVICE_REQUEST_RESOLVED",
                "ServiceRequest",
                saved.getId().toString(),
                "{\"status\":\"" + previousStatus + "\"}",
                "{\"status\":\"RESOLVED\"}",
                "Resolved by waiter"
        );
        eventPublisher.publishEvent(new ServiceRequestEvent(
                saved.getId(),
                saved.getTableSessionId(),
                saved.getDiningTableId(),
                saved.getRequestType().name(),
                saved.getStatus().name(),
                now
        ));
        return saved;
    }

    private ServiceRequest saveWithLockGuard(ServiceRequest request) {
        try {
            return repository.saveAndFlush(request);
        } catch (OptimisticLockingFailureException ex) {
            throw DomainException.conflict("OPTIMISTIC_LOCK_CONFLICT",
                    "Service request was updated concurrently by another waiter.");
        }
    }
}

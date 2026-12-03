package com.restoos.dining.service;

import com.restoos.audit.ActorType;
import com.restoos.audit.AuditService;
import com.restoos.dining.domain.CustomerSession;
import com.restoos.dining.domain.CustomerSessionStatus;
import com.restoos.dining.domain.TableSession;
import com.restoos.dining.domain.TableSessionStatus;
import com.restoos.dining.repository.CustomerSessionRepository;
import com.restoos.dining.repository.TableSessionRepository;
import com.restoos.shared.contract.SessionReadContract;
import com.restoos.shared.domain.DomainException;
import com.restoos.shared.event.SessionRevokedEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

/**
 * Manages staff-opened TableSessions, 15-min HMAC-SHA256 join codes, and single-customer isolation.
 */
@Service
public class TableSessionService implements SessionReadContract {

    private static final List<TableSessionStatus> ACTIVE_SESSION_STATUSES =
            List.of(TableSessionStatus.OPEN, TableSessionStatus.BILL_REQUESTED);

    private final TableSessionRepository tableSessionRepository;
    private final CustomerSessionRepository customerSessionRepository;
    private final JoinCodeCryptoService cryptoService;
    private final JoinAttemptRecorder joinAttemptRecorder;
    private final DiningProperties properties;
    private final AuditService auditService;
    private final ApplicationEventPublisher eventPublisher;

    public TableSessionService(
            TableSessionRepository tableSessionRepository,
            CustomerSessionRepository customerSessionRepository,
            JoinCodeCryptoService cryptoService,
            JoinAttemptRecorder joinAttemptRecorder,
            DiningProperties properties,
            AuditService auditService,
            ApplicationEventPublisher eventPublisher
    ) {
        this.tableSessionRepository = tableSessionRepository;
        this.customerSessionRepository = customerSessionRepository;
        this.cryptoService = cryptoService;
        this.joinAttemptRecorder = joinAttemptRecorder;
        this.properties = properties;
        this.auditService = auditService;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public OpenedSessionResult openSession(Long diningTableId, String tableCode, Long staffId) {
        if (tableSessionRepository.findByDiningTableIdAndStatusIn(diningTableId, ACTIVE_SESSION_STATUSES).isPresent()) {
            throw DomainException.conflict("SESSION_ALREADY_ACTIVE",
                    "Table " + tableCode + " already has an active dining session");
        }
        Instant now = Instant.now();
        String rawCode = cryptoService.generateJoinCode();
        Instant expiresAt = now.plus(properties.getJoinCodeTtlMinutes(), ChronoUnit.MINUTES);

        TableSession session = TableSession.openNew(diningTableId, tableCode, staffId, null, expiresAt, now);
        String hash = cryptoService.hashJoinCode(session.getPublicId(), rawCode);
        session.issueNewJoinCode(hash, expiresAt);

        try {
            TableSession saved = tableSessionRepository.saveAndFlush(session);
            auditService.record(ActorType.STAFF, staffId, "SESSION_OPENED", "TableSession",
                    String.valueOf(saved.getId()), null, "{\"tableCode\":\"" + tableCode + "\"}",
                    "Staff opened dining session");
            return new OpenedSessionResult(saved, rawCode);
        } catch (DataIntegrityViolationException ex) {
            throw DomainException.conflict("SESSION_ALREADY_ACTIVE",
                    "Table " + tableCode + " already has an active dining session");
        }
    }

    @Transactional
    public OpenedSessionResult regenerateJoinCode(Long tableSessionId, Long staffId) {
        TableSession session = requireOpenSession(tableSessionId);
        if (customerSessionRepository.findByTableSessionIdAndStatus(tableSessionId, CustomerSessionStatus.ACTIVE).isPresent()) {
            throw DomainException.conflict("CUSTOMER_ALREADY_BOUND",
                    "An active customer already holds this table. Use session recovery to transfer devices.");
        }
        String rawCode = cryptoService.generateJoinCode();
        Instant expiresAt = Instant.now().plus(properties.getJoinCodeTtlMinutes(), ChronoUnit.MINUTES);
        session.issueNewJoinCode(cryptoService.hashJoinCode(session.getPublicId(), rawCode), expiresAt);
        TableSession saved = tableSessionRepository.save(session);

        auditService.record(ActorType.STAFF, staffId, "JOIN_CODE_REGENERATED", "TableSession",
                String.valueOf(saved.getId()), null, "{\"expiresAt\":\"" + expiresAt + "\"}",
                "Staff regenerated joining code");
        return new OpenedSessionResult(saved, rawCode);
    }

    @Transactional
    public JoinResult joinTable(Long diningTableId, String rawCode) {
        Instant now = Instant.now();
        TableSession session = tableSessionRepository
                .findByDiningTableIdAndStatusIn(diningTableId, ACTIVE_SESSION_STATUSES)
                .orElseThrow(() -> DomainException.conflict("NO_ACTIVE_SESSION",
                        "This table does not have an open dining session. Please ask staff to open your table."));

        if (customerSessionRepository
                .findByTableSessionIdAndStatus(session.getId(), CustomerSessionStatus.ACTIVE)
                .isPresent()) {
            throw DomainException.conflict("SESSION_ALREADY_CLAIMED",
                    "Another device is already ordering for this table. Ask staff to authorise device transfer.");
        }

        if (session.getJoinAttemptCount() >= properties.getMaxJoinAttempts() || session.getJoinCodeHash() == null) {
            throw DomainException.conflict("JOIN_CODE_LOCKED",
                    "Too many failed attempts. Please ask staff for a new joining code.");
        }

        if (session.getJoinCodeUsedAt() != null) {
            throw DomainException.conflict("JOIN_CODE_ALREADY_USED",
                    "This joining code has already been used.");
        }

        if (session.getJoinCodeExpiresAt() == null || session.getJoinCodeExpiresAt().isBefore(now)) {
            throw DomainException.conflict("JOIN_CODE_EXPIRED",
                    "This joining code has expired. Please ask staff for a fresh code.");
        }

        if (!cryptoService.matchesJoinCode(session.getPublicId(), rawCode, session.getJoinCodeHash())) {
            int attempts = joinAttemptRecorder.recordFailure(session.getId(), properties.getMaxJoinAttempts());
            if (attempts >= properties.getMaxJoinAttempts()) {
                throw DomainException.conflict("JOIN_CODE_LOCKED",
                        "Maximum joining attempts reached. Please ask staff for a new joining code.");
            }
            throw DomainException.badRequest("INVALID_JOIN_CODE",
                    "Invalid joining code (" + attempts + "/" + properties.getMaxJoinAttempts() + " attempts).");
        }

        session.markJoinCodeUsed(now);
        tableSessionRepository.save(session);

        String rawToken = cryptoService.generateCustomerToken();
        CustomerSession customerSession = CustomerSession.createActive(
                session, cryptoService.hashCustomerToken(rawToken), now);
        try {
            CustomerSession savedCustomer = customerSessionRepository.saveAndFlush(customerSession);
            auditService.record(ActorType.CUSTOMER, savedCustomer.getId(), "CUSTOMER_JOINED", "TableSession",
                    String.valueOf(session.getId()), null, "{\"customerSessionId\":" + savedCustomer.getId() + "}",
                    "Customer joined table session via joining code");
            return new JoinResult(session, savedCustomer, rawToken);
        } catch (DataIntegrityViolationException ex) {
            throw DomainException.conflict("SESSION_ALREADY_CLAIMED",
                    "Another device just claimed this table. Ask staff for session recovery if needed.");
        }
    }

    @Transactional(readOnly = true)
    public Optional<CustomerSessionContext> resolveActiveCustomer(String rawCookieToken) {
        if (rawCookieToken == null || rawCookieToken.isBlank()) {
            return Optional.empty();
        }
        String tokenHash = cryptoService.hashCustomerToken(rawCookieToken);
        return customerSessionRepository.findActiveWithOpenSessionByTokenHash(tokenHash)
                .map(cs -> new CustomerSessionContext(
                        cs.getId(),
                        cs.getTableSession().getId(),
                        cs.getTableSession().getDiningTableId(),
                        cs.getTableSession().getTableCode(),
                        cs.getTableSession().getStatus().name()
                ));
    }

    @Transactional
    public OpenedSessionResult recoverCustomerSession(Long tableSessionId, Long staffId, String reason) {
        TableSession session = requireOpenSession(tableSessionId);
        Instant now = Instant.now();

        List<CustomerSession> activeCustomers = customerSessionRepository
                .findAllByTableSessionIdAndStatus(tableSessionId, CustomerSessionStatus.ACTIVE);
        for (CustomerSession cs : activeCustomers) {
            cs.revoke(staffId, reason != null ? reason : "STAFF_RECOVERY", now);
            customerSessionRepository.save(cs);
            eventPublisher.publishEvent(new SessionRevokedEvent(
                    tableSessionId, cs.getId(), "STAFF_RECOVERY", now));
        }

        String rawCode = cryptoService.generateJoinCode();
        Instant expiresAt = now.plus(properties.getJoinCodeTtlMinutes(), ChronoUnit.MINUTES);
        session.issueNewJoinCode(cryptoService.hashJoinCode(session.getPublicId(), rawCode), expiresAt);
        TableSession saved = tableSessionRepository.save(session);

        auditService.record(ActorType.STAFF, staffId, "CUSTOMER_SESSION_RECOVERED", "TableSession",
                String.valueOf(saved.getId()), null, "{\"revokedCount\":" + activeCustomers.size() + "}",
                reason != null ? reason : "Staff authorised device transfer");
        return new OpenedSessionResult(saved, rawCode);
    }

    @Transactional
    public TableSession closeSession(Long tableSessionId, Long staffId, boolean allOrdersResolvedAndBillSettled) {
        if (!allOrdersResolvedAndBillSettled) {
            throw DomainException.conflict("SESSION_CLOSE_BLOCKED",
                    "Cannot close dining session while active orders or unpaid bills remain.");
        }
        TableSession session = requireOpenSession(tableSessionId);
        Instant now = Instant.now();
        session.close(staffId, now);
        TableSession saved = tableSessionRepository.save(session);

        List<CustomerSession> activeCustomers = customerSessionRepository
                .findAllByTableSessionIdAndStatus(tableSessionId, CustomerSessionStatus.ACTIVE);
        for (CustomerSession cs : activeCustomers) {
            cs.close(staffId, now);
            customerSessionRepository.save(cs);
            eventPublisher.publishEvent(new SessionRevokedEvent(
                    tableSessionId, cs.getId(), "SESSION_CLOSED", now));
        }

        auditService.record(ActorType.STAFF, staffId, "SESSION_CLOSED", "TableSession",
                String.valueOf(saved.getId()), null, "{\"status\":\"CLOSED\"}",
                "Staff closed dining session");
        return saved;
    }

    @Transactional(readOnly = true)
    public List<TableSession> listActiveSessions() {
        return tableSessionRepository.findAllByStatusInOrderByOpenedAtDesc(ACTIVE_SESSION_STATUSES);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ActiveSessionView> findActiveSessionByTableId(Long tableId) {
        return tableSessionRepository.findByDiningTableIdAndStatusIn(tableId, ACTIVE_SESSION_STATUSES)
                .map(this::toView);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ActiveSessionView> findSessionById(Long tableSessionId) {
        return tableSessionRepository.findById(tableSessionId)
                .filter(ts -> ts.getStatus() != TableSessionStatus.CLOSED)
                .map(this::toView);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isSessionOpen(Long tableSessionId) {
        return tableSessionRepository.findById(tableSessionId)
                .map(ts -> ts.getStatus() != TableSessionStatus.CLOSED)
                .orElse(false);
    }

    private TableSession requireOpenSession(Long tableSessionId) {
        TableSession session = tableSessionRepository.findById(tableSessionId)
                .orElseThrow(() -> DomainException.notFound("SESSION_NOT_FOUND",
                        "TableSession not found: " + tableSessionId));
        if (session.getStatus() == TableSessionStatus.CLOSED) {
            throw DomainException.conflict("SESSION_ALREADY_CLOSED",
                    "TableSession " + tableSessionId + " is already closed.");
        }
        return session;
    }

    private ActiveSessionView toView(TableSession ts) {
        return new ActiveSessionView(ts.getId(), ts.getDiningTableId(), ts.getTableCode(),
                ts.getStatus().name(), ts.getOpenedAt());
    }

    public record OpenedSessionResult(TableSession session, String rawJoinCode) {
    }

    public record JoinResult(TableSession session, CustomerSession customerSession, String rawCookieToken) {
    }

    public record CustomerSessionContext(
            Long customerSessionId,
            Long tableSessionId,
            Long diningTableId,
            String tableCode,
            String sessionStatus
    ) {
    }
}


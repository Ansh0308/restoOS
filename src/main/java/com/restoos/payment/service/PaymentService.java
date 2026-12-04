package com.restoos.payment.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.restoos.audit.ActorType;
import com.restoos.audit.AuditService;
import com.restoos.billing.domain.Bill;
import com.restoos.billing.domain.BillStatus;
import com.restoos.billing.repository.BillRepository;
import com.restoos.billing.service.BillService;
import com.restoos.payment.PaymentGateway;
import com.restoos.payment.domain.PaymentAttempt;
import com.restoos.payment.domain.PaymentAttemptStatus;
import com.restoos.payment.domain.PaymentMethod;
import com.restoos.payment.domain.Refund;
import com.restoos.payment.domain.WebhookEvent;
import com.restoos.payment.repository.PaymentAttemptRepository;
import com.restoos.payment.repository.RefundRepository;
import com.restoos.payment.repository.WebhookEventRepository;
import com.restoos.shared.domain.DomainException;
import com.restoos.shared.event.BillPaidEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;

/**
 * Payment orchestration service handling Razorpay/Mock initiation, raw-body HMAC webhook verification,
 * idempotency, late/excess payment reconciliation, manual cash settlement, and linked refunds (FR-018..021, FR-027..028).
 */
@Service
public class PaymentService {

    private static final BigDecimal PAISE_DIVISOR = new BigDecimal("100");

    private final BillService billService;
    private final BillRepository billRepository;
    private final PaymentGateway paymentGateway;
    private final PaymentAttemptRepository attemptRepository;
    private final WebhookEventRepository webhookRepository;
    private final RefundRepository refundRepository;
    private final AuditService auditService;
    private final ApplicationEventPublisher eventPublisher;
    private final ObjectMapper objectMapper;

    public PaymentService(
            BillService billService,
            BillRepository billRepository,
            PaymentGateway paymentGateway,
            PaymentAttemptRepository attemptRepository,
            WebhookEventRepository webhookRepository,
            RefundRepository refundRepository,
            AuditService auditService,
            ApplicationEventPublisher eventPublisher,
            ObjectMapper objectMapper
    ) {
        this.billService = billService;
        this.billRepository = billRepository;
        this.paymentGateway = paymentGateway;
        this.attemptRepository = attemptRepository;
        this.webhookRepository = webhookRepository;
        this.refundRepository = refundRepository;
        this.auditService = auditService;
        this.eventPublisher = eventPublisher;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public PaymentAttempt initiateOnlinePayment(Long tableSessionId) {
        Bill bill = billService.getOrCalculateForSession(tableSessionId);
        if (bill.getStatus() == BillStatus.PAID || bill.getStatus() == BillStatus.SETTLED_ZERO) {
            throw DomainException.conflict("BILL_ALREADY_SETTLED", "Bill is already settled (" + bill.getStatus() + ").");
        }
        if (bill.getTotalAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw DomainException.conflict("ZERO_BILL_NO_PAYMENT", "Zero-value bill cannot be paid online.");
        }

        PaymentGateway.GatewayPaymentResponse gw = paymentGateway.createPayment(
                new PaymentGateway.GatewayPaymentRequest(
                        bill.getId(),
                        tableSessionId,
                        bill.getBillVersion(),
                        bill.getTotalAmount(),
                        "INR",
                        "BILL-" + bill.getId() + "-V" + bill.getBillVersion(),
                        Map.of("tableSessionId", String.valueOf(tableSessionId))
                )
        );

        PaymentAttempt attempt = attemptRepository.save(PaymentAttempt.initiatedOnline(
                bill.getId(),
                bill.getBillVersion(),
                gw.provider(),
                gw.gatewayOrderId(),
                bill.getTotalAmount(),
                "INR"
        ));
        bill.markPaymentPending();
        billRepository.save(bill);

        auditService.record(
                ActorType.CUSTOMER,
                tableSessionId,
                "PAYMENT_INITIATED",
                "PaymentAttempt",
                String.valueOf(attempt.getId()),
                null,
                "{\"gatewayOrderId\":\"" + gw.gatewayOrderId() + "\",\"billVersion\":" + bill.getBillVersion() + "}",
                "Customer initiated online payment"
        );
        return attempt;
    }

    @Transactional
    public WebhookResult processWebhook(
            String provider,
            String eventId,
            String eventType,
            byte[] rawBody,
            String signatureHeader
    ) {
        if (webhookRepository.findByProviderAndProviderEventId(provider, eventId).isPresent()) {
            return new WebhookResult("IGNORED_DUPLICATE", null);
        }

        String payloadHash = sha256Hex(rawBody);
        if (!paymentGateway.verifyWebhookSignature(rawBody, signatureHeader)) {
            webhookRepository.save(new WebhookEvent(
                    provider, eventId, eventType, false, payloadHash, "REJECTED_INVALID_SIG"));
            auditService.record(ActorType.SYSTEM, null, "WEBHOOK_INVALID_SIGNATURE",
                    "WebhookEvent", eventId, null, null, "Rejected webhook with invalid HMAC signature");
            throw DomainException.unauthorized("INVALID_WEBHOOK_SIGNATURE", "Invalid Razorpay webhook signature.");
        }

        JsonNode root;
        try {
            root = objectMapper.readTree(rawBody);
        } catch (Exception ex) {
            webhookRepository.save(new WebhookEvent(
                    provider, eventId, eventType, true, payloadHash, "FAILED_VALIDATION"));
            throw DomainException.badRequest("INVALID_WEBHOOK_JSON", "Malformed webhook JSON payload.");
        }

        JsonNode paymentEntity = root.path("payload").path("payment").path("entity");
        String gatewayOrderId = paymentEntity.path("order_id").asText(null);
        String gatewayPaymentId = paymentEntity.path("id").asText(null);
        String currency = paymentEntity.path("currency").asText("");
        long amountPaise = paymentEntity.path("amount").asLong(-1L);

        if (gatewayOrderId == null || amountPaise <= 0) {
            webhookRepository.save(new WebhookEvent(
                    provider, eventId, eventType, true, payloadHash, "FAILED_VALIDATION"));
            throw DomainException.badRequest("INVALID_WEBHOOK_PAYLOAD", "Missing order_id or positive amount.");
        }

        PaymentAttempt attempt = attemptRepository.findByGatewayOrderId(gatewayOrderId)
                .orElseThrow(() -> DomainException.notFound("PAYMENT_ATTEMPT_NOT_FOUND",
                        "No PaymentAttempt for gatewayOrderId: " + gatewayOrderId));

        Bill bill = billRepository.findWithLinesById(attempt.getBillId())
                .orElseThrow(() -> DomainException.notFound("BILL_NOT_FOUND", "Bill not found: " + attempt.getBillId()));

        BigDecimal webhookAmount = BigDecimal.valueOf(amountPaise).divide(PAISE_DIVISOR, 2, RoundingMode.HALF_UP);
        if (!"INR".equalsIgnoreCase(currency) || webhookAmount.compareTo(attempt.getAmount()) != 0) {
            attempt.markFailed(gatewayPaymentId,
                    "Amount/currency mismatch: got " + currency + " " + webhookAmount);
            attemptRepository.save(attempt);
            webhookRepository.save(new WebhookEvent(
                    provider, eventId, eventType, true, payloadHash, "FAILED_VALIDATION"));
            auditService.record(ActorType.SYSTEM, null, "PAYMENT_VALIDATION_FAILED",
                    "PaymentAttempt", String.valueOf(attempt.getId()), null, null, attempt.getFailureReason());
            return new WebhookResult("FAILED_VALIDATION", attempt.getId());
        }

        // Late/excess online payment after manual cash OR stale bill_version -> reconciliation queue
        if (bill.getStatus() == BillStatus.PAID || attempt.getBillVersionAtCreation() != bill.getBillVersion()) {
            String conflictReason = bill.getStatus() == BillStatus.PAID
                    ? "Late online capture after bill was already PAID (manual cash or prior capture)."
                    : "Stale bill_version (" + attempt.getBillVersionAtCreation() + " vs " + bill.getBillVersion() + ").";
            attempt.markConflictReconciliation(gatewayPaymentId, conflictReason);
            attemptRepository.save(attempt);
            webhookRepository.save(new WebhookEvent(
                    provider, eventId, eventType, true, payloadHash, "CONFLICT_RECONCILIATION"));
            auditService.record(ActorType.SYSTEM, null, "PAYMENT_CONFLICT_RECONCILIATION",
                    "PaymentAttempt", String.valueOf(attempt.getId()), null, null, conflictReason);
            return new WebhookResult("CONFLICT_RECONCILIATION", attempt.getId());
        }

        Instant now = Instant.now();
        attempt.markSuccessful(gatewayPaymentId, now);
        attemptRepository.save(attempt);

        bill.markPaid(now);
        billRepository.save(bill);

        webhookRepository.save(new WebhookEvent(
                provider, eventId, eventType, true, payloadHash, "PROCESSED"));
        auditService.record(ActorType.SYSTEM, null, "PAYMENT_VERIFIED_PAID",
                "Bill", String.valueOf(bill.getId()), null,
                "{\"gatewayPaymentId\":\"" + gatewayPaymentId + "\",\"amount\":" + attempt.getAmount() + "}",
                "Verified online payment via webhook");

        eventPublisher.publishEvent(new BillPaidEvent(
                bill.getId(), bill.getTableSessionId(), bill.getTotalAmount(), attempt.getMethod().name(), now));
        return new WebhookResult("PROCESSED", attempt.getId());
    }

    @Transactional
    public PaymentAttempt recordManualCashPayment(Long billId, BigDecimal amount, Long staffId) {
        Bill bill = billRepository.findWithLinesById(billId)
                .orElseThrow(() -> DomainException.notFound("BILL_NOT_FOUND", "Bill not found: " + billId));
        if (bill.getStatus() == BillStatus.PAID || bill.getStatus() == BillStatus.SETTLED_ZERO) {
            throw DomainException.conflict("BILL_ALREADY_SETTLED", "Bill #" + billId + " is already settled.");
        }
        if (amount == null || amount.compareTo(bill.getTotalAmount()) != 0) {
            throw DomainException.badRequest("FULL_SETTLEMENT_REQUIRED",
                    "MVP requires full settlement matching bill total (" + bill.getTotalAmount() + ").");
        }

        Instant now = Instant.now();
        PaymentAttempt attempt = attemptRepository.save(PaymentAttempt.manualCash(
                bill.getId(), bill.getBillVersion(), amount, "INR", staffId, now));
        bill.markPaid(now);
        billRepository.save(bill);

        auditService.record(ActorType.STAFF, staffId, "MANUAL_CASH_RECORDED",
                "Bill", String.valueOf(bill.getId()), null,
                "{\"amount\":" + amount + ",\"attemptId\":" + attempt.getId() + "}",
                "Authorised manual cash settlement");

        eventPublisher.publishEvent(new BillPaidEvent(
                bill.getId(), bill.getTableSessionId(), bill.getTotalAmount(), PaymentMethod.CASH.name(), now));
        return attempt;
    }

    @Transactional
    public Refund initiateRefund(Long paymentAttemptId, BigDecimal amount, String reason, Long staffId) {
        if (reason == null || reason.isBlank()) {
            throw DomainException.badRequest("REFUND_REASON_REQUIRED", "Refund reason is mandatory.");
        }
        PaymentAttempt attempt = getAttempt(paymentAttemptId);
        if (attempt.getStatus() != PaymentAttemptStatus.SUCCESSFUL
                && attempt.getStatus() != PaymentAttemptStatus.CONFLICT_RECONCILIATION_REQUIRED) {
            throw DomainException.conflict("ATTEMPT_NOT_REFUNDABLE",
                    "Only SUCCESSFUL or CONFLICT_RECONCILIATION_REQUIRED attempts can be refunded.");
        }

        BigDecimal alreadyRefunded = refundRepository.findByPaymentAttemptIdOrderByCreatedAtDesc(paymentAttemptId)
                .stream()
                .map(Refund::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal remaining = attempt.getAmount().subtract(alreadyRefunded);
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0 || amount.compareTo(remaining) > 0) {
            throw DomainException.badRequest("INVALID_REFUND_AMOUNT",
                    "Refund amount must be positive and <= remaining refundable amount (" + remaining + ").");
        }

        String gatewayRefundId = null;
        String refundStatus = "PROCESSED";
        if (attempt.getMethod() == PaymentMethod.RAZORPAY && attempt.getGatewayPaymentId() != null) {
            PaymentGateway.GatewayRefundResponse gwRefund = paymentGateway.initiateRefund(
                    attempt.getGatewayPaymentId(), amount, reason.trim());
            gatewayRefundId = gwRefund.gatewayRefundId();
            refundStatus = gwRefund.status();
        }

        Refund savedRefund = refundRepository.save(new Refund(
                attempt.getId(), attempt.getBillId(), amount, reason, gatewayRefundId, refundStatus, staffId));

        Bill bill = billRepository.findWithLinesById(attempt.getBillId())
                .orElseThrow(() -> DomainException.notFound("BILL_NOT_FOUND", "Bill not found: " + attempt.getBillId()));
        if (attempt.getStatus() == PaymentAttemptStatus.SUCCESSFUL && bill.getStatus() == BillStatus.PAID) {
            boolean fullRefund = alreadyRefunded.add(amount).compareTo(bill.getTotalAmount()) >= 0;
            bill.markRefunded(fullRefund);
            billRepository.save(bill);
        }

        auditService.record(ActorType.STAFF, staffId, "REFUND_INITIATED",
                "Refund", String.valueOf(savedRefund.getId()), null,
                "{\"attemptId\":" + attempt.getId() + ",\"amount\":" + amount + ",\"status\":\"" + refundStatus + "\"}",
                reason.trim());
        return savedRefund;
    }

    @Transactional(readOnly = true)
    public PaymentAttempt getAttempt(Long id) {
        return attemptRepository.findById(id)
                .orElseThrow(() -> DomainException.notFound("PAYMENT_ATTEMPT_NOT_FOUND", "Payment attempt not found: " + id));
    }

    @Transactional(readOnly = true)
    public List<PaymentAttempt> listAllAttempts() {
        return attemptRepository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional(readOnly = true)
    public List<PaymentAttempt> listReconciliationConflicts() {
        return attemptRepository.findByStatusOrderByCreatedAtDesc(PaymentAttemptStatus.CONFLICT_RECONCILIATION_REQUIRED);
    }

    @Transactional(readOnly = true)
    public List<Refund> listAllRefunds() {
        return refundRepository.findAllByOrderByCreatedAtDesc();
    }

    private static String sha256Hex(byte[] data) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(data));
        } catch (Exception ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }

    public record WebhookResult(String processingStatus, Long paymentAttemptId) {
    }
}


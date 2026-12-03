package com.restoos.payment;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Deterministic test/demo PaymentGateway implementation active when Razorpay is disabled (ADR-008).
 */
@Component
@ConditionalOnProperty(name = "restoos.razorpay.enabled", havingValue = "false", matchIfMissing = true)
public class MockPaymentGateway implements PaymentGateway {

    public static final String MOCK_WEBHOOK_SECRET = "mock-webhook-secret";

    private final Map<String, GatewayPaymentStatus> orders = new ConcurrentHashMap<>();

    @Override
    public GatewayPaymentResponse createPayment(GatewayPaymentRequest request) {
        String orderId = "mock_order_" + UUID.randomUUID().toString().substring(0, 12);
        BigDecimal normalized = request.amount().setScale(2, RoundingMode.HALF_UP);
        orders.put(orderId, new GatewayPaymentStatus(orderId, null, "CREATED", BigDecimal.ZERO, request.currency()));
        return new GatewayPaymentResponse(
                "MOCK",
                orderId,
                "CREATED",
                normalized,
                request.currency(),
                "mock://checkout/" + orderId
        );
    }

    @Override
    public GatewayPaymentStatus fetchStatus(String gatewayOrderId) {
        return orders.getOrDefault(gatewayOrderId,
                new GatewayPaymentStatus(gatewayOrderId, null, "NOT_FOUND", BigDecimal.ZERO, "INR"));
    }

    @Override
    public boolean verifyWebhookSignature(byte[] rawBody, String signatureHeader) {
        if (rawBody == null || signatureHeader == null || signatureHeader.isBlank()) {
            return false;
        }
        String expected = computeHmacSha256Hex(rawBody, MOCK_WEBHOOK_SECRET);
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                signatureHeader.trim().toLowerCase().getBytes(StandardCharsets.UTF_8)
        );
    }

    @Override
    public GatewayRefundResponse initiateRefund(String gatewayPaymentId, BigDecimal amount, String reason) {
        String refundId = "mock_rfnd_" + UUID.randomUUID().toString().substring(0, 12);
        return new GatewayRefundResponse(
                refundId,
                gatewayPaymentId,
                amount.setScale(2, RoundingMode.HALF_UP),
                "PROCESSED"
        );
    }

    public void markPaidForTest(String gatewayOrderId, BigDecimal amountPaid) {
        String paymentId = "mock_pay_" + UUID.randomUUID().toString().substring(0, 12);
        orders.put(gatewayOrderId, new GatewayPaymentStatus(
                gatewayOrderId,
                paymentId,
                "PAID",
                amountPaid.setScale(2, RoundingMode.HALF_UP),
                "INR"
        ));
    }

    public static String computeHmacSha256Hex(byte[] rawBody, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(rawBody));
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to compute HMAC-SHA256", ex);
        }
    }
}


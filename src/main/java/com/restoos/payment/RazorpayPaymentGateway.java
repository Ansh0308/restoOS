package com.restoos.payment;

import com.razorpay.Order;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import com.razorpay.Refund;
import com.restoos.shared.domain.DomainException;
import org.json.JSONObject;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * Live/Test-Mode Razorpay PaymentGateway adapter using Orders + Standard Checkout fallback (Q-P2-02).
 * Active only when restooos.razorpay.enabled=true with env-var credentials.
 */
@Component
@ConditionalOnProperty(name = "restoos.razorpay.enabled", havingValue = "true")
public class RazorpayPaymentGateway implements PaymentGateway {

    private static final BigDecimal PAISE_MULTIPLIER = new BigDecimal("100");

    private final RazorpayProperties properties;

    public RazorpayPaymentGateway(RazorpayProperties properties) {
        this.properties = properties;
    }

    @Override
    public GatewayPaymentResponse createPayment(GatewayPaymentRequest request) {
        try {
            RazorpayClient client = new RazorpayClient(properties.getKeyId(), properties.getKeySecret());
            long amountInPaise = request.amount().multiply(PAISE_MULTIPLIER).longValueExact();

            JSONObject orderRequest = new JSONObject();
            orderRequest.put("amount", amountInPaise);
            orderRequest.put("currency", request.currency());
            orderRequest.put("receipt", request.receiptReference());

            Order created = client.orders.create(orderRequest);
            String gatewayOrderId = created.get("id");
            String status = created.get("status");

            return new GatewayPaymentResponse(
                    "RAZORPAY",
                    gatewayOrderId,
                    status != null ? status.toUpperCase() : "CREATED",
                    request.amount().setScale(2, RoundingMode.HALF_UP),
                    request.currency(),
                    gatewayOrderId
            );
        } catch (RazorpayException ex) {
            throw DomainException.conflict("RAZORPAY_ORDER_FAILED", "Failed to create Razorpay order: " + ex.getMessage());
        }
    }

    @Override
    public GatewayPaymentStatus fetchStatus(String gatewayOrderId) {
        try {
            RazorpayClient client = new RazorpayClient(properties.getKeyId(), properties.getKeySecret());
            Order order = client.orders.fetch(gatewayOrderId);
            String status = order.get("status");
            int amountPaise = order.get("amount_paid");
            BigDecimal paid = BigDecimal.valueOf(amountPaise).divide(PAISE_MULTIPLIER, 2, RoundingMode.HALF_UP);
            return new GatewayPaymentStatus(gatewayOrderId, null, status != null ? status.toUpperCase() : "CREATED", paid, "INR");
        } catch (RazorpayException ex) {
            throw DomainException.conflict("RAZORPAY_FETCH_FAILED", "Failed to fetch Razorpay order status: " + ex.getMessage());
        }
    }

    @Override
    public boolean verifyWebhookSignature(byte[] rawBody, String signatureHeader) {
        if (rawBody == null || signatureHeader == null || signatureHeader.isBlank()
                || properties.getWebhookSecret() == null || properties.getWebhookSecret().isBlank()) {
            return false;
        }
        String expected = MockPaymentGateway.computeHmacSha256Hex(rawBody, properties.getWebhookSecret());
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                signatureHeader.trim().toLowerCase().getBytes(StandardCharsets.UTF_8)
        );
    }

    @Override
    public GatewayRefundResponse initiateRefund(String gatewayPaymentId, BigDecimal amount, String reason) {
        try {
            RazorpayClient client = new RazorpayClient(properties.getKeyId(), properties.getKeySecret());
            long amountInPaise = amount.multiply(PAISE_MULTIPLIER).longValueExact();
            JSONObject refundRequest = new JSONObject();
            refundRequest.put("amount", amountInPaise);
            refundRequest.put("notes", new JSONObject().put("reason", reason));

            Refund refund = client.payments.refund(gatewayPaymentId, refundRequest);
            return new GatewayRefundResponse(
                    refund.get("id"),
                    gatewayPaymentId,
                    amount.setScale(2, RoundingMode.HALF_UP),
                    "INITIATED"
            );
        } catch (RazorpayException ex) {
            throw DomainException.conflict("RAZORPAY_REFUND_FAILED", "Failed to initiate Razorpay refund: " + ex.getMessage());
        }
    }
}


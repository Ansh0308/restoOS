package com.restoos.payment;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Provider-agnostic payment gateway abstraction (ADR-008, 14-BILLING-AND-RAZORPAY-ARCHITECTURE.md).
 * Implemented by MockPaymentGateway (dev/test) and RazorpayPaymentGateway (T-05.1).
 */
public interface PaymentGateway {

    GatewayPaymentResponse createPayment(GatewayPaymentRequest request);

    GatewayPaymentStatus fetchStatus(String gatewayOrderId);

    boolean verifyWebhookSignature(byte[] rawBody, String signatureHeader);

    GatewayRefundResponse initiateRefund(String gatewayPaymentId, BigDecimal amount, String reason);

    record GatewayPaymentRequest(
            Long billId,
            Long tableSessionId,
            long billVersion,
            BigDecimal amount,
            String currency,
            String receiptReference,
            Map<String, String> notes
    ) {
    }

    record GatewayPaymentResponse(
            String provider,
            String gatewayOrderId,
            String status,
            BigDecimal amount,
            String currency,
            String checkoutPayload
    ) {
    }

    record GatewayPaymentStatus(
            String gatewayOrderId,
            String gatewayPaymentId,
            String status,
            BigDecimal amountPaid,
            String currency
    ) {
    }

    record GatewayRefundResponse(
            String gatewayRefundId,
            String gatewayPaymentId,
            BigDecimal amount,
            String status
    ) {
    }
}


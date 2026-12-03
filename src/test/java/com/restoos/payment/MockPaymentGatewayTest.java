package com.restoos.payment;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * TST-PAY-001: Verifies PaymentGateway contract via MockPaymentGateway
 * (createPayment, fetchStatus, raw-body HMAC webhook signature verification, initiateRefund).
 */
class MockPaymentGatewayTest {

    private final MockPaymentGateway gateway = new MockPaymentGateway();

    @Test
    void supportsPaymentCreationStatusFetchHmacVerifyAndRefund() {
        PaymentGateway.GatewayPaymentResponse created = gateway.createPayment(
                new PaymentGateway.GatewayPaymentRequest(
                        101L, 12L, 1L, new BigDecimal("525.00"), "INR", "BILL-101", Map.of("table", "T-05")
                )
        );
        assertThat(created.provider()).isEqualTo("MOCK");
        assertThat(created.status()).isEqualTo("CREATED");
        assertThat(created.amount()).isEqualByComparingTo("525.00");
        assertThat(created.gatewayOrderId()).startsWith("mock_order_");

        gateway.markPaidForTest(created.gatewayOrderId(), new BigDecimal("525.00"));
        PaymentGateway.GatewayPaymentStatus status = gateway.fetchStatus(created.gatewayOrderId());
        assertThat(status.status()).isEqualTo("PAID");
        assertThat(status.amountPaid()).isEqualByComparingTo("525.00");

        byte[] rawBody = "{\"event\":\"payment.captured\"}".getBytes(StandardCharsets.UTF_8);
        String validSig = MockPaymentGateway.computeHmacSha256Hex(rawBody, MockPaymentGateway.MOCK_WEBHOOK_SECRET);
        assertThat(gateway.verifyWebhookSignature(rawBody, validSig)).isTrue();
        assertThat(gateway.verifyWebhookSignature(rawBody, "tampered-signature")).isFalse();

        PaymentGateway.GatewayRefundResponse refund = gateway.initiateRefund(
                status.gatewayPaymentId(), new BigDecimal("525.00"), "Staff post-acceptance cancellation");
        assertThat(refund.status()).isEqualTo("PROCESSED");
        assertThat(refund.gatewayRefundId()).startsWith("mock_rfnd_");
    }
}


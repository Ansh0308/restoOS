package com.restoos.payment.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.restoos.payment.service.PaymentService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * Raw-body Razorpay webhook endpoint (FR-020, CSRF-exempt, HMAC-SHA256 verified).
 */
@RestController
public class RazorpayWebhookController {

    private final PaymentService paymentService;
    private final ObjectMapper objectMapper;

    public RazorpayWebhookController(PaymentService paymentService, ObjectMapper objectMapper) {
        this.paymentService = paymentService;
        this.objectMapper = objectMapper;
    }

    @PostMapping("/api/webhooks/razorpay")
    public ResponseEntity<PaymentService.WebhookResult> receiveWebhook(
            @RequestBody byte[] rawBody,
            @RequestHeader(name = "X-Razorpay-Signature", required = false) String signature,
            @RequestHeader(name = "X-Razorpay-Event-Id", required = false) String headerEventId
    ) {
        String eventId = headerEventId;
        String eventType = "payment.captured";
        try {
            JsonNode root = objectMapper.readTree(new String(rawBody, StandardCharsets.UTF_8));
            if ((eventId == null || eventId.isBlank()) && root.hasNonNull("event_id")) {
                eventId = root.get("event_id").asText();
            }
            if (root.hasNonNull("event")) {
                eventType = root.get("event").asText();
            }
        } catch (Exception ignored) {
            // Invalid JSON is handled after raw-body HMAC verification inside PaymentService
        }
        if (eventId == null || eventId.isBlank()) {
            eventId = "evt_" + UUID.randomUUID();
        }

        PaymentService.WebhookResult result = paymentService.processWebhook(
                "RAZORPAY", eventId, eventType, rawBody, signature);
        return ResponseEntity.ok(result);
    }
}


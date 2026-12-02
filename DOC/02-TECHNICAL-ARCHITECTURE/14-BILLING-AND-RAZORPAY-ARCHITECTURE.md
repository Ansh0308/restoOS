# Billing and Razorpay Payment Architecture — RestoOS (`Q-P2-02`)

**Document Status:** `DESIGNED` — `REVIEW REQUIRED`  
**Last Updated:** 2026-12-02  

---

## 1. Razorpay Capability Research & Fallback Strategy (`Q-P2-02`)

Based on official Razorpay documentation (verified `2026-12-02`):
- **Dynamic UPI QR Codes (`POST /v1/payments/qr_codes`):** Emits `qr_code.created`, `qr_code.credited`, and `qr_code.closed` webhooks. Requires merchant account activation for QR Codes API.
- **Razorpay Orders + Standard Checkout / Payment Links (`com.razorpay:razorpay-java` 1.4.x):** Widely available in Test Mode (`razorpayClient.orders.create(...)` with `amount` in paise and `currency = "INR"`). Emits `payment.captured` / `order.paid` and supports `Utils.verifyPaymentSignature(...)`.
- **Webhook Verification Rule:** Every webhook uses header `X-Razorpay-Signature` (HMAC-SHA256 using `RAZORPAY_WEBHOOK_SECRET` over the **raw, unparsed request body bytes**). Test mode requires a public HTTPS endpoint (e.g., tunnel) to receive webhooks.
- **Architecture Impact:** `PaymentGateway` interface supports `createPaymentRequest(...)` returning either a dynamic QR image/payload *or* a Razorpay Checkout/Payment Link order payload. During Phase 02/Impl. Phase 2 integration, if the test account lacks QR Codes API activation, **Razorpay Orders + UPI/Checkout** serves as the supported fallback without changing core billing/reconciliation logic.

---

## 2. Java Payment Abstraction (`ADR-008`)

```java
// Conceptual Java Interface (Phase 02 Design — Not Implemented)
public interface PaymentGateway {
    GatewayPaymentResponse createPayment(GatewayPaymentRequest request);
    GatewayPaymentStatus fetchStatus(String gatewayOrderId);
    boolean verifyWebhookSignature(byte[] rawBody, String signatureHeader);
    GatewayRefundResponse initiateRefund(String gatewayPaymentId, BigDecimal amount, String reason);
}
```
- **`RazorpayPaymentGateway`:** Uses `razorpay-java` SDK (`RAZORPAY_KEY_ID`, `RAZORPAY_KEY_SECRET`, `RAZORPAY_WEBHOOK_SECRET` via env vars). Separate `test` and `prod` Spring profiles.
- **`MockPaymentGateway`:** Deterministic in-memory/test implementation for JUnit, Testcontainers, and offline academic demos.

---

## 3. Bill Calculation & Consistency (`BigDecimal` + `bill_version`)

- **Calculation Sequence (`DEC-011`):**
  1. Sum active (non-cancelled, non-rejected) `OrderItem.lineTotal` snapshots → `subtotal`.
  2. Apply configured `discount_amount` (if any).
  3. Apply configured `service_charge` (if enabled).
  4. Calculate `tax_amount` per `tax_config_json` (supporting tax-exclusive addition or tax-inclusive extraction; no hardcoded GST rate).
  5. Apply configured `rounding_adjustment` → `total_amount` (`NUMERIC(12,2)`).
- **Bill-Version Guard (`ADR-009`):** When a customer initiates a Razorpay payment, `PaymentAttempt.billVersionAtCreation` captures `Bill.billVersion`. Ordering new items or cancelling items while a payment is `INITIATED`/`PENDING` is either blocked during checkout or increments `billVersion` and expires the stale `PaymentAttempt`, preventing payment of an outdated amount.
- **Verification Invariants:** A `Bill` becomes `PAID` **only** when (a) Razorpay webhook HMAC + server-side status + `INR` currency + `amount == Bill.totalAmount` all match (processed idempotently via `webhook_events`), or (b) authorised Cashier/Manager/Owner records full cash/terminal payment with `AuditEvent`. Refunds create separate `Refund` records linked to `PaymentAttempt` and `Bill`.

---

## 4. Financial Consistency & Edge-Case Matrix

| Scenario | Architectural Handling |
|---|---|
| **Multiple orders → one combined bill** | `Bill` aggregates all non-cancelled, non-rejected `OrderItem` snapshots in the `TableSession`. |
| **Full settlement only** | MVP rejects partial payments; `PaymentAttempt.amount` must equal `Bill.totalAmount`. |
| **Additional orders before/during payment** | Before payment: `Bill` recalculates & increments `billVersion`. During active `PENDING` payment: blocked until attempt expires/fails, or increments `billVersion` & invalidates stale attempt (`ADR-009`). |
| **Duplicate payment attempts / callbacks** | Multiple retries allowed while `UNPAID`; duplicate Razorpay webhooks deduplicated via `UQ(provider, provider_event_id)` in `webhook_events`. |
| **Late online payment after manual cash settlement** | **Never silently discarded.** Recorded as `PaymentAttempt` (`CONFLICT_RECONCILIATION_REQUIRED` / `EXCESS_PAYMENT`), flagged on Owner/Cashier reconciliation queue, and resolved via an audited Razorpay `Refund`. |
| **Amount / currency mismatch or ambiguous webhook** | Never marks `Bill` `PAID`; recorded as `FAILED` / `RECONCILIATION_REQUIRED` with `AuditEvent` for staff investigation. |
| **Delayed / out-of-order webhooks** | Ignored idempotently if matching an already `SUCCESSFUL` `PaymentAttempt`; if a stale `EXPIRED` attempt receives a late capture, flagged for refund reconciliation. |
| **Refunds after cancellation** | Creates a separate linked `Refund` record (`PaymentAttempt` preserved); `Bill` transitions to `PARTIALLY_REFUNDED` or `REFUNDED`. |
| **Zero-value bills & fully cancelled sessions** | If all orders are `CANCELLED`/`REJECTED` (`totalAmount == 0.00`), `Bill` moves to `SETTLED_ZERO` without a fictitious payment, allowing `TableSession` closure. |
| **Dining-session closure** | Blocked until all orders are `SERVED`/`CANCELLED`/`REJECTED` AND `Bill` is `PAID` or `SETTLED_ZERO`. |


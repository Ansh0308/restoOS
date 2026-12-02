---
name: restoos-razorpay-integration
description: Protect RestoOS billing, BigDecimal precision, Razorpay PaymentGateway abstraction, raw-body webhook verification, and reconciliation.
---

# RestoOS Razorpay Integration

## When to Use
Activate during `IMP-2.4` and `IMP-2.5` (billing, Razorpay integration, webhooks, manual cash, refunds, reconciliation).

## Mandatory Rules (`DOC/02-TECHNICAL-ARCHITECTURE/14-BILLING-AND-RAZORPAY-ARCHITECTURE.md`)
- **Abstraction:** All gateway calls go through `PaymentGateway` (`RazorpayPaymentGateway` + `MockPaymentGateway`).
- **Test Mode & Credentials:** Use Razorpay Test Mode for dev/demos; inject `RAZORPAY_KEY_ID`, `RAZORPAY_KEY_SECRET`, `RAZORPAY_WEBHOOK_SECRET` via env vars only. Verify account QR Codes API capability before assuming dynamic QR support (`Q-P2-02`).
- **Verification Invariants:** Never mark `Bill` `PAID` on browser redirect or screenshot. Verify raw-body `X-Razorpay-Signature` HMAC-SHA256, `INR` currency, `amount == Bill.totalAmount`, `bill_version`, and idempotency via `webhook_events`.
- **Edge Cases:** Handle excess/late online payments after cash via `CONFLICT_RECONCILIATION_REQUIRED` + linked `Refund`, and zero-amount cancelled sessions via `SETTLED_ZERO`.


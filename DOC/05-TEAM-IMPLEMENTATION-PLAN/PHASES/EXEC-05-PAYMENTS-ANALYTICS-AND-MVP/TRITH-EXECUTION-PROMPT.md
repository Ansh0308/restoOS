# AI IDE Execution Prompt — Trith (`EXEC-05` / `T-05.1`)

- **Role:** Senior Java Payments & Security Engineer. **Developer:** Trith | **Task:** `T-05.1` (8 pts) | **Branch:** `feat/trith/t-05-1-razorpay-payments`.
- **Context:** Read `AGENTS.md`, `TRITH-TODO.md`, `14-BILLING-AND-RAZORPAY-ARCHITECTURE.md` (all sections), `07-DATABASE-DATA-DICTIONARY.md` (`payment_attempts`, `webhook_events`, `refunds`), `CUS-09`, `10`, `OWN-13`, `14`.
- **Scope:**
  1. **Step 1 (`Q-P2-02`):** Verify Razorpay Test-Mode account capability for QR Codes API vs. Orders/Checkout fallback (via env-var credentials—never commit keys).
  2. **Step 2:** `V9__payments_webhooks_and_refunds.sql`, `RazorpayPaymentGateway`, raw-body `X-Razorpay-Signature` HMAC-SHA256 webhook controller, `webhook_events` idempotency, `INR` + `bill_version` + amount match, `CONFLICT_RECONCILIATION_REQUIRED` for late/excess payments after cash, manual cash settlement, linked `Refund`s, `CUS-09`, `10`, `OWN-13`, `14`.
- **Exclusions:** Never mark `Bill` `PAID` on browser redirect alone; no split/partial payments.
- **Skills:** `java-springboot`, `spring-security`, `restoos-razorpay-integration`, `restoos-database-migrations`, `restoos-testing`.
- **Tests & Done:** `TST-PAY-002`–`005`, `TST-REC-001`, `TST-CAN-001` (using `MockPaymentGateway` + Razorpay Test Mode plan). Update `PROGRESS/TRITH-PROGRESS.md`. PR for Bhavin. **Stop after `T-05.1`.**


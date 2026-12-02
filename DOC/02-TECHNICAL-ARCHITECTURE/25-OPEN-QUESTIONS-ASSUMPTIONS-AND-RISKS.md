# Open Questions, Assumptions, and Risks — Phase 02

**Document Status:** `DESIGNED` — `REVIEW REQUIRED`  
**Last Updated:** 2026-12-02  

---

## 1. Remaining Technical & Commercial Questions

| ID | Category | Question / Dependency | Impact | When Needed |
|---|---|---|---|---|
| `Q-P2-02` | External (Razorpay) | Does the owner's Razorpay account/test mode have **QR Codes API** (`POST /v1/payments/qr_codes`) enabled, or should Phase 2 use **Razorpay Orders + UPI/Checkout**? | Determines exact Razorpay UI flow (`14-BILLING-AND-RAZORPAY-ARCHITECTURE.md`). | Before `IMP-2.5` |
| `Q-P2-05` | UX/Security (`RESOLVED`) | **Approved:** **15-minute** Join Code TTL, single-use, server-keyed `HMAC-SHA256`, max 5 failed attempts, expiry does not terminate active `CustomerSession`. | Implemented in `12-CUSTOMER-SESSION-AND-QR-SECURITY.md` & `ADR-004`. | Resolved |
| `Q-P2-06` | Waiter UX (`RESOLVED`) | **Approved:** **Mandatory** internal `DeliveryClaim` + `DeliveryClaimItem` before `Mark Served`. | Implemented in `13-KITCHEN-AND-WAITER-ARCHITECTURE.md` & `ADR-006`. | Resolved |
| `Q-PRE-01` | Pre-Commercial | Confirm real pilot restaurant, actual GST/invoice format, service-charge policy, data retention/deletion policy, and privacy notice. | Required for real restaurant launch (not academic demo). | Before Commercial Pilot |

---

## 2. Architecture Assumptions & Risks

- **Assumptions:** Single-node modular monolith handles single-restaurant concurrency cleanly; PostgreSQL `NUMERIC(12,2)` + Java `BigDecimal` satisfies INR precision; Testcontainers runs cleanly on the developer's Docker setup.
- **Key Technical Risks:**
  - `RISK-A1` (Razorpay webhook tunnel in dev): Mitigated by `MockPaymentGateway` for offline dev/CI + HTTPS tunnel (e.g., zrok) for test-mode webhook testing.
  - `RISK-A2` (LAN QR access): Mitigated by `RESTOOS_PUBLIC_BASE_URL` configuration (`18-ENVIRONMENTS-DOCKER-AND-DEPLOYMENT-PLAN.md`).
  - `RISK-A3` (Prep-issue vs. bill adjustment): Mitigated by blocking `READY` while `PreparationIssue` is `OPEN` and requiring explicit staff resolution or item cancellation.


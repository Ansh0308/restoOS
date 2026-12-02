# Testing and Verification Strategy — RestoOS

**Document Status:** `DESIGNED` — `REVIEW REQUIRED`  
**Test Execution Status:** All tests are `NOT RUN` (no application code exists yet)  
**Last Updated:** 2026-12-02  

---

## 1. Testing Baseline
- **Unit Tests:** JUnit 5 + Mockito (`Order` 5-state machine, `Order.recomputeStatusFromItems()`, `BigDecimal` bill calculation & rounding, Razorpay HMAC helper).
- **Integration Tests:** `@SpringBootTest` + **Testcontainers (`PostgreSQLContainer`)** verifying Flyway migrations, partial unique indexes (`uq_table_one_active_session`, `uq_session_one_active_customer`), optimistic locking (`@Version`), idempotency keys, and Spring Security RBAC.
- **Real-Time STOMP Tests:** Authenticated WebSocket client tests verifying post-commit delivery, `CustomerSession` topic isolation, and reconnect HTTP resync (`SUP-OPS-001`).
- **Payment Tests:** `MockPaymentGateway` + Razorpay Test Mode plan covering valid/invalid `X-Razorpay-Signature`, amount/currency mismatch, duplicate webhook (`webhook_events`), pending/expired/failed states, refund records, and manual cash audit.
- **Browser E2E (Future Impl. Phase 2):** Evaluate Playwright or Selenium for Thymeleaf/JS end-to-end acceptance scenarios (not installed now).

## 2. Planned Acceptance Test Suite (`TST-*`)

| Test ID | Scenario | Target Reqs |
|---|---|---|
| `TST-SEC-001`–`004` | Staff RBAC (403 on cross-role), QR + join code bind, block 2nd device takeover, staff session recovery, closed-session isolation | `FR-002`, `FR-003`, `FR-024`, `SUP-SEC-001`, `SUP-SEC-002` |
| `TST-ORD-001`–`003` | Server-side price/stock validation, immutable snapshots, duplicate `Idempotency-Key` returns same order | `FR-005`–`008`, `SUP-ORD-001` |
| `TST-KDS-001`–`002` | Explicit accept, 5-state transitions, item-level readiness derivation, `PreparationIssue` blocks `READY` | `FR-009`, `FR-010`, `FR-029` |
| `TST-WTR-001`–`003` | Generalised dashboard, `READY`→`SERVED` guard, concurrent two-waiter `@Version` conflict (`409`), waiter call ack/resolve | `FR-011`, `FR-012`, `FR-014`–`016`, `SUP-OPS-002` |
| `TST-PAY-001`–`005` | Combined `BigDecimal` bill, `MockPaymentGateway`, valid/invalid Razorpay HMAC, duplicate webhook idempotency, mismatch rejection, manual cash + audit | `FR-017`–`021`, `FR-028`, `SUP-PAY-001` |
| `TST-CAN-001` | Customer pre-accept cancel (`PLACED`), blocked post-accept cancel, staff cancel + separate `Refund` | `FR-027` |
| `TST-E2E-001` | Full 15-step dine-in scenario (Table 05 open → QR join → order → KDS → item prep → waiter serve → call → Razorpay pay → session close → owner report → new diner isolated) | All P0 MVP |


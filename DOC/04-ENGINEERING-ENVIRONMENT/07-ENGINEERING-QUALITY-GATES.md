# Engineering Quality Gates — RestoOS

**Document Status:** `DRAFT` — `REVIEW REQUIRED`  
**Last Updated:** 2026-12-02  

---

Apply only the gates relevant to the active slice's scope:

| Gate | Required Verification Criteria |
|---|---|
| **Build Gate** | `./mvnw clean test-compile` / `./mvnw package -DskipTests` succeeds on Java 21 + Spring Boot 3.5.x. |
| **Test Gate** | `./mvnw test` passes all unit & Testcontainers PostgreSQL 16 integration tests with zero skipped assertions. |
| **Database Gate** | Flyway migrations apply cleanly from empty PostgreSQL 16 DB; `NUMERIC(12,2)`, FKs, `@Version`, and partial unique indexes verified. |
| **Security Gate** | Server-side Spring Security RBAC (`401`/`403` tests), `HMAC-SHA256` join code, single-customer lock, CSRF, STOMP channel isolation, no secrets in logs/Git. |
| **Financial Gate** | `BigDecimal` math, `bill_version` lock, raw-body Razorpay HMAC verification, idempotent `webhook_events`, excess-payment reconciliation, linked `Refund`s. |
| **Real-Time Gate** | STOMP events emitted only `AFTER_COMMIT`; reconnect triggers HTTP state reload; client isolated to own `TableSession`. |
| **UI Gate** | Matches `04-DESIGN-TOKENS.json` (Concept A, Dark KDS), responsive layouts, Bootstrap Icons SVG, WCAG 2.2 AA checks (`4.5:1`, `44/48px`, keyboard). |
| **Documentation Gate** | `PROGRESS-AND-HANDOFF.md`, `PROJECT_CONTEXT_INDEX.md`, and traceability reflect actual executed evidence. |
| **Git Gate** | Focused diff; no `.env`, API keys, or unapproved `RESTOOS-DEMO-DATA/` commits. |


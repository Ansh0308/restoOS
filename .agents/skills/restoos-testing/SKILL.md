---
name: restoos-testing
description: Enforce RestoOS JUnit 5, Mockito, Testcontainers PostgreSQL 16, security, concurrency, Razorpay idempotency, and browser acceptance testing.
---

# RestoOS Testing

## When to Use
Activate when writing or running any unit, integration, STOMP, Razorpay, or browser acceptance tests.

## Mandatory Rules (`DOC/02-TECHNICAL-ARCHITECTURE/21-TESTING-AND-VERIFICATION-STRATEGY.md`)
- **Stack:** JUnit 5, Mockito, Spring Boot Test (`3.5.x`), Testcontainers (`postgres:16-alpine`).
- **Required Coverage:** Test domain invariants (`Order` 5-state machine, `BigDecimal` billing), PostgreSQL constraints (partial unique indexes, `@Version` 409 conflicts), Spring Security 401/403 RBAC, `Idempotency-Key`, Razorpay raw-body HMAC & duplicate webhooks, and STOMP isolation.
- **Evidence Rule:** Never report a test as passing unless actually executed after the final edit with observed passing output. Keep invalid fixtures in `RESTOOS-DEMO-DATA/` isolated for negative tests.


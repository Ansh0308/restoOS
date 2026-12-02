# Skill Activation Matrix — RestoOS

**Document Status:** `DRAFT` — `REVIEW REQUIRED`  
**Last Updated:** 2026-12-02  

> **Policy:** Load only the skills relevant to the active slice—never load all skills simultaneously.

| Implementation Slice / Activity | Global Skills | Project-Local Skills (`.agents/skills/`) | Purpose & Verification Responsibility |
|---|---|---|---|
| **Java Foundation (`IMP-1.1`)** | `create-spring-boot-java-project`, `java-springboot`, `postgresql-best-practices`, `test-driven-development`, `verification-before-completion` | `restoos-context-loader`, `restoos-java-engineering`, `restoos-database-migrations`, `restoos-slice-execution` | Scaffold Boot 3.5.x + `mvnw`, Docker PG 16, Flyway `V1` (`ddl-auto=validate/none`), Testcontainers boot test. |
| **Auth & Staff RBAC (`IMP-1.2`)** | `java-springboot`, `spring-security`, `spring-boot-testing`, `test-driven-development` | `restoos-security-review`, `restoos-testing`, `restoos-slice-execution` | Staff RBAC, BCrypt, CSRF, audit log, 401/403 MockMvc tests. |
| **Database & Domain (`IMP-1.3`–`1.5`)** | `java-hibernate-jpa`, `postgresql-best-practices`, `java-testcontainers`, `spring-boot-testing` | `restoos-database-migrations`, `restoos-java-engineering`, `restoos-testing` | `NUMERIC(12,2)` / `BigDecimal`, partial unique indexes, `HMAC-SHA256` join code, order snapshots & idempotency. |
| **Frontend & UI (`IMP-1.3`–`2.6`)** | `ui-ux-pro-max`, `frontend-design`, `web-design-guidelines`, `accessibility` | `restoos-design-system`, `restoos-testing` | Concept A tokens, Dark KDS (`#0F1E1A`), Bootstrap Icons SVG, WCAG 2.2 AA rules on Thymeleaf templates. |
| **Kitchen & Waiter (`IMP-2.1`–`2.3`)** | `java-springboot`, `java-hibernate-jpa`, `spring-boot-testing` | `restoos-realtime-operations`, `restoos-security-review`, `restoos-testing` | 5-state lifecycle, item readiness, `PreparationIssue`, `DeliveryClaim` concurrency (`409`), STOMP `AFTER_COMMIT`. |
| **Razorpay & Billing (`IMP-2.4`–`2.5`)** | `java-springboot`, `spring-security`, `verification-before-completion` | `restoos-razorpay-integration`, `restoos-testing`, `restoos-slice-execution` | `PaymentGateway` abstraction, raw-body HMAC verify, `bill_version`, late-payment reconciliation, refunds. |
| **Debugging (Any Slice)** | `systematic-debugging`, relevant stack skill | Relevant `restoos-*` skill | Root-cause diagnosis before fixes. |
| **Browser Verification** | `playwright-cli` / built-in `browser`, `accessibility`, `web-quality-audit`, `web-design-guidelines` | `restoos-design-system`, `restoos-testing` | Live responsive, contrast, and E2E customer→KDS→waiter→owner flows. |
| **Slice Completion (All)** | `requesting-code-review`, `verification-before-completion` | `restoos-handoff` | Evidence-based test check, diff review, handoff update, stop at slice gate. |


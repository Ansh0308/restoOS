# Project-Local Skill Index — RestoOS (`.agents/skills/`)

**Document Status:** `CREATED` — `REVIEW REQUIRED`  
**Last Updated:** 2026-12-02  

---

| # | Skill Name | Path | Responsibility | Activation Trigger |
|---|---|---|---|---|
| `P1` | `restoos-context-loader` | `.agents/skills/restoos-context-loader/SKILL.md` | Reconstruct context from `AGENTS.md`, index, Git & handoff | Start of every session / slice |
| `P2` | `restoos-java-engineering` | `.agents/skills/restoos-java-engineering/SKILL.md` | Java 21 + Boot 3.5 Modular Monolith & `BigDecimal` boundaries | Any Java/Spring code |
| `P3` | `restoos-database-migrations` | `.agents/skills/restoos-database-migrations/SKILL.md` | Flyway + PostgreSQL 16 + `NUMERIC` + partial UQ indexes | Any Flyway SQL or JPA entity |
| `P4` | `restoos-security-review` | `.agents/skills/restoos-security-review/SKILL.md` | RBAC, HMAC join code, 1-customer lock, STOMP auth, secrets | Auth, session, QR, webhook work |
| `P5` | `restoos-razorpay-integration` | `.agents/skills/restoos-razorpay-integration/SKILL.md` | `PaymentGateway`, Razorpay/Mock, raw HMAC, reconciliation | `IMP-2.4`, `IMP-2.5` |
| `P6` | `restoos-realtime-operations` | `.agents/skills/restoos-realtime-operations/SKILL.md` | 5-state order, item prep, `PreparationIssue`, `DeliveryClaim`, STOMP | `IMP-2.1`–`IMP-2.3` |
| `P7` | `restoos-design-system` | `.agents/skills/restoos-design-system/SKILL.md` | Concept A tokens, Dark KDS, Typography, Bootstrap Icons, WCAG | Thymeleaf, CSS, JS work |
| `P8` | `restoos-testing` | `.agents/skills/restoos-testing/SKILL.md` | JUnit 5, Mockito, Testcontainers PG 16, security & E2E evidence | Writing or running tests |
| `P9` | `restoos-slice-execution` | `.agents/skills/restoos-slice-execution/SKILL.md` | 11-step slice discipline & stop gate | Executing any `IMP-x.y` slice |
| `P10` | `restoos-handoff` | `.agents/skills/restoos-handoff/SKILL.md` | Update `PROJECT_CONTEXT_INDEX.md` & handoff with real evidence | End of every slice / session |


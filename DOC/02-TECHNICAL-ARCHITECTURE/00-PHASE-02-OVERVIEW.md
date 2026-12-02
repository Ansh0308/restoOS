# Phase 02 Overview — RestoOS Technical Architecture, Data Model & Detailed OOAD Design

**Document Status:** `DRAFT` — `REVIEW REQUIRED`  
**Phase:** Phase 02 — Technical Architecture, Data Model and Detailed OOAD Design  
**Last Updated:** 2026-12-02  
**Implementation Status:** `NOT STARTED` (documentation and architecture only)

---

## 1. Phase Scope & Approved Inputs

Phase 02 translates the approved Phase 01 product definition (`DOC/01-PRODUCT-DEFINITION/`, baseline commit `ef1a252`) into an implementation-ready technical architecture for **RestoOS — Integrated Restaurant ERP and QR-Based Ordering System**.

**Approved Non-Negotiable Constraints:**
- Single-restaurant instance per deployment (reusable codebase, isolated PostgreSQL DB).
- One active ordering customer per staff-opened `TableSession` (second-device auto-takeover blocked).
- Simplified 5-state order lifecycle (`PLACED` → `ACCEPTED` → `PREPARING` → `READY` → `SERVED`), explicit kitchen acceptance, item-level readiness in MVP, separate prep-issue handling.
- Generalised waiter dashboard (no mandatory table assignments in MVP), individual waiter auth, concurrency protection.
- **Razorpay** via Java `PaymentGateway` interface + Mock impl, test mode for dev/demos, env-var secrets only, combined table bill (full settlement, `BigDecimal`/`NUMERIC`, configurable `INR` taxes/discounts/service charges/rounding), browser-printable receipts.
- **Java 21 LTS + Spring Boot Modular Monolith + Thymeleaf + Bootstrap 5 + PostgreSQL + Flyway + WebSocket/STOMP + ZXing + Chart.js + Docker Compose + JUnit/Mockito/Testcontainers + OpenAPI**.

---

## 2. Document Index (`DOC/02-TECHNICAL-ARCHITECTURE/`)

| # | Document | Purpose |
|---|---|---|
| 00 | [00-PHASE-02-OVERVIEW.md](./00-PHASE-02-OVERVIEW.md) | Phase scope, inputs, document index, readiness |
| 01 | [01-CONTEXT-READBACK.md](./01-CONTEXT-READBACK.md) | Verified 16-point project understanding & source inventory |
| 02 | [02-TECHNOLOGY-STACK-AND-DECISION-MATRIX.md](./02-TECHNOLOGY-STACK-AND-DECISION-MATRIX.md) | Verified stack versions, compatibility, trade-offs |
| 03 | [03-SYSTEM-ARCHITECTURE.md](./03-SYSTEM-ARCHITECTURE.md) | System context, container, component & deployment architecture |
| 04 | [04-JAVA-MODULE-AND-PACKAGE-ARCHITECTURE.md](./04-JAVA-MODULE-AND-PACKAGE-ARCHITECTURE.md) | Feature-oriented modular monolith packages & boundaries |
| 05 | [05-DOMAIN-MODEL-AND-OOAD-DESIGN.md](./05-DOMAIN-MODEL-AND-OOAD-DESIGN.md) | Java domain classes, invariants, OOP principles & patterns |
| 06 | [06-POSTGRESQL-DATABASE-DESIGN.md](./06-POSTGRESQL-DATABASE-DESIGN.md) | PostgreSQL schema strategy, constraints, locking, Flyway plan |
| 07 | [07-DATABASE-DATA-DICTIONARY.md](./07-DATABASE-DATA-DICTIONARY.md) | Complete MVP & future ERP table/column data dictionary |
| 08 | [08-ENTITY-RELATIONSHIP-DIAGRAMS.md](./08-ENTITY-RELATIONSHIP-DIAGRAMS.md) | 9 Mermaid ERDs for MVP and Phase 3 ERP |
| 09 | [09-STATE-MACHINES-AND-DOMAIN-INVARIANTS.md](./09-STATE-MACHINES-AND-DOMAIN-INVARIANTS.md) | 10 independent state machines & item derivation rules |
| 10 | [10-API-AND-PAGE-INTERACTION-CONTRACTS.md](./10-API-AND-PAGE-INTERACTION-CONTRACTS.md) | Thymeleaf routes, JSON APIs, webhooks & error contracts |
| 11 | [11-REALTIME-COMMUNICATION-ARCHITECTURE.md](./11-REALTIME-COMMUNICATION-ARCHITECTURE.md) | WebSocket/STOMP topics, after-commit events & reconnect sync |
| 12 | [12-CUSTOMER-SESSION-AND-QR-SECURITY.md](./12-CUSTOMER-SESSION-AND-QR-SECURITY.md) | QR token vs. short-lived join code, single-device lock & recovery |
| 13 | [13-KITCHEN-AND-WAITER-ARCHITECTURE.md](./13-KITCHEN-AND-WAITER-ARCHITECTURE.md) | Explicit acceptance, item readiness, prep issues, delivery claims |
| 14 | [14-BILLING-AND-RAZORPAY-ARCHITECTURE.md](./14-BILLING-AND-RAZORPAY-ARCHITECTURE.md) | `BigDecimal` billing, bill-version guard, Razorpay & refunds |
| 15 | [15-REPORTING-AND-ANALYTICS-DESIGN.md](./15-REPORTING-AND-ANALYTICS-DESIGN.md) | Metric formulas, PostgreSQL queries & index strategy |
| 16 | [16-INVENTORY-AND-FUTURE-ERP-DESIGN.md](./16-INVENTORY-AND-FUTURE-ERP-DESIGN.md) | Phase 3 inventory, recipes, purchasing, expenses, shifts |
| 17 | [17-SECURITY-ARCHITECTURE-AND-THREAT-MODEL.md](./17-SECURITY-ARCHITECTURE-AND-THREAT-MODEL.md) | STRIDE threat model, RBAC, CSRF/XSS/SQLi & operational controls |
| 18 | [18-ENVIRONMENTS-DOCKER-AND-DEPLOYMENT-PLAN.md](./18-ENVIRONMENTS-DOCKER-AND-DEPLOYMENT-PLAN.md) | Docker Compose PostgreSQL, env vars, LAN & HTTPS webhook plan |
| 19 | [19-REPOSITORY-STRUCTURE-AND-ENGINEERING-STANDARDS.md](./19-REPOSITORY-STRUCTURE-AND-ENGINEERING-STANDARDS.md) | Maven layout, Git workflow, coding & review standards |
| 20 | [20-UML-AND-DFD-DESIGN-INDEX.md](./20-UML-AND-DFD-DESIGN-INDEX.md) | Index of 21 revised UML/DFD diagrams in `DIAGRAMS/` |
| 21 | [21-TESTING-AND-VERIFICATION-STRATEGY.md](./21-TESTING-AND-VERIFICATION-STRATEGY.md) | Unit, Testcontainers, STOMP, Razorpay & E2E test plan |
| 22 | [22-ARCHITECTURE-TRACEABILITY-MATRIX.md](./22-ARCHITECTURE-TRACEABILITY-MATRIX.md) | `FR-001`–`FR-040`, `SUP-*`, `NFR-*` → Design → Test |
| 23 | [23-IMPLEMENTATION-ROADMAP-AND-DEPENDENCIES.md](./23-IMPLEMENTATION-ROADMAP-AND-DEPENDENCIES.md) | `IMP-1.x`, `IMP-2.x`, `IMP-3.x` slices & definitions of done |
| 24 | [24-ARCHITECTURE-DECISION-RECORDS.md](./24-ARCHITECTURE-DECISION-RECORDS.md) | `ADR-001`–`ADR-010` decisions, alternatives & trade-offs |
| 25 | [25-OPEN-QUESTIONS-ASSUMPTIONS-AND-RISKS.md](./25-OPEN-QUESTIONS-ASSUMPTIONS-AND-RISKS.md) | Unresolved questions, Razorpay checks & commercial blockers |
| 26 | [26-PHASE-02-APPROVAL-CHECKLIST.md](./26-PHASE-02-APPROVAL-CHECKLIST.md) | Completeness, consistency & owner sign-off gate |
| 27 | [27-PROGRESS-AND-HANDOFF.md](./27-PROGRESS-AND-HANDOFF.md) | Stage, completed work, Git state & next recommended task |

Editable diagram sources live in `DOC/02-TECHNICAL-ARCHITECTURE/DIAGRAMS/` (`ARCHITECTURE/`, `ERD/`, `UML/`, `DFD/`, `SEQUENCES/`, `STATE-MACHINES/`).


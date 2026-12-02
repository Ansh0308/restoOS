# Non-Functional and Security Requirements — RestoOS

**Document Status:** `REVIEW REQUIRED` *(Updated with Owner Decisions Q-001–Q-010)*  
**Last Updated:** 2026-12-02  

> **Status Distinction:** No tests have been executed (`NOT STARTED`). Targets marked `PROPOSED` are pilot goals; capacity/uptime/retention targets remain `TO CONFIRM` before commercial launch (`Q-PRE-01`).

---

## 1. Non-Functional Requirements (`NFR-*`)

| ID | Category | Requirement & Business Rationale | Proposed Target | Verification Method | Status |
|---|---|---|---|---|---|
| `NFR-PERF-01` | Performance | Customer menu/table pages load quickly on mobile networks. | < 3s on representative mobile connection | Lighthouse / load test | `PROPOSED` |
| `NFR-RT-01` | Real-Time | New orders, 5-state updates, item readiness, and waiter calls appear in near real time. | 95% visible <= 3s (normal Wi-Fi) + full state reload on reconnect | WebSocket latency test | `PROPOSED` |
| `NFR-REL-01` | Reliability | Order creation, waiter state transitions (concurrency-safe), and Razorpay reconciliation are ACID-transactional and idempotent. | 0 duplicate orders, payments, or double-served items | JUnit + Testcontainers (PostgreSQL) | `CONFIRMED` |
| `NFR-AVAIL-01` | Availability | Define operating-hour uptime and manual cash/recovery fallback for Wi-Fi or Razorpay outages. | Uptime SLA `TO CONFIRM` pre-launch | Pilot monitoring + drill | `TO CONFIRM` |
| `NFR-SCAL-01` | Scalability | Support single-restaurant table count, orders, and staff devices cleanly. | Exact capacity `TO CONFIRM` per deployment | Load test | `TO CONFIRM` |
| `NFR-ACC-01` | Accessibility | Readable contrast, clear status text/icons, keyboard nav, >=44px touch targets, restrained motion. | WCAG 2.1 AA alignment | Manual contrast/keyboard audit | `PROPOSED` |
| `NFR-COMP-01` | Compatibility | Responsive on modern mobile & desktop browsers (360px to 1920px). | Chrome, Safari, Edge | Cross-browser E2E tests | `PROPOSED` |
| `NFR-MAINT-01` | Maintainability | Java 21 Modular Monolith, Flyway migrations, Maven, Docker Compose, JUnit/Mockito/Testcontainers. | Automated suite passing | CI + Testcontainers | `CONFIRMED` |
| `NFR-LOC-01` | Localisation | Configurable defaults: `INR (₹)`, `Asia/Kolkata`, `English` (Gujarati/Hindi later). | `INR` + `Asia/Kolkata` + English | Formatting & config tests | `CONFIRMED` |
| `NFR-OBS-01` | Observability | Structured logs with correlation IDs; strict redaction of Razorpay secrets, signatures, and PII. | 0 secrets/PII in logs | Log inspection in tests | `CONFIRMED` |
| `NFR-REC-01` | Recoverability | Isolated PostgreSQL backups and tested restore procedure per restaurant deployment. | RPO/RTO `TO CONFIRM` pre-launch | Backup/restore drill | `TO CONFIRM` |

---

## 2. Security, Privacy, and Trust Requirements (`NFR-SEC-*`)

- **`NFR-SEC-01` (Server-Side Auth & Least-Privilege RBAC):** Every staff endpoint and WebSocket topic enforces authentication and role permissions server-side. Individual waiter accounts required (`DEC-015`).
- **`NFR-SEC-02` (Single-Restaurant & Session Isolation):** Each deployment has an isolated PostgreSQL DB (`DEC-008`). Customer endpoints and WebSocket subscriptions scope strictly to the bound `TableSession`; closed sessions immediately invalidate customer credentials (`DEC-009`).
- **`NFR-SEC-03` (QR Token & Anti-Hijack Security):** Table QR tokens are cryptographically random, non-sequential, revocable, and separate from customer-session credentials. A second device scanning the QR cannot auto-takeover an active bound session (`SUP-SEC-002`); staff-authorised recovery is designed in Phase 02 (`Q-P2-01`).
- **`NFR-SEC-04` (Password & Session Protection):** Adaptive password hashing (BCrypt/Argon2), HTTPS/TLS, `HttpOnly`/`Secure`/`SameSite` cookies, CSRF protection.
- **`NFR-SEC-05` (Injection, XSS & Upload Safety):** Parameterised JPA/SQL queries, server-side validation, output escaping, and safe image upload checks.
- **`NFR-SEC-06` (Abuse & Rate Limiting):** Rate-limit login, QR validation, order submission, and waiter calls.
- **`NFR-SEC-07` (Razorpay Credential & Payment Security):**
  - Never request, paste, commit, or store Razorpay API keys, webhook secrets, UPI PINs, card CVVs, or banking passwords in chat, docs, code, or Git.
  - Inject Razorpay credentials exclusively via **secure environment variables**, with strict separation between **test mode** (dev/academic demos) and **production** (`DEC-010`).
  - Verify Razorpay payment signatures, webhook HMACs, `INR` currency, full bill amount, and transaction references server-side before marking any bill `PAID`.
- **`NFR-SEC-08` (Privacy & Data Minimisation):** No customer registration/account required (`DEC-009`); collect only data needed for dine-in service and billing.
- **`NFR-SEC-09` (Pre-Commercial Legal & Compliance Gate):** Actual GST invoicing, service-charge rules, data retention/deletion schedules, privacy notices, and production Razorpay compliance must be confirmed before commercial deployment (`Q-PRE-01`). Phase 01 makes no claim of legal compliance or production readiness.

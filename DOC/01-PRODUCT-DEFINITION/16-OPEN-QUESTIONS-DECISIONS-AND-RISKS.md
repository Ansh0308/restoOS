# Open Questions, Decisions, Assumptions, Risks, and Conflicts

**Document Status:** `REVIEW REQUIRED` *(All Q-001–Q-010 Owner Decisions Recorded)*  
**Last Updated:** 2026-12-02  

---

## 1. Decisions Register (`DEC-*`)

| ID | Decision | Status | Source | Impact |
|---|---|---|---|---|
| `DEC-001` | **Java 21 LTS** is the mandatory primary programming language. | `CONFIRMED` | Project Owner | Supersedes Node/TypeScript in PS & OOAD Diag 9. |
| `DEC-002` | **PostgreSQL** is the relational database. | `CONFIRMED` | Project Owner | Supersedes MySQL 8 in SRS. |
| `DEC-003` | **Docker & Docker Compose** available for local dev. | `CONFIRMED` | Project Owner | Enables containerised PostgreSQL & Testcontainers. |
| `DEC-004` | Product name **RestoOS** — *"The Operating System for Modern Restaurants"*. | `CONFIRMED` | Project Owner | Used across all docs and future UI. |
| `DEC-005` | Browser-based web application; no customer app install required. | `CONFIRMED` | Project Owner | Mobile-first customer web UX. |
| `DEC-006` | Working baseline: Spring Boot Modular Monolith, Spring MVC, Spring Security, Thymeleaf, HTML/CSS/Bootstrap 5/JS, JPA/Hibernate, Flyway, WebSocket/STOMP, ZXing, Chart.js, Maven, OpenAPI, JUnit, Mockito, Testcontainers. | `CONFIRMED` | Project Owner | Guides Phase 02 architecture; exact versions evaluated in Phase 02. |
| `DEC-007` | Currency default **INR (`₹`)**, timezone **`Asia/Kolkata`**, initial language **English** (Gujarati/Hindi later). | `CONFIRMED` | Project Owner (`Q-010`) | Configurable defaults; no hardcoded `$` or non-INR formats. |
| `DEC-008` | **Single-restaurant instance per deployment** (`Q-001`): reusable codebase, isolated config & PostgreSQL DB per restaurant. No multi-tenant SaaS, billing, or multi-branch in MVP. | `CONFIRMED` | Project Owner (`Q-001`) | Simplifies DB schema & auth; excludes Platform Admin from MVP. |
| `DEC-009` | **One active ordering customer per table** (`Q-002`): staff opens `TableSession`; one customer scans QR & orders for the group; no customer registration; second device cannot auto-hijack; staff-authorised session recovery designed in Phase 02; session closes only after orders resolved & bill settled. | `CONFIRMED` | Project Owner (`Q-002`) | Strong session isolation; eliminates multi-device cart sync complexity in MVP. |
| `DEC-010` | **Razorpay** selected as payment gateway (`Q-003`): Java gateway abstraction + Razorpay impl + mock impl; env-var secrets only; test mode for dev/demos; verify dynamic QR/UPI capability in Phase 02; strict server-side signature/webhook/amount/idempotency verification. | `CONFIRMED` | Project Owner (`Q-003`) | Unblocks payment adapter design; never store/paste keys in repo/docs. |
| `DEC-011` | **Configurable billing & taxes** (`Q-004`): no hardcoded GST rate; support configurable tax rates/components, tax-inclusive/exclusive prices, discounts, service charges, rounding; use Java `BigDecimal` & PostgreSQL `NUMERIC`. | `CONFIRMED` | Project Owner (`Q-004`) | Dev/demo tax configs must be labelled illustrative; real GST confirmed pre-launch. |
| `DEC-012` | **Simplified 5-state main order lifecycle** (`Q-005`): `PLACED` → `ACCEPTED` → `PREPARING` → `READY` → `SERVED`. Remove `OUT_FOR_DELIVERY` & `COMPLETED` from normal lifecycle. Keep `REJECTED` & `CANCELLED` as exceptions; handle holds as separate issue/exception. `SERVED` is terminal order state; customer may cancel pre-acceptance; staff-authorised cancellation post-acceptance. | `CONFIRMED` | Project Owner (`Q-005`) | Simplifies KDS, Waiter, Customer UI, and state machine. |
| `DEC-013` | **Defer split bills & partial payments** (`Q-006`) until after MVP. MVP supports one combined table bill, full settlement, multiple payment attempts, duplicate prevention, and authorised cash recording. | `CONFIRMED` | Project Owner (`Q-006`) | Keeps MVP billing schema clean and extensible. |
| `DEC-014` | **Kitchen explicit acceptance & item-level readiness** (`Q-007`): kitchen must explicitly accept every order; retain item-level preparation & readiness in MVP while keeping 5-state order lifecycle; define item-to-order status derivation rules; kitchen cannot mark `SERVED` or alter payments. | `CONFIRMED` | Project Owner (`Q-007`) | Elevates `FR-029` item-level prep to MVP. |
| `DEC-015` | **Generalised waiter dashboard** (`Q-008`): no mandatory waiter-to-table assignment in MVP (`FR-030` adjusted); all waiters see all tables, ready items, and waiter calls; individual waiter auth & action attribution; concurrency protection against duplicate delivery/resolution. | `CONFIRMED` | Project Owner (`Q-008`) | Simplifies floor ops; requires optimistic locking/claim guard in Phase 02. |
| `DEC-016` | **Browser-based printable receipts** (`Q-009`): digital KDS is primary kitchen interface; defer thermal printers & automatic KOT printing. | `CONFIRMED` | Project Owner (`Q-009`) | No hardware print bridge in MVP. |
| `DEC-017` | **No confirmed pilot restaurant** (`Q-010`): use clearly labelled fictional data for dev/demo; confirm data retention, privacy notices, GST, and production Razorpay compliance before commercial launch. | `CONFIRMED` | Project Owner (`Q-010`) | Prevents inventing real business/legal claims. |

---

## 2. Resolved vs. Remaining Phase 02 / Pre-Commercial Items

All 10 Phase 01 owner questions (`Q-001`–`Q-010`) are **RESOLVED**. The following technical/operational items remain open for **Phase 02 (Architecture)** or **Pre-Commercial Deployment**:

| ID | Stage | Item to Verify / Design | Owner | Affected IDs |
|---|---|---|---|---|
| `Q-P2-01` | Phase 02 Architecture | Design staff-authorised session recovery / device-transfer mechanism when a table's ordering customer loses their phone/browser session (`Q-002`). | Architect / Owner | `FR-003`, `FR-008`, `SUP-SEC-001` |
| `Q-P2-02` | Phase 02 / Integration | Verify exact Razorpay account capabilities for dynamic UPI QR vs. supported Razorpay Checkout/Payment Links in test & live modes (`Q-003`). | Owner / Dev | `FR-018`, `SUP-PAY-001` |
| `Q-P2-03` | Phase 02 State Design | Confirm exact behaviour of operational preparation holds (e.g., whether an issue flag pauses SLA timers or allows item-level hold without adding a 6th normal order state) (`Q-005`). | Architect / Owner | `FR-010` |
| `Q-P2-04` | Phase 02 Concurrency | Choose internal waiter claim/optimistic-lock mechanism so two waiters cannot mark the same item `SERVED` or resolve the same call twice (`Q-008`). | Architect | `FR-012`, `FR-015`, `SUP-OPS-002` |
| `Q-PRE-01` | Pre-Commercial | Confirm real restaurant pilot partner, actual GST/invoice rules, service-charge policy, data retention/deletion policy, and privacy notice (`Q-004`, `Q-010`). | Restaurant Owner / Legal | `FR-001`, `FR-017`, `NFR-SEC-09` |

---

## 3. Assumptions Register (`ASM-*`)

| ID | Assumption | Rationale | Risk if Wrong |
|---|---|---|---|
| `ASM-001` | Operational preparation issues (`ON_HOLD` in SRS) will be modelled as a non-blocking issue/flag on the order/item rather than a 6th normal lifecycle state (`Q-P2-03`). | Aligns with `DEC-012` (strict 5-state normal lifecycle). | Minor state-flag adjustment in Phase 02. |
| `ASM-002` | Waiter-to-table assignment and floor sections (`FR-030`) are deferred from MVP (`DEC-015`); if a restaurant later needs sections, `DiningArea` grouping can be added without breaking the generalised dashboard. | Explicitly approved in `Q-008`. | Low — additive filter only. |
| `ASM-003` | All monetary values use Java `BigDecimal` and PostgreSQL `NUMERIC` in `INR` by default (`DEC-011`). | Prevents floating-point rounding errors. | None. |
| `ASM-004` | If Razorpay dynamic QR API is unavailable on the test account, Razorpay Standard Checkout / UPI Intent / Payment Link will serve as the supported fallback pending owner notice (`Q-003`). | Ensures Phase 02 integration isn't blocked by account tier. | Requires owner sign-off if flow changes. |

---

## 4. Risks Register (`RISK-*`)

| ID | Risk | Likelihood | Impact | Mitigation |
|---|---|---|---|---|
| `RISK-001` | **Unreliable restaurant Wi-Fi** causing delayed orders or missed real-time updates. | High | High | WebSocket auto-reconnect + full server-state reload + polling fallback + idempotent order submission. |
| `RISK-002` | **Razorpay webhook delays or capability mismatch** (e.g., dynamic QR not enabled on test account). | Medium | High | Provider abstraction + mock impl, verify account capabilities in Phase 02, server-side status polling + manual cash/reconciliation fallback (`FR-028`). |
| `RISK-003` | **Customer loses device/browser mid-session** when only one ordering customer is allowed per table. | Medium | High | Design staff-authorised session recovery / device-transfer token in Phase 02 (`Q-P2-01`) without allowing automatic hijacking. |
| `RISK-004` | **Waiter race conditions** on a generalised dashboard (two waiters serving/resolving the same item/call). | Medium | Medium | Optimistic locking / server-side atomic state transitions + optional internal claim (`Q-P2-04`). |
| `RISK-005` | **Cross-session data leakage** if staff forgets to close a `TableSession` or QR grants direct access. | Medium | Critical | Separate permanent QR token from ephemeral session credential; close session only after orders resolved + bill settled; auto-expire stale sessions per policy. |
| `RISK-006` | **Scope creep** (re-introducing split bills, multi-tenancy, thermal printing, or Phase 3 ERP into MVP). | High | High | Enforce strict MVP boundary (`03-MVP-SCOPE-AND-FEATURE-PRIORITIES.md`). |
| `RISK-007` | **Over-permissive staff roles** or leaked Razorpay secrets. | Medium | Critical | Server-side least-privilege RBAC, audit logging, and strict env-var secret management (never in Git/docs). |

---

## 5. Document Conflicts Register (`CON-*`)

See [15-TECHNOLOGY-CONTEXT-AND-SOURCE-RECONCILIATION.md §4](./15-TECHNOLOGY-CONTEXT-AND-SOURCE-RECONCILIATION.md#4-document-contradictions--conflicts-reconciled) for `CON-001` through `CON-008`.

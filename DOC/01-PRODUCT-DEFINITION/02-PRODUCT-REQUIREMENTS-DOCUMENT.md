# Product Requirements Document (PRD) — RestoOS

**Document Status:** `REVIEW REQUIRED` *(Updated with Owner Decisions Q-001–Q-010)*  
**Product:** RestoOS — The Operating System for Modern Restaurants  
**Academic Title:** RestoOS — Integrated Restaurant ERP and QR-Based Ordering System  
**Last Updated:** 2026-12-02  

---

## 1. Problem Statement & Vision

### 1.1 Problem Statement
Traditional dine-in restaurants rely on printed menus, verbal order taking, handwritten tickets, manual kitchen handoffs, physical billing, and disconnected spreadsheets. This leads to misheard orders, missing modifiers, wrong-table deliveries, repeated customer status inquiries, missed waiter calls, unverified payment reconciliation, and weak owner visibility into sales, bottlenecks, and inventory costs.

### 1.2 Product Vision
To make dine-in restaurant operations transparent, accurate, and fast by connecting every table, customer order, kitchen station, waiter, combined table bill, verified Razorpay/cash payment, and management report in one centralised single-restaurant Java + PostgreSQL web platform.

### 1.3 Product Goals & Proposed Success Measures
Targets below are `PROPOSED` for future evaluation (no pilot partner is currently confirmed; use clearly labelled fictional data for dev/demos per `DEC-017`):

| Goal / Measure | How Measured | Initial Proposed Target | Status |
|---|---|---|---|
| **Order delivery to kitchen** | Time from customer order submit to KDS display | 95% visible within 3 seconds (normal Wi-Fi) | `PROPOSED` |
| **Order status freshness** | Time from staff status update to customer/waiter/owner | 95% visible within 3 seconds | `PROPOSED` |
| **Order-to-table accuracy** | Orders delivered to the intended table | >= 99% during monitored pilot | `PROPOSED` |
| **Payment reconciliation** | Razorpay-confirmed payments matched to correct bill | 100% matched; mismatches flagged | `PROPOSED` |
| **Owner report consistency** | Dashboard totals vs. source order/payment ledger | 100% reconciliation with source records | `PROPOSED` |

---

## 2. Users & Product Scope

- **Users:** Customer (one active ordering customer per table, no login), Kitchen Staff, Waiter (generalised dashboard), Manager, Owner, Cashier (optional), and external Razorpay Gateway. See [04-PERSONAS-AND-USER-NEEDS.md](./04-PERSONAS-AND-USER-NEEDS.md).
- **Scope:** Single-restaurant deployment (`DEC-008`), one ordering customer per staff-opened table session (`DEC-009`), 5-state order lifecycle + item-level prep (`DEC-012`, `DEC-014`), generalised waiter dashboard (`DEC-015`), combined table billing without split/partial bills (`DEC-013`), Razorpay + manual cash (`DEC-010`), and browser-printable receipts (`DEC-016`). Phase 3 expands into ERP modules. See [03-MVP-SCOPE-AND-FEATURE-PRIORITIES.md](./03-MVP-SCOPE-AND-FEATURE-PRIORITIES.md).

---

## 3. Functional Requirements (`FR-001` – `FR-040`)

All original requirement IDs (`FR-001`–`FR-040`) and original priorities (`P0`, `P1`, `P2`) are preserved verbatim. Approved owner scope/behaviour adjustments are explicitly noted. Implementation status for all requirements is `NOT STARTED`.

| ID | Original Requirement Statement | Orig. Prio | MoSCoW | Impl. Phase | Approved Owner Adjustment & Rationale | Clarification / Impl. Status |
|---|---|---|---|---|---|---|
| `FR-001` | Allow owner/manager to create and configure a restaurant profile. | P0 | MUST HAVE | 1 | **Adjusted (`DEC-007`, `DEC-008`):** Single-restaurant instance per deployment; defaults to `INR`, `Asia/Kolkata`, English. | `CONFIRMED` / `NOT STARTED` |
| `FR-002` | Allow authorised staff to create tables and assign each table a unique QR identity. | P0 | MUST HAVE | 1 | Unchanged. Uses ZXing; non-guessable, revocable tokens. | `CONFIRMED` / `NOT STARTED` |
| `FR-003` | Customer QR page shall identify restaurant and table without requiring app install. | P0 | MUST HAVE | 1 | **Adjusted (`DEC-009`):** Customer scans QR to join a **staff-opened** `TableSession`; one ordering customer per table; second device cannot auto-hijack. | `CONFIRMED` / `NOT STARTED` |
| `FR-004` | Display current published menu, categories, descriptions, prices, options, and availability. | P0 | MUST HAVE | 1 | Unchanged. Prices in `INR` (or configured currency). | `CONFIRMED` / `NOT STARTED` |
| `FR-005` | Customer shall be able to add, update, and remove items in a cart before submitting. | P0 | MUST HAVE | 1 | Unchanged. | `CONFIRMED` / `NOT STARTED` |
| `FR-006` | System shall validate item availability and prices again when an order is submitted. | P0 | MUST HAVE | 1 | Unchanged. Server-side validation. | `CONFIRMED` / `NOT STARTED` |
| `FR-007` | Create a unique order number and preserve an order-time snapshot of names, prices, modifiers, charges. | P0 | MUST HAVE | 1 | Unchanged. Uses Java `BigDecimal` & PostgreSQL `NUMERIC` (`DEC-011`). | `CONFIRMED` / `NOT STARTED` |
| `FR-008` | Associate every dine-in order with a valid restaurant, table, and table session. | P0 | MUST HAVE | 1 | **Adjusted (`DEC-009`):** One active ordering customer per table session; multiple orders in the session combine into one table bill. | `CONFIRMED` / `NOT STARTED` |
| `FR-009` | New orders shall appear in authorised owner, kitchen, and waiter interfaces in near real time. | P0 | MUST HAVE | 2 | Unchanged. WebSocket/STOMP + reconnect recovery. | `CONFIRMED` / `NOT STARTED` |
| `FR-010` | Kitchen staff shall be able to accept, start, pause/hold where permitted, and mark orders or items ready. | P0 | MUST HAVE | 2 | **Adjusted (`DEC-012`, `DEC-014`):** Explicit kitchen acceptance mandatory. Normal lifecycle is 5 states (`PLACED`→`ACCEPTED`→`PREPARING`→`READY`→`SERVED`). `ON_HOLD` is **not** a normal lifecycle state; prep issues use a separate issue/exception flag. | `CONFIRMED` (hold detail `Q-P2-03`) / `NOT STARTED` |
| `FR-011` | Waiter interface shall group active orders and service tasks by table. | P0 | MUST HAVE | 2 | **Adjusted (`DEC-015`):** Generalised waiter dashboard showing all tables (no per-waiter table assignment). | `CONFIRMED` / `NOT STARTED` |
| `FR-012` | Waiters shall be able to mark ready items as out for delivery and served/delivered. | P0 | MUST HAVE | 2 | **Adjusted (`DEC-012`, `DEC-015`):** `OUT_FOR_DELIVERY` removed; waiters mark `READY` orders/items directly `SERVED` (terminal order state) with waiter identity & concurrency protection. | `CONFIRMED` / `NOT STARTED` |
| `FR-013` | Customers shall be able to see order confirmation and current order status for their table session. | P0 | MUST HAVE | 1–2 | **Adjusted (`DEC-012`):** Tracks the 5-state lifecycle + `REJECTED`/`CANCELLED` and item-level readiness. | `CONFIRMED` / `NOT STARTED` |
| `FR-014` | Customers shall be able to submit a waiter-call request linked to their table. | P0 | MUST HAVE | 2 | Unchanged. Rate-limited/grouped. | `CONFIRMED` / `NOT STARTED` |
| `FR-015` | Waiters/managers shall be able to acknowledge and resolve waiter-call requests. | P0 | MUST HAVE | 2 | **Adjusted (`DEC-015`):** Any authenticated waiter can acknowledge/resolve any table's call, with identity & concurrency protection. | `CONFIRMED` / `NOT STARTED` |
| `FR-016` | Notify relevant staff when a new order, ready item, or waiter request arrives. | P0 | MUST HAVE | 2 | **Adjusted (`DEC-015`):** Ready/call alerts broadcast to all active waiters on generalised dashboard. | `CONFIRMED` / `NOT STARTED` |
| `FR-017` | Calculate a bill from relevant table/session orders and configured charges. | P0 | MUST HAVE | 2 | **Adjusted (`DEC-011`, `DEC-013`, `DEC-016`):** One combined table bill, full settlement only (no split/partial bills in MVP), configurable taxes/charges/discounts/rounding, browser-printable receipt. | `CONFIRMED` / `NOT STARTED` |
| `FR-018` | Initiate supported QR payments through a configured payment provider. | P0 | MUST HAVE | 2 | **Adjusted (`DEC-010`):** **Razorpay** selected via Java gateway interface + mock impl; verify dynamic QR/UPI capability in Phase 02 (`Q-P2-02`). | `CONFIRMED` (`Q-P2-02`) / `NOT STARTED` |
| `FR-019` | Verify online payment status through trusted server-side provider evidence. | P0 | MUST HAVE | 2 | **Adjusted (`DEC-010`):** Razorpay signature, webhook, amount, currency, and reference verification. | `CONFIRMED` / `NOT STARTED` |
| `FR-020` | Reconcile a payment to the correct bill and prevent duplicate payment processing. | P0 | MUST HAVE | 2 | Unchanged. Idempotent Razorpay callback processing. | `CONFIRMED` / `NOT STARTED` |
| `FR-021` | Authorised staff shall be able to record cash or other offline payment methods with an audit record. | P0 | MUST HAVE | 2 | Unchanged. Supports full cash settlement with audit log. | `CONFIRMED` / `NOT STARTED` |
| `FR-022` | Owner dashboard shall show current orders, open tables, sales summary, payment state, and alerts. | P0 | MUST HAVE | 2 | Unchanged. | `CONFIRMED` / `NOT STARTED` |
| `FR-023` | Owner shall be able to manage menu categories, items, images, prices, modifiers, and availability. | P0 | MUST HAVE | 1 | Unchanged. | `CONFIRMED` / `NOT STARTED` |
| `FR-024` | Owner/manager shall be able to manage staff accounts, roles, and access permissions. | P0 | MUST HAVE | 1 | **Adjusted (`DEC-008`, `DEC-015`):** Individual waiter accounts required; Platform Admin excluded from MVP. | `CONFIRMED` / `NOT STARTED` |
| `FR-025` | Provide reports for sales, order count, top-selling items, category performance, and peak periods. | P0 | MUST HAVE | 2 | Unchanged. Uses Chart.js + ledger reconciliation. | `CONFIRMED` / `NOT STARTED` |
| `FR-026` | Retain an audit history for important changes to orders, payments, menu, users, and settings. | P0 | MUST HAVE | 1–2 | Unchanged. | `CONFIRMED` / `NOT STARTED` |
| `FR-027` | Support order and item cancellation with a reason and appropriate payment/refund handling. | P0 | MUST HAVE | 2 | **Adjusted (`DEC-012`):** Customers may cancel eligible orders **before** kitchen acceptance; after acceptance, staff authorisation + reason + billing/refund adjustment required. | `CONFIRMED` / `NOT STARTED` |
| `FR-028` | Provide an authorised manual recovery path when a network or payment-provider issue occurs. | P0 | MUST HAVE | 2 | Unchanged. Covers Razorpay pending/timeout & manual cash fallback. | `CONFIRMED` / `NOT STARTED` |
| `FR-029` | Support item-level kitchen preparation and partial readiness. | P1 | **MUST HAVE (MVP)** | 2 | **Elevated (`DEC-014`):** Retained in MVP while keeping main order lifecycle at 5 states; overall order status derived consistently from item states. | `CONFIRMED` / `NOT STARTED` |
| `FR-030` | Support floor sections, kitchen stations, and waiter assignments. | P1 | **DEFERRED (Post-MVP)** | 3 (opt.) | **Adjusted (`DEC-015`):** Waiter-to-table assignment explicitly removed from MVP in favour of generalised waiter dashboard; preserved for optional later expansion. | `CONFIRMED` / `NOT STARTED` |
| `FR-031` | Support configurable discounts, coupons, service charges, and tips if approved by the owner. | P1 | SHOULD HAVE | 2 | **Adjusted (`DEC-011`):** Configurable discounts and service charges included in MVP billing policies; coupons/tips optional. | `CONFIRMED` / `NOT STARTED` |
| `FR-032` | Support inventory items, units, stock movements, and low-stock alerts. | P1 | SHOULD HAVE | 3 | Unchanged (Phase 3 ERP). | `DOCUMENTED` / `NOT STARTED` |
| `FR-033` | Support recipe/BOM mapping from menu items to ingredients. | P1 | SHOULD HAVE | 3 | Unchanged (Phase 3 ERP). | `DOCUMENTED` / `NOT STARTED` |
| `FR-034` | Support vendor records and purchase orders. | P1 | SHOULD HAVE | 3 | Unchanged (Phase 3 ERP). | `DOCUMENTED` / `NOT STARTED` |
| `FR-035` | Report estimated ingredient usage, wastage, and food cost where reliable recipe data exists. | P1 | SHOULD HAVE | 3 | Unchanged (Phase 3 ERP). | `DOCUMENTED` / `NOT STARTED` |
| `FR-036` | Support shifts, staff attendance, and shift handover records. | P2 | COULD HAVE | 3 | Unchanged (Phase 3 ERP). | `DOCUMENTED` / `NOT STARTED` |
| `FR-037` | Support multiple branches under one owner account. | P2 | WON'T HAVE (MVP) | 3 (opt.) | **Confirmed (`DEC-008`):** Excluded from MVP; single-restaurant per deployment. | `CONFIRMED` / `NOT STARTED` |
| `FR-038` | Support loyalty, promotions, and opted-in customer profiles. | P2 | WON'T HAVE (MVP) | 3 (opt.) | Unchanged (Excluded from MVP). | `CONFIRMED` / `NOT STARTED` |
| `FR-039` | Export reports for accounting and tax workflows. | P2 | COULD HAVE | 3 | Unchanged (Phase 3 ERP). | `DOCUMENTED` / `NOT STARTED` |
| `FR-040` | Support takeaway/delivery order channels after dine-in workflows are stable. | P2 | WON'T HAVE (MVP) | 3 (opt.) | Unchanged (Excluded from MVP). | `CONFIRMED` / `NOT STARTED` |

---

## 4. Supplemental Proposed Requirements (`SUP-*`)

| ID | Requirement | Rationale | Priority | Phase | Status |
|---|---|---|---|---|---|
| `SUP-SEC-001` | Separate permanent table QR tokens from ephemeral `TableSession` credentials; closing a session invalidates customer access. | Prevents cross-party data leakage (`DEC-009`). | MUST HAVE | 1 | `CONFIRMED` |
| `SUP-SEC-002` | Staff opens `TableSession`; one active ordering customer per table; block automatic second-device takeover; provide staff-authorised session recovery in Phase 02. | Implements `Q-002` (`DEC-009`). | MUST HAVE | 1–2 | `CONFIRMED` (`Q-P2-01`) |
| `SUP-ORD-001` | Order submission endpoints enforce client-generated idempotency keys. | Prevents duplicate orders on network retries. | MUST HAVE | 1 | `CONFIRMED` |
| `SUP-PAY-001` | Java payment gateway abstraction with Razorpay impl + Mock impl, env-var secrets, test/prod separation, signature/amount/currency/idempotency verification. | Implements `Q-003` (`DEC-010`). | MUST HAVE | 2 | `CONFIRMED` |
| `SUP-OPS-001` | WebSocket/STOMP clients automatically resynchronise full active state from server on reconnect. | Prevents missed tickets after Wi-Fi drops. | MUST HAVE | 2 | `CONFIRMED` |
| `SUP-OPS-002` | Concurrency protection (e.g., optimistic locking / atomic state guard) and individual waiter attribution on generalised waiter dashboard. | Implements `Q-008` (`DEC-015`). | MUST HAVE | 2 | `CONFIRMED` |
| `SUP-INV-001` | Phase 3 ERP refinements: expense recording, cash drawer open/close, stock reservation/consumption, recipe versioning. | From SRS §4.1. | SHOULD HAVE | 3 | `PROPOSED` |

---

## 5. Non-Functional Requirements, Constraints & Release Criteria

- Detailed NFRs and security controls: [11-NON-FUNCTIONAL-AND-SECURITY-REQUIREMENTS.md](./11-NON-FUNCTIONAL-AND-SECURITY-REQUIREMENTS.md).
- Release criteria: [17-IMPLEMENTATION-ROADMAP.md](./17-IMPLEMENTATION-ROADMAP.md).

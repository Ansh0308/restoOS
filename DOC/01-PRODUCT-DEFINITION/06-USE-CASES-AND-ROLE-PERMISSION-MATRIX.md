# Use Cases and Role-Permission Matrix

**Document Status:** `REVIEW REQUIRED` *(Updated with Owner Decisions Q-001–Q-010)*  
**Last Updated:** 2026-12-02  

---

## 1. Core Use Cases (`UC-*`)

### `UC-01` — Staff Opens Table Session & Single Customer Joins via QR
- **Primary Actor:** Staff (Waiter/Manager/Owner) & Customer | **Supporting:** System
- **Trigger:** Guests are seated; staff opens table session; one customer scans table QR.
- **Main Success Scenario:** 1. Staff opens `TableSession` for Table X. 2. One customer scans Table X QR. 3. Server validates QR token & active `TableSession`, binds ephemeral session credential to that device, and displays menu.
- **Exception Scenarios:** Session not opened or already `CLOSED` → prompt customer to ask staff; no historical data exposed. Second device scans QR while session is bound → block auto-takeover; require staff-authorised session recovery (`Q-P2-01`). Invalid/revoked QR → reject.
- **Rules / Reqs:** `BR-QR-01`, `BR-QR-02` | `FR-003`, `FR-008`, `SUP-SEC-001`, `SUP-SEC-002`.

### `UC-02` — Browse Menu, Submit Order & Pre-Acceptance Cancel
- **Primary Actor:** Customer | **Supporting:** System, Kitchen, Waiter, Owner
- **Main Success Scenario:** 1. Customer browses/searches INR menu and selects modifiers/notes. 2. Client submits cart with idempotency key. 3. Server validates stock, modifiers, and prices (`BigDecimal`). 4. Server persists `Order` (`PLACED`), `OrderItem` snapshots, and `OrderStatusEvent` in PostgreSQL. 5. Server pushes order to KDS, Waiter, and Owner.
- **Alternative / Exception:** Customer cancels while still `PLACED` → transitions to `CANCELLED`. Duplicate idempotency key → returns existing order. Stale price/unavailable item → rejected with diff.
- **Rules / Reqs:** `BR-ORD-01`–`BR-ORD-04` | `FR-004`–`FR-009`, `FR-027`, `SUP-ORD-001`.

### `UC-03` — Kitchen Explicitly Accepts, Prepares & Marks Orders/Items Ready
- **Primary Actor:** Kitchen Staff | **Supporting:** System, Waiter, Customer, Owner
- **Main Success Scenario:** 1. Kitchen reviews `PLACED` ticket. 2. Kitchen explicitly taps Accept (`ACCEPTED`). 3. Kitchen starts prep (`PREPARING`). 4. Kitchen marks individual items `READY` (`FR-029`) and/or full order `READY`. 5. System broadcasts updates to all waiters, customer, and owner.
- **Alternative / Exception:** Unfulfillable order → `REJECTED` with mandatory reason. Prep delay → separate issue/exception flag (no 6th normal order state). Kitchen cannot mark `SERVED`.
- **Rules / Reqs:** `BR-ORD-04`–`BR-ORD-06` | `FR-010`, `FR-016`, `FR-027`, `FR-029`.

### `UC-04` — Generalised Waiter Delivery & Service Request Resolution
- **Primary Actor:** Waiter | **Supporting:** System, Customer
- **Main Success Scenario (Delivery):** 1. Any authenticated waiter views ready items/orders across all tables on generalised dashboard. 2. Waiter delivers food to table and taps Mark Served (`READY` → `SERVED`). 3. System records waiter ID/timestamp with concurrency protection.
- **Main Success Scenario (Waiter Call):** 1. Customer taps Call Waiter (`PENDING`). 2. Any waiter taps Acknowledge (`ACKNOWLEDGED`), attends table, and taps Resolve (`RESOLVED`).
- **Exception Scenarios:** Concurrent taps by two waiters → first succeeds, second blocked cleanly. Attempt to mark `SERVED` before `READY` → blocked.
- **Rules / Reqs:** `BR-ORD-05`, `BR-SR-01` | `FR-011`, `FR-012`, `FR-014`–`FR-016`, `SUP-OPS-002`.

### `UC-05` — Combined Table Bill, Razorpay Verification, Cash & Session Close
- **Primary Actor:** Customer (Razorpay) or Cashier/Manager (Cash & Close) | **Supporting:** Razorpay, Owner
- **Main Success Scenario (Razorpay):** 1. Server computes combined `TableSession` bill (`BigDecimal`, configurable taxes/discounts/service charges/rounding; full settlement). 2. Customer initiates payment; backend creates Razorpay order/QR/link via gateway abstraction. 3. Customer pays; Razorpay sends signed webhook. 4. Server verifies signature, bill/txn ref, `INR` currency, full amount, and idempotency; marks `Payment` `SUCCESSFUL` and `Bill` `PAID`. 5. Browser-printable receipt available; staff closes `TableSession` once all orders are resolved and bill is `PAID`.
- **Alternative / Exception:** Duplicate webhook → idempotent no-op. Pending/failed Razorpay → bill stays unpaid; retry or staff manual recovery (`FR-021`, `FR-028`).
- **Rules / Reqs:** `BR-BILL-01`–`BR-PAY-03` | `FR-017`–`FR-021`, `FR-028`, `SUP-PAY-001`.

### `UC-06` — Owner/Manager Admin, Post-Accept Cancellations, Refunds & Analytics
- **Primary Actor:** Owner / Manager | **Supporting:** System
- **Main Success Scenario:** Configure single-restaurant profile (`INR`, `Asia/Kolkata`, tax rules), menu/modifiers/availability, tables & ZXing QRs, individual staff accounts/roles; monitor live dashboard; authorise session recovery; cancel post-acceptance orders with reason & linked refund; view Chart.js analytics & audit logs.
- **Rules / Reqs:** `BR-AUD-01`, `BR-REP-01` | `FR-001`, `FR-002`, `FR-022`–`FR-027`.

---

## 2. Least-Privilege Role-Permission Matrix

Legend: **Y** = Permitted | **C** = Conditional / Delegated by Owner | **N** = Denied (enforced server-side)  
*Note: Platform Administrator is excluded from MVP (`DEC-008`).*

| Capability / Action | Customer | Kitchen Staff | Waiter | Cashier *(Opt.)* | Manager | Owner |
|---|---|---|---|---|---|---|
| Join staff-opened `TableSession` via QR (1 device/table) | Y | N | N | N | N | N |
| Auto-takeover another device's active session | N | N | N | N | N | N |
| Browse menu, manage cart, submit order (own session) | Y | N | N | N | N | N |
| Cancel own order **before** kitchen acceptance (`PLACED`) | Y | N | N | N | Y | Y |
| Cancel order **after** acceptance / issue refund | N | N | N | C | Y | Y |
| Submit Call Waiter request (own table) | Y | N | N | N | N | N |
| View combined bill & initiate Razorpay payment (own session) | Y | N | N | N | N | N |
| Mark a bill `PAID` client-side | N | N | N | N | N | N |
| View KDS queue, accept/prepare/mark ready (order & item) | N | Y | N | N | C | Y |
| Reject `PLACED` order (with reason) / flag prep issue | N | Y | N | N | Y | Y |
| Mark orders or items `SERVED` | N | N | Y | N | C | Y |
| Toggle item availability (out of stock) | N | C | N | N | Y | Y |
| View generalised waiter dashboard (all tables & calls) | N | N | Y | N | Y | Y |
| Acknowledge & resolve waiter calls (any table) | N | N | Y | N | Y | Y |
| Open `TableSession` / authorise session recovery | N | N | C | C | Y | Y |
| Close `TableSession` (only when orders resolved & bill `PAID`) | N | N | C | Y | Y | Y |
| Record full cash/card-terminal payment (audited) | N | N | N | Y | Y | Y |
| View owner live dashboard & sales/item analytics | N | N | N | N | Y | Y |
| Manage menu, prices, tables, ZXing QRs, staff accounts | N | N | N | N | C | Y |
| Configure taxes, Razorpay env settings, owner-only settings | N | N | N | N | N | Y |
| View audit logs & Phase 3 ERP (inventory/recipes/POs) | N | N | N | N | C | Y |

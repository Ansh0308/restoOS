# Business Rules and State Lifecycles — RestoOS

**Document Status:** `REVIEW REQUIRED` *(Updated with Owner Decisions Q-001–Q-010)*  
**Last Updated:** 2026-12-02  

---

## 1. Core Domain Rules (`BR-*`)

### 1.1 QR & Single-Customer Dining Session Rules (`DEC-009`)
- **`BR-QR-01` (Table Identity vs. Session):** Each table QR holds a non-guessable, revocable token identifying the table. It **never** independently grants access to active or historical customer sessions (`SUP-SEC-001`).
- **`BR-QR-02` (Staff-Opened Single-Customer Session):** One active `TableSession` per table, opened by authorised staff when guests are seated. One authorised customer scans the QR and binds an ephemeral session credential (no registration). A second device must **not** automatically hijack an active session; staff-authorised session recovery will be designed in Phase 02 (`Q-P2-01`).
- **`BR-QR-03` (Session Closure):** Staff may close a `TableSession` **only** when all session orders are resolved (`SERVED`, `CANCELLED`, or `REJECTED`) and the combined table bill is `PAID`. Closing immediately invalidates customer-session credentials so future diners never see prior orders or payments.

### 1.2 Order Management & Item-Level Rules (`DEC-012`, `DEC-014`)
- **`BR-ORD-01` (Server-Side Validation):** Item IDs, availability, quantities (>0), modifiers, and current `INR` prices are validated server-side on submission (`FR-006`).
- **`BR-ORD-02` (Order-Time Snapshots):** Submitted orders persist immutable `BigDecimal` / `NUMERIC` snapshots of item names, prices, modifiers, and tax/charge rules (`FR-007`). Prefer submitting additional orders rather than editing previously submitted orders.
- **`BR-ORD-03` (Idempotent Submission):** Order submission enforces a unique order number and client idempotency key (`SUP-ORD-001`).
- **`BR-ORD-04` (Mandatory Explicit Acceptance):** A `PLACED` order is never auto-accepted; kitchen staff must explicitly transition it to `ACCEPTED` (`DEC-014`).
- **`BR-ORD-05` (5-State Lifecycle & Item Derivation):**
  - Main order states: `PLACED` → `ACCEPTED` → `PREPARING` → `READY` → `SERVED` (terminal success state). `OUT_FOR_DELIVERY` and `COMPLETED` are **not** used.
  - Item-level states (`FR-029`): `PLACED` → `ACCEPTED` → `PREPARING` → `READY` → `SERVED` (plus `REJECTED`/`CANCELLED`).
  - **Derivation Rules:** Overall `OrderStatus` must **not** become `READY` until all non-cancelled/non-rejected items are `READY` (or `SERVED`), and must **not** become `SERVED` until all active items are `SERVED`. Individual items may become `READY` and be marked `SERVED` independently.
- **`BR-ORD-06` (Exceptions, Cancellations & Holds):**
  - `REJECTED`: Kitchen rejects `PLACED` order with mandatory reason.
  - `CANCELLED`: Customers may cancel eligible orders **before** kitchen acceptance (`PLACED` only). After acceptance, cancellation requires authorised staff, a recorded reason, and billing/refund/future inventory adjustments (`FR-027`).
  - Operational preparation holds (`ON_HOLD` in original SRS) are handled as a separate prep-issue/exception flag rather than an extra normal lifecycle state (`Q-P2-03`).

### 1.3 Generalised Waiter & Service Request Rules (`DEC-015`)
- **`BR-WTR-01` (Generalised Dashboard & Concurrency):** No mandatory waiter-to-table assignment in MVP. Any authenticated waiter may view/serve any table and acknowledge/resolve any waiter call. Every action records the acting waiter's staff ID and timestamp, with server-side concurrency protection (e.g., optimistic locking) so two waiters cannot mark the same item `SERVED` or resolve the same call twice (`SUP-OPS-002`). Waiters cannot mark orders/items `SERVED` before they are `READY`.
- **`BR-SR-01` (Service Requests):** Waiter calls link to table and active `TableSession`; rapid duplicate taps are rate-limited/grouped. Lifecycle: `PENDING` → `ACKNOWLEDGED` → `RESOLVED`.

### 1.4 Combined Billing & Razorpay Payment Rules (`DEC-010`, `DEC-011`, `DEC-013`)
- **`BR-BILL-01` (One Combined Table Bill, Full Settlement):** Multiple orders in one `TableSession` aggregate into **one combined table bill** using `BigDecimal` / `NUMERIC`. Split bills and partial payments are deferred post-MVP (`DEC-013`).
- **`BR-BILL-02` (Configurable Policies):** Support configurable tax rates/components, tax-inclusive or tax-exclusive pricing, discounts, service charges, and rounding rules in `INR` (`DEC-011`).
- **`BR-PAY-01` (Razorpay Verification Truth):** Online payments use **Razorpay** via a Java payment gateway interface (+ mock impl). A bill is marked `PAID` **only** upon verified server-side Razorpay signature + webhook/status evidence (matching payment ID, bill/order ref, `INR` currency, and full amount) or an authorised manual cash workflow (`FR-019`, `FR-021`). Customer redirects or screenshots never mark a bill `PAID`.
- **`BR-PAY-02` (Idempotent Callbacks & Multiple Attempts):** Multiple payment attempts are permitted on an unpaid bill; duplicate Razorpay webhooks are processed idempotently (`FR-020`).
- **`BR-PAY-03` (Refunds as Separate Events):** Refunds create separate linked financial records and audit entries; original payments are never deleted (`FR-027`).

### 1.5 Reporting, Audit & Later Inventory Rules
- **`BR-AUD-01` (Immutable Audit Trail):** Menu edits, role changes, session recovery, overrides, cancellations, refunds, and manual cash payments record actor, timestamp, entity, before/after state, and reason (`FR-026`).
- **`BR-REP-01` (Reporting Definitions):** Reports display period, `Asia/Kolkata` (or configured) timezone, and metric definitions. Phase 3 estimated food cost (`FR-035`) is never presented as audited accounting profit.
- **`BR-INV-01` (Phase 3 Inventory):** Stock reservation, consumption, versioned recipes, wastage, and adjustments (`FR-032`–`FR-035`, `SUP-INV-001`).

---

## 2. Independent State Lifecycles

> **Separation Principle:** `OrderStatus`, `OrderItemStatus`, `TableSessionStatus`, `ServiceRequestStatus`, `BillStatus`, `PaymentStatus`, and `RefundStatus` are strictly independent.

- **Order (`OrderStatus`):** `PLACED` → `ACCEPTED` → `PREPARING` → `READY` → `SERVED` *(Terminal)* | Exceptions: `REJECTED`, `CANCELLED` *(Prep issues tracked via separate flag)*.
- **Order Item (`OrderItemStatus`):** `PLACED` → `ACCEPTED` → `PREPARING` → `READY` → `SERVED` | Exceptions: `REJECTED`, `CANCELLED`.
- **Table Session (`TableSessionStatus`):** `OPEN` → `BILL_REQUESTED` → `CLOSED` *(only when all orders resolved & bill `PAID`)*.
- **Service Request (`ServiceRequestStatus`):** `PENDING` → `ACKNOWLEDGED` → `RESOLVED`.
- **Bill (`BillStatus`):** `OPEN` / `UNPAID` → `PAYMENT_PENDING` → `PAID` *(full settlement)* → `REFUNDED` / `PARTIALLY_REFUNDED`.
- **Payment (`PaymentStatus`):** `INITIATED` → `PENDING` → `SUCCESSFUL` / `FAILED` / `EXPIRED` / `REFUNDED`.
- **Refund (`RefundStatus`):** `INITIATED` → `PROCESSED` / `FAILED` (linked to original `Payment` & `Bill`).

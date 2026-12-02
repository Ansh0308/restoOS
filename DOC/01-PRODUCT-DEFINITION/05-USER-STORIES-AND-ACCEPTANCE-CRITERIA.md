# User Stories and Acceptance Criteria

**Document Status:** `REVIEW REQUIRED` *(Updated with Owner Decisions Q-001–Q-010)*  
**Last Updated:** 2026-12-02  

---

## 1. Customer & Session Stories (`US-CUS-*`)

### `US-CUS-001` — Join staff-opened table session via QR (single customer per table)
- **Story:** As a dine-in customer, I want to scan the QR code on my table in my mobile browser so that I can join our table's active dining session and browse the menu without installing an app or registering.
- **Mappings:** `FR-003`, `FR-008`, `SUP-SEC-001`, `SUP-SEC-002` | **Persona:** Customer | **Priority:** MUST HAVE (Phase 1)
- **Acceptance Criteria:**
  - **Given** a table with an active staff-opened `TableSession` and no claimed customer device, **When** the customer scans the valid table QR, **Then** the system binds an ephemeral customer-session credential to that device and displays the restaurant and table menu.
  - **Given** a table whose `TableSession` is not yet opened by staff (or is already `CLOSED`), **When** a customer scans the QR, **Then** the system does not expose past orders/bills and displays a clear message asking staff to open the table session.
  - **Given** an active `TableSession` already bound to Customer Device A, **When** Customer Device B scans the same table QR, **Then** Device B is blocked from automatically taking over the session and is instructed to ask staff for authorised session recovery if needed.
  - **Given** an invalid or revoked QR token, **When** scanned, **Then** the system rejects access with a clear error.

### `US-CUS-002` — Browse menu, search, and select modifiers
- **Story:** As a customer, I want to browse categories, search items, view INR prices/descriptions/availability, and select modifiers so that I can customise the group's order accurately.
- **Mappings:** `FR-004` | **Persona:** Customer | **Priority:** MUST HAVE (Phase 1)
- **Acceptance Criteria:**
  - **Given** a published menu, **When** browsing or searching, **Then** items display configured INR (`₹`) prices, dietary/allergen flags where supplied, and availability status.
  - **Given** an unavailable item or unselected required modifier, **When** the customer tries to add it, **Then** the UI prevents adding and explains why.

### `US-CUS-003` — Manage cart and submit order safely
- **Story:** As a customer, I want to review our cart, add notes, and submit an order so that the kitchen receives the exact items without duplicates.
- **Mappings:** `FR-005`, `FR-006`, `FR-007`, `SUP-ORD-001` | **Persona:** Customer | **Priority:** MUST HAVE (Phase 1)
- **Acceptance Criteria:**
  - **Given** items in cart, **When** quantities/notes are updated, **Then** cart subtotal updates immediately.
  - **Given** an item whose price changed or became unavailable after adding to cart, **When** submitted, **Then** the server rejects the stale submission and displays the updated price/unavailability.
  - **Given** a network drop and retry with the same idempotency key, **When** processed, **Then** only one `PLACED` order is created with immutable `BigDecimal`/`NUMERIC` snapshots.

### `US-CUS-004` — Track 5-state order status, place additional orders, and cancel pre-acceptance
- **Story:** As a customer, I want to track live order progress across the 5-state lifecycle, place additional orders in the same session, and cancel an order before kitchen acceptance if needed.
- **Mappings:** `FR-008`, `FR-013`, `FR-027`, `SUP-OPS-001` | **Persona:** Customer | **Priority:** MUST HAVE (Phase 1–2)
- **Acceptance Criteria:**
  - **Given** a submitted order, **When** staff update its status (`PLACED` → `ACCEPTED` → `PREPARING` → `READY` → `SERVED`), **Then** the customer view updates with clear wording (and item-level readiness where applicable) and resynchronises on WebSocket reconnect.
  - **Given** an order still in `PLACED` state (not yet accepted by kitchen), **When** the customer taps Cancel Order with confirmation, **Then** the order transitions to `CANCELLED` and is excluded from the bill.
  - **Given** an order already `ACCEPTED` or later, **When** the customer attempts to cancel it self-service, **Then** the system blocks self-service cancellation and advises contacting staff.
  - **Given** an active session, **When** the customer places a second order, **Then** it attaches to the same `TableSession` and combined table bill.

### `US-CUS-005` — Call a waiter for assistance
- **Story:** As a customer, I want to tap "Call Waiter" with an optional reason so that floor staff know my table needs help.
- **Mappings:** `FR-014` | **Persona:** Customer | **Priority:** MUST HAVE (Phase 2)
- **Acceptance Criteria:**
  - **Given** an active session, **When** submitting a waiter call, **Then** a `PENDING` service request is created for that table; rapid duplicate taps are rate-limited/grouped.

---

## 2. Kitchen Staff Stories (`US-KIT-*`)

### `US-KIT-001` — Explicitly accept, prepare, and mark orders/items ready
- **Story:** As kitchen staff, I want new orders to appear immediately on the KDS so that I can explicitly accept them, start preparation, and mark items or the full order ready.
- **Mappings:** `FR-009`, `FR-010`, `FR-016`, `FR-029`, `SUP-OPS-001` | **Persona:** Kitchen Staff | **Priority:** MUST HAVE (Phase 2)
- **Acceptance Criteria:**
  - **Given** a `PLACED` order, **When** it arrives on KDS, **Then** it remains `PLACED` until kitchen staff explicitly tap Accept (`ACCEPTED`), then Start Preparing (`PREPARING`), then Mark Ready (`READY`).
  - **Given** an order with multiple items (`FR-029`), **When** item 1 is marked `READY` while item 2 is `PREPARING`, **Then** only item 1 is `READY` and the overall order status does **not** become `READY` until all active items are `READY` (or `SERVED`).
  - **Given** a WebSocket disconnect, **When** KDS reconnects, **Then** it reloads the full active queue from PostgreSQL.
  - **Given** an attempt by kitchen staff to mark an order `SERVED` or edit payment records, **When** requested, **Then** the server denies it (HTTP 403).

### `US-KIT-002` — Reject order or flag preparation issue
- **Story:** As kitchen staff, I want to reject an unfulfillable order with a reason or flag a preparation issue without adding invalid order states.
- **Mappings:** `FR-010`, `FR-027` | **Persona:** Kitchen Staff | **Priority:** MUST HAVE (Phase 2)
- **Acceptance Criteria:**
  - **Given** a `PLACED` order that cannot be made, **When** kitchen rejects with a mandatory reason, **Then** status becomes `REJECTED`, staff/customer are notified, and it is excluded from the bill.
  - **Given** an operational delay during `PREPARING`, **When** kitchen flags a preparation issue, **Then** the issue note is visible to staff without introducing an extra normal order lifecycle state.

---

## 3. Waiter Stories (`US-WTR-*`)

### `US-WTR-001` — Generalised waiter dashboard, delivery & concurrency protection
- **Story:** As a waiter, I want a generalised dashboard showing all tables, ready orders/items, and waiter calls so that any available waiter can serve any table without duplicate completions.
- **Mappings:** `FR-011`, `FR-012`, `FR-015`, `FR-016`, `SUP-OPS-002` | **Persona:** Waiter | **Priority:** MUST HAVE (Phase 2)
- **Acceptance Criteria:**
  - **Given** an authenticated waiter, **When** opening the floor dashboard, **Then** all active tables, ready items, and service requests are visible grouped by table (no table-assignment restriction).
  - **Given** a `READY` order or item, **When** Waiter A marks it `SERVED`, **Then** the transition (`READY` → `SERVED`) records Waiter A's staff ID and timestamp.
  - **Given** an order/item still in `PLACED`, `ACCEPTED`, or `PREPARING`, **When** a waiter attempts to mark it `SERVED`, **Then** the server rejects the transition.
  - **Given** Waiter A and Waiter B tapping `Mark Served` (or `Resolve Call`) simultaneously on the same item/request, **When** processed, **Then** concurrency protection ensures only the first succeeds and the second receives a clean "already completed" response.

### `US-WTR-002` — Acknowledge and resolve waiter calls
- **Story:** As a waiter, I want to acknowledge and resolve customer waiter calls from any table so that service requests are handled promptly and attributed to the acting waiter.
- **Mappings:** `FR-015`, `FR-016`, `SUP-OPS-002` | **Persona:** Waiter | **Priority:** MUST HAVE (Phase 2)
- **Acceptance Criteria:**
  - **Given** a `PENDING` waiter call, **When** a waiter taps Acknowledge (`ACKNOWLEDGED`) and then Resolve (`RESOLVED`), **Then** each transition records the waiter's identity and timestamp and updates all waiter screens.

---

## 4. Billing & Razorpay Stories (`US-PAY-*`)

### `US-PAY-001` — View combined table bill and pay full amount via Razorpay
- **Story:** As a customer, I want to view our combined table bill and pay the full amount via Razorpay so that our payment is securely verified and our dining session can close.
- **Mappings:** `FR-017`, `FR-018`, `FR-019`, `FR-020`, `FR-031`, `SUP-PAY-001` | **Persona:** Customer | **Priority:** MUST HAVE (Phase 2)
- **Acceptance Criteria:**
  - **Given** active orders in a `TableSession`, **When** viewing the bill, **Then** the server calculates one combined bill (`BigDecimal`) from order snapshots + configured taxes/discounts/service charges/rounding (no split/partial payment).
  - **Given** a Razorpay payment initiation, **When** Razorpay sends a signed webhook matching payment ID, order/bill reference, `INR` currency, and full amount, **Then** the backend verifies the cryptographic signature, marks `Payment` `SUCCESSFUL`, and marks `Bill` `PAID`.
  - **Given** a customer returning from checkout without verified provider evidence (or a duplicate webhook, or an amount mismatch), **When** processed, **Then** the bill is NOT marked `PAID` on redirect alone, duplicate webhooks are idempotent, and mismatches are flagged for reconciliation.

### `US-PAY-002` — Manual cash payment, Razorpay recovery & browser receipt
- **Story:** As a cashier or manager, I want to record full cash/terminal payments, verify pending Razorpay attempts, and print a browser receipt so that every table settles cleanly.
- **Mappings:** `FR-021`, `FR-028` | **Persona:** Cashier, Manager, Owner | **Priority:** MUST HAVE (Phase 2)
- **Acceptance Criteria:**
  - **Given** an unpaid combined bill, **When** an authorised cashier/manager records a full cash payment with audit note, **Then** the bill becomes `PAID` with actor/timestamp/audit log, and a browser-printable receipt is available.
  - **Given** a `PENDING` Razorpay payment, **When** staff triggers manual status check or recovery, **Then** the server queries Razorpay or records an audited fallback without duplicating payments.

---

## 5. Owner, Manager & ERP Stories (`US-OWN-*`, `US-INV-*`)

### `US-OWN-001` — Configure single restaurant, menu, tables, QR & staff
- **Story:** As an owner, I want to configure the restaurant (`INR`, `Asia/Kolkata`, tax rules), menu, tables, ZXing QRs, and individual staff accounts so that the restaurant can operate on RestoOS.
- **Mappings:** `FR-001`, `FR-002`, `FR-023`, `FR-024`, `FR-026` | **Persona:** Owner, Manager | **Priority:** MUST HAVE (Phase 1)
- **Acceptance Criteria:**
  - **Given** an authenticated owner, **When** updating menu/prices/availability or revoking a table QR, **Then** changes persist in PostgreSQL, are audit-logged, and do not alter past order snapshots.

### `US-OWN-002` — Open/close table sessions, recover customer device & manage operations
- **Story:** As a manager or waiter, I want to open a table session when guests are seated, authorise device recovery if needed, and close the session only after orders are resolved and the bill is paid.
- **Mappings:** `FR-008`, `FR-022`, `FR-025`, `FR-027`, `SUP-SEC-002` | **Persona:** Manager, Owner, Waiter/Cashier | **Priority:** MUST HAVE (Phase 1–2)
- **Acceptance Criteria:**
  - **Given** an open `TableSession` with unresolved orders or an unpaid bill, **When** staff attempts to close the session, **Then** the server blocks closure until all orders are `SERVED`/`CANCELLED`/`REJECTED` and the bill is `PAID`.
  - **Given** a `SERVED` order whose bill is `UNPAID`, **When** viewed, **Then** the order remains `SERVED` (successful terminal state) while the bill remains `UNPAID` and the session remains `OPEN`.

### `US-OWN-003` — Post-acceptance cancellations, refunds & analytics
- **Story:** As a manager or owner, I want to cancel post-acceptance orders with a reason, issue Razorpay/cash refunds as separate records, and view Chart.js sales/item/peak reports.
- **Mappings:** `FR-022`, `FR-025`, `FR-026`, `FR-027` | **Persona:** Manager, Owner | **Priority:** MUST HAVE (Phase 2)
- **Acceptance Criteria:**
  - **Given** a post-acceptance cancellation or refund, **When** authorised staff submits it with a mandatory reason, **Then** original payment records are preserved, a separate linked refund/adjustment record is created, and an audit entry is logged.

### `US-INV-001` — Manage ingredients, recipes, and purchase orders *(Phase 3)*
- **Story:** As an owner, I want to track ingredient stock, versioned recipes, and vendor purchase orders so that I can control wastage and estimated food costs.
- **Mappings:** `FR-032`–`FR-035`, `SUP-INV-001` | **Persona:** Owner, Manager | **Priority:** SHOULD HAVE (Phase 3)
- **Acceptance Criteria:**
  - **Given** a versioned recipe, **When** an order is accepted/prepared, **Then** stock is reserved/consumed once (released on pre-prep cancellation); food cost reports are clearly labelled *estimated*.

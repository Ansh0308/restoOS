# Low-Fidelity Wireframes — RestoOS

**Document Status:** `REVIEW REQUIRED` *(Updated with Owner Decisions Q-001–Q-010)*  
**Last Updated:** 2026-12-02  

> **Note:** Technology-neutral, low-fidelity wireframes. All sample names/prices/taxes are `[ILLUSTRATIVE EXAMPLE]` only.

---

## 1. Customer Wireframes (Mobile Portrait — Single Customer Per Table)

### `SCR-CUS-01` — Table Landing & Menu Browsing
- **Reqs:** `FR-003`, `FR-004`, `SUP-SEC-002` | **Accessibility:** >=44px touch targets, clear contrast, alt text.
- **Validation / Error States:**
  - Unopened/closed session → *"Table session not active. Please ask staff to open Table 05."*
  - Second device scan while bound → *"An active ordering session is already in progress on another device. Ask staff for session recovery if needed."*
  - Invalid/revoked QR → *"Invalid table QR code."*

```text
+------------------------------------------+
| [Logo] [ILLUSTRATIVE: Spice Garden]      |
| Table 05  |  Session Active   [Call Waiter]
+------------------------------------------+
| [ Search menu items...                 ] |
| (All) (Starters) (Mains) (Drinks)        |
+------------------------------------------+
| STARTERS                                 |
| +--------------------------------------+ |
| | [Img] [ILLUSTRATIVE: Paneer Tikka]   | |
| |       Smoked cottage cheese... [Veg] | |
| |       Rs. 240             [ + Add ]  | |
| +--------------------------------------+ |
+------------------------------------------+
| [ 2 items | Rs. 480    View Cart -> ]    |
+------------------------------------------+
```

### `SCR-CUS-02` — Item Details & Modifiers
- **Reqs:** `FR-004`, `FR-005` | Variant radio group, optional add-ons, special instructions, `[- 1 +]`, `[Add to Cart - Rs. XXX]`.

### `SCR-CUS-03` — Shopping Cart & Order Confirmation
- **Reqs:** `FR-005`, `FR-006`, `FR-007`, `SUP-ORD-001` | Table 05 banner, line items, subtotal + configurable tax note, `[Submit Order]` (double-tap disabled; stale price/stock diff banner on server rejection).

### `SCR-CUS-04` — Live 5-State Order Tracking & Call Waiter
- **Reqs:** `FR-013`, `FR-014`, `FR-027`, `FR-029` | **States:** `Order received` (`PLACED`) → `Accepted` → `Preparing` → `Ready` → `Served`.
- **Actions:** `[Cancel Order]` shown **only** while `PLACED`; `[+ Order More]`; `[Call Waiter]` modal; `[View Combined Bill & Pay]`. Item-level readiness badges shown per item when partially ready.

### `SCR-CUS-05` — Combined Bill, Razorpay Payment & Browser Receipt
- **Reqs:** `FR-017`–`FR-020`, `SUP-PAY-001` | Combined session orders, subtotal, configurable `[ILLUSTRATIVE: Tax/Service Charge/Discount/Rounding]`, Full Total Due (`Rs. XXX`) → `[Pay Full Amount via Razorpay]` → Verified `PAID` Receipt (`[Print / Save Receipt]`) or `Pending (Check Status)` / `Failed (Retry)`.

---

## 2. Kitchen Display System (KDS) Wireframes (Tablet / Monitor Landscape)

### `SCR-KIT-01` — Live KDS Queue & 5-State Preparation Board
- **Reqs:** `FR-009`, `FR-010`, `FR-016`, `FR-029` | Kitchen must explicitly accept `PLACED` tickets; item-level checkboxes (`FR-029`); separate `[Flag Prep Issue]` button (no 6th normal order state). Kitchen has **no** `SERVED` or payment buttons.

```text
+-------------------------------------------------------------------------+
| RestoOS KDS   | Incoming (2) | Accepted/Prep (3) | Ready (1) [Conn:LIVE]|
+-------------------------------------------------------------------------+
| +---------------------+ +---------------------+ +---------------------+ |
| | TABLE 05 | #ORD-1042| | TABLE 02 | #ORD-1039| | TABLE 08 | #ORD-1035| |
| | Status: PLACED (1m) | | Status: PREPARING   | | Status: READY (2m)  | |
| |---------------------| |---------------------| |---------------------| |
| | 2x [Veg] Paneer T.  | | [x] 1x Dal Makhani  | | 1x Veg Biryani      | |
| | Note: Less spicy    | | [ ] 2x Butter Naan  | | (Awaiting Waiter)   | |
| |---------------------| |---------------------| |---------------------| |
| | [ACCEPT]  [REJECT]  | | [ISSUE] [MARK READY]| |                     | |
| +---------------------+ +---------------------+ +---------------------+ |
+-------------------------------------------------------------------------+
```

---

## 3. Generalised Waiter Wireframes (Mobile / Tablet)

### `SCR-WTR-01` — Generalised Table-Wise Floor Dashboard
- **Reqs:** `FR-011`, `FR-012`, `FR-015`, `FR-016`, `SUP-OPS-002` | Shows **all** restaurant tables (no table-assignment filter). `[Mark Served]` transitions `READY` → `SERVED` directly with concurrency lock & waiter attribution. Includes `[Open Session]` / `[Close Session]` (where permitted).

```text
+------------------------------------------+
| RestoOS Floor (All Tables)  [Waiter: ID] |
+------------------------------------------+
| ALERTS: [Table 05: READY (2)] [T03: Call]|
+------------------------------------------+
| +--------------------------------------+ |
| | TABLE 05  (Session: OPEN)            | |
| | - #ORD-1042: 2 items READY           | |
| |   [Mark Served]                      | |
| | - Call: "Need water" (PENDING - 1m)  | |
| |   [Acknowledge]       [Resolve]      | |
| | - Bill: UNPAID (Rs. 480)             | |
| |   [Recover Session]  [Close Session] | |
| +--------------------------------------+ |
+------------------------------------------+
```

---

## 4. Owner & Manager Wireframes (Desktop / Tablet — Single Restaurant)

- **`SCR-OWN-01` — Live Operations Dashboard (`FR-022`):** Active orders by 5 states, overdue alerts, open tables, waiter calls, today's verified Razorpay + cash sales.
- **`SCR-OWN-02` — Menu & Item Management (`FR-023`):** Categories, items, INR prices, modifiers, availability toggles.
- **`SCR-OWN-03` — Table, Session & ZXing QR Management (`FR-002`, `SUP-SEC-002`):** Table CRUD, `[Generate/Print QR]`, `[Revoke QR]`, `[Open/Close Session]`, `[Authorise Session Recovery]`.
- **`SCR-OWN-04` — Staff & Role Management (`FR-024`):** Individual staff accounts (Owner, Manager, Kitchen, Waiter, Cashier).
- **`SCR-OWN-05` — Billing, Razorpay Reconciliation, Cash & Analytics (`FR-020`, `FR-021`, `FR-025`, `FR-027`):** Combined bills, Razorpay status/webhook ledger, `[Record Full Cash Payment]`, `[Cancel/Refund with Reason]`, `[Print Browser Receipt]`, Chart.js reports, configurable tax/service-charge/rounding settings.

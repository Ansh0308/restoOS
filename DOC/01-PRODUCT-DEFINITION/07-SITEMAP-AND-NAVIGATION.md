# Sitemap and Application Navigation — RestoOS

**Document Status:** `REVIEW REQUIRED` *(Updated with Owner Decisions Q-001–Q-010)*  
**Last Updated:** 2026-12-02  

> **Scope Note:** Conceptual views and navigation hierarchies only — not final URL routes or frontend templates.

---

## 1. Customer Application (Mobile-First Web — 1 Device Per Table)
- **QR Entry & Session Validation** *(MVP Phase 1)* — Validates QR token and joins staff-opened `TableSession` (or shows "Ask staff to open table" / "Session active on another device — ask staff for recovery" / invalid QR error).
- **Restaurant Menu & Category Browsing** *(MVP Phase 1)* — Search, category tabs, dietary/availability indicators (`INR`).
- **Food Item Details & Modifiers** *(MVP Phase 1)* — Variants, add-ons, quantity, special notes.
- **Shopping Cart & Order Review** *(MVP Phase 1)* — Line items, quantity edits, subtotal, table confirmation, Submit Order.
- **Order Confirmation & Active Orders / 5-State Tracking** *(MVP Phase 1–2)* — Order number, itemised list, 5-state timeline (`PLACED`→`ACCEPTED`→`PREPARING`→`READY`→`SERVED`) + item-level readiness, pre-acceptance `[Cancel Order]` (`PLACED` only), `[Order More]` CTA.
- **Waiter Assistance ("Call Waiter")** *(MVP Phase 2)* — Quick request types + acknowledgement status.
- **Combined Table Bill & Razorpay Payment** *(MVP Phase 2)* — Server-calculated combined bill (full settlement), Razorpay payment initiation.
- **Payment Result & Browser-Printable Receipt** *(MVP Phase 2)* — Verified `PAID` receipt (browser print), `PENDING` (refresh), or `FAILED` (retry).

---

## 2. Kitchen Display System (KDS)
- **Staff Login** *(MVP Phase 1)*
- **Live Incoming Order Queue (`PLACED`)** *(MVP Phase 2)* — Explicit Accept or Reject (with reason).
- **Preparation Board (`ACCEPTED` / `PREPARING`)** *(MVP Phase 2)* — Item-level readiness toggles (`FR-029`), prep-issue flag (separate from normal states), elapsed timers.
- **Ready Orders Pass (`READY`)** *(MVP Phase 2)* — Completed tickets awaiting waiter pickup *(kitchen cannot mark `SERVED`)*.
- **Kitchen Station Filter** *(Deferred / Optional — `FR-030`)*

---

## 3. Generalised Waiter / Floor Application *(No Table Assignments)*
- **Staff Login** *(MVP Phase 1)* — Individual authenticated waiter account.
- **Generalised Table-Wise Floor Dashboard** *(MVP Phase 2)* — All restaurant tables grouped as cards (active orders, ready items, waiter calls, session/bill state).
- **Ready-to-Serve Queue** *(MVP Phase 2)* — All `READY` orders/items across all tables (`[Mark Served]` with concurrency guard).
- **Table Detail & Session Controls** *(MVP Phase 2)* — Session orders, item statuses, service requests, `[Open Table Session]` / `[Close Session]` / `[Recover Customer Session]` (where permitted).
- **Customer Service Request Queue** *(MVP Phase 2)* — All tables' `PENDING` / `ACKNOWLEDGED` waiter calls.

---

## 4. Owner & Manager Administration Portal *(Single Restaurant)*
- **Staff Login** *(MVP Phase 1)*
- **Live Operations Dashboard** *(MVP Phase 2)* — Active orders by 5 states, overdue alerts, open tables, waiter calls, live sales/payment summary.
- **Live Orders, Sessions & Exceptions** *(MVP Phase 2)* — Session open/close/recovery, post-acceptance cancellations, refunds, manual overrides.
- **Menu Management** *(MVP Phase 1)* — Categories, Food Items, Modifiers, Availability Toggles.
- **Tables & ZXing QR Management** *(MVP Phase 1)* — Table CRUD, QR generation/download/revocation.
- **Staff & Role Management** *(MVP Phase 1)* — Individual staff accounts, role assignment (Owner, Manager, Kitchen, Waiter, Cashier).
- **Billing, Razorpay Reconciliation & Analytics** *(MVP Phase 2)* — Combined bills, Razorpay transactions, manual cash recording, browser-printable receipts, Chart.js reports.
- **Restaurant Settings** *(MVP Phase 1–2)* — Profile, `INR`, `Asia/Kolkata`, English, configurable tax/discount/service-charge/rounding policies *(Owner-only sensitive fields)*.
- **Audit History** *(MVP Phase 1–2)*

---

## 5. Later ERP Expansion Navigation *(Implementation Phase 3)*
- **Inventory & Ingredients**, **Recipes / BOM**, **Vendors & Purchasing**, **Expenses & Cash Management**, **Staff Shifts & Attendance**, **Accounting Exports**, and deferred optional views (split/partial bills, waiter table assignments, thermal printing, Gujarati/Hindi, multi-branch, loyalty, takeaway/delivery).

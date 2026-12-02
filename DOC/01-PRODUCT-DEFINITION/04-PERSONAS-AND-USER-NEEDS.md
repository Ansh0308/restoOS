# Role-Based Personas and User Needs

**Document Status:** `REVIEW REQUIRED` *(Updated with Owner Decisions Q-001–Q-010)*  
**Last Updated:** 2026-12-02  

> **Note:** All personas are role-based and derived from source documents and approved owner decisions.

---

## 1. Customer (One Authorised Ordering Customer Per Table)
- **Goals:** Scan the table QR in a mobile browser without installing an app or registering, join the staff-opened dining session, order for the group, cancel an unaccepted order if needed, track food progress, call a waiter, and pay the combined table bill via Razorpay.
- **Responsibilities:** Verify table identity, manage the group's cart, submit orders, complete full bill payment for the session.
- **Pain Points:** Waiting for menus or waiters, uncertainty about kitchen progress, difficulty calling a waiter, confusion over bill totals or payment status.
- **Device:** Personal smartphone (mobile browser, portrait).
- **Restricted Actions:** Cannot open a table session without staff activation; cannot hijack another device's active session; cannot view other tables' or closed sessions' data; cannot cancel after kitchen acceptance; cannot edit prices or mark bills `PAID`.
- **Related Requirements:** `FR-003`–`FR-008`, `FR-013`, `FR-014`, `FR-017`–`FR-020`, `FR-027`, `SUP-SEC-001`, `SUP-SEC-002`, `SUP-ORD-001`.

---

## 2. Kitchen Staff (Cook / Station Chef)
- **Goals:** Receive clear tickets immediately, explicitly accept orders, prepare items (with item-level readiness), flag prep issues/rejections fast, and notify waiters when food is ready.
- **Responsibilities:** Monitor KDS queue, explicitly accept `PLACED` orders (`ACCEPTED`), start prep (`PREPARING`), mark orders or individual items `READY`, report prep issues, or reject unfulfillable orders with a reason.
- **Device:** Kitchen tablet, touch display, or monitor (landscape).
- **Restricted Actions:** Cannot mark orders `SERVED`; cannot alter menu prices, view financial/sales reports, or modify payment records.
- **Related Requirements:** `FR-009`, `FR-010`, `FR-016`, `FR-027`, `FR-029`, `SUP-OPS-001`.

---

## 3. Waiter (Floor Service Staff — Generalised Dashboard)
- **Goals:** View all restaurant tables on one generalised dashboard, spot ready food and customer calls immediately, deliver to the exact table, and mark orders `SERVED` without stepping on other waiters' actions.
- **Responsibilities:** Use individual authenticated staff account; monitor all tables, ready-to-serve queue, and waiter calls; collect ready food, deliver to any table, mark `READY` orders/items `SERVED`; acknowledge & resolve waiter calls; open/close table sessions if authorised.
- **Device:** Mobile phone or shared floor tablet (using individual staff login).
- **Restricted Actions:** Cannot mark orders/items `SERVED` before they are `READY`; cannot edit historical item prices, issue refunds, or view owner-only financial reports.
- **Related Requirements:** `FR-009`, `FR-011`, `FR-012`, `FR-014`–`FR-016`, `SUP-OPS-002` (`FR-030` assignment deferred).

---

## 4. Restaurant Owner
- **Goals:** Administer the single-restaurant deployment, configure INR/tax/Razorpay settings, monitor live floor/kitchen/payment operations, review analytics, and expand into Phase 3 ERP.
- **Responsibilities:** Configure restaurant profile, menu, tables/QR, staff accounts, billing/tax policies, Razorpay env config; oversee overrides, refunds, reports, and audit logs.
- **Device:** Desktop, laptop, or tablet browser.
- **Related Requirements:** `FR-001`, `FR-002`, `FR-022`–`FR-028`, `FR-031`–`FR-039`.

---

## 5. Manager
- **Goals:** Run daily floor, kitchen, session, and exception operations on behalf of the owner.
- **Responsibilities:** Open/close table sessions, authorise customer session recovery/device transfer, handle post-acceptance cancellations/refunds/overrides, toggle item availability, review operational reports.
- **Restricted Actions:** Restricted from sensitive owner-only settings (e.g., Razorpay gateway config, tax policy, owner account removal) as configured.
- **Related Requirements:** `FR-001`, `FR-002`, `FR-015`, `FR-022`–`FR-028`, `FR-031`.

---

## 6. Cashier *(Optional Role)*
- **Goals:** Settle combined table bills at the counter via cash/card terminal, resolve pending Razorpay attempts, and close settled sessions.
- **Responsibilities:** View open bills, record full cash/terminal payments with audit trail, verify Razorpay status, process approved refunds, close settled table sessions.
- **Restricted Actions:** Cannot edit menu prices, alter historical order items, or change system/Razorpay configuration.
- **Related Requirements:** `FR-017`, `FR-020`, `FR-021`, `FR-027`, `FR-028`, `FR-031`.

---

## 7. External System — Razorpay
- **Role:** Selected payment gateway (`DEC-010`). Creates server-side payment orders/QR/links, delivers signed webhooks, and answers server-side status queries (`FR-018`–`FR-020`, `SUP-PAY-001`).

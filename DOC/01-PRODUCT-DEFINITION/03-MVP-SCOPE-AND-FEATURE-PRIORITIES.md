# MVP Scope and Feature Priorities

**Document Status:** `REVIEW REQUIRED` *(Updated with Owner Decisions Q-001–Q-010)*  
**Last Updated:** 2026-12-02  

---

## 1. Core Dine-In MVP Boundary

RestoOS's **Core Dine-In MVP** (Implementation Phases 1 & 2) is a **single-restaurant-per-deployment** web platform proving the complete dine-in loop:
**Staff Opens Table Session → Single Customer Scans QR → Menu Browse → Cart → Order Submit (`PLACED`) → Kitchen Explicit Accept (`ACCEPTED`) → Prepare (`PREPARING`) → Ready (`READY`, including item-level readiness) → Generalised Waiter Delivers (`SERVED`) & Resolves Waiter Calls → Combined Table Bill (Full Settlement, Configurable INR Taxes/Charges) → Verified Razorpay Payment / Manual Cash → Browser-Printable Receipt → Staff Closes Session → Owner Live Dashboard & Core Reports**.

---

## 2. Priority Mapping (Original P0/P1/P2 → MoSCoW)

| Original SRS Priority | Updated MoSCoW | Meaning for RestoOS |
|---|---|---|
| **P0** (`FR-001`–`FR-028`) | **MUST HAVE** | Mandatory for Core Dine-In MVP (Phases 1–2), incorporating `DEC-008`–`DEC-017`. |
| **P1** (`FR-029`) | **MUST HAVE (Elevated)** | Item-level kitchen preparation & partial readiness retained in MVP (`DEC-014`). |
| **P1** (`FR-030`) | **WON'T HAVE in MVP (Deferred)** | Waiter-to-table assignment removed from MVP in favour of generalised waiter dashboard (`DEC-015`). |
| **P1** (`FR-031`) | **SHOULD HAVE (Phase 2)** | Configurable discounts & service charges included in MVP billing policy (`DEC-011`); coupons/tips optional. |
| **P1** (`FR-032`–`FR-035`) | **SHOULD HAVE (Phase 3)** | Core ERP back-office expansion (inventory, recipes, vendors, POs, estimated food cost). |
| **P2** (`FR-036`, `FR-039`) | **COULD HAVE (Phase 3)** | Shifts/attendance and accounting CSV/tax exports in Phase 3. |
| **P2** (`FR-037`, `FR-038`, `FR-040`) | **WON'T HAVE (MVP)** | Multi-branch, loyalty/CRM, takeaway/delivery — excluded from MVP (`DEC-008`). |

---

## 3. Core MVP Modules (25 Modules)

1. Single-restaurant profile & settings (`FR-001`, `INR`, `Asia/Kolkata`, English)
2. Staff authentication & authorisation (`FR-024`)
3. Staff roles & least-privilege permissions (`FR-024`)
4. Menu & category management (`FR-023`)
5. Food item management (`FR-023`)
6. Variants, modifiers & add-ons (`FR-004`, `FR-023`)
7. Food item availability toggles (`FR-004`, `FR-023`)
8. Tables & dining areas (`FR-002`)
9. Table-specific QR code generation & revocation (`FR-002`, ZXing)
10. Staff-opened dining sessions & single-customer QR lock (`FR-003`, `FR-008`, `SUP-SEC-001`, `SUP-SEC-002`)
11. Customer menu browsing (`FR-004`)
12. Cart management (`FR-005`)
13. Order submission & idempotency (`FR-006`, `FR-007`, `SUP-ORD-001`)
14. Order management, 5-state lifecycle & snapshots (`FR-007`, `FR-027`, `DEC-012`)
15. Kitchen Display System with item-level readiness (`FR-010`, `FR-029`, `DEC-014`)
16. Generalised waiter table-wise operations (`FR-011`, `FR-012`, `SUP-OPS-002`, `DEC-015`)
17. Real-time order status & reconnect recovery (`FR-009`, `FR-013`, `FR-016`, `SUP-OPS-001`)
18. Customer waiter calls & service requests (`FR-014`, `FR-015`)
19. Combined table billing & configurable taxes/charges/rounding (`FR-017`, `FR-031`, `DEC-011`, `DEC-013`)
20. Razorpay payment initiation via Java abstraction (`FR-018`, `SUP-PAY-001`, `DEC-010`)
21. Razorpay verification, reconciliation & manual cash recording (`FR-019`–`FR-021`, `FR-028`)
22. Cancellations (pre-accept customer / post-accept staff) & refunds (`FR-027`, `DEC-012`)
23. Owner live operations dashboard & browser-printable receipts (`FR-022`, `DEC-016`)
24. Core business analytics (`FR-025`, Chart.js)
25. Audit logging (`FR-026`)

---

## 4. Deferred / Later ERP Expansion (Implementation Phase 3) & Optional Scope

- **Deferred Post-MVP (`DEC-013`, `DEC-015`, `DEC-016`, `DEC-007`):** Split bills, partial payments, waiter-to-table assignments (`FR-030`), thermal KOT/bill printers, Gujarati/Hindi localisation.
- **Phase 3 ERP (`FR-032`–`036`, `039`, `SUP-INV-001`):** Ingredient inventory, units, versioned recipes/BOM, stock reservation/consumption, wastage, vendors, POs, goods receiving, estimated food cost, expenses, cash drawer, staff shifts, accounting exports.
- **Optional Future Scope (`FR-037`, `038`, `040`):** Multi-branch, loyalty/CRM, takeaway/delivery.
- **Excluded Scope:** Full payroll/HR, general-ledger replacement, delivery fleet tracking, AI forecasting/recommendations, shared multi-tenant SaaS billing/central admin in MVP, unverified payment screenshots.

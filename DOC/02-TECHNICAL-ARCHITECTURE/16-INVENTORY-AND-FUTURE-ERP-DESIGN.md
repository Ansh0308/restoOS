# Inventory and Future ERP Design — RestoOS (Phase 3 Deferred)

**Document Status:** `DESIGNED` — `DEFERRED TO IMPLEMENTATION PHASE 3`  
**Last Updated:** 2026-12-02  

---

## 1. Scope Boundary
Inventory, recipes/BOM, purchasing, vendors, wastage, expenses, cash drawer management, and staff shifts are **strictly deferred to Implementation Phase 3** (`FR-032`–`FR-036`, `FR-039`, `SUP-INV-001`). Core MVP tables (`menu_items`, `order_items`) already preserve stable IDs and snapshots so Phase 3 attaches cleanly without schema rewrites.

## 2. Conceptual Stock Lifecycle
`Receive (GoodsReceipt)` → `Reserve (at Kitchen ACCEPTED)` → `Consume (at PREPARING/READY) OR Release (on Cancellation)` → `Adjust (Wastage / Manual Audit)`

- **Recipe Versioning (`recipe_versions`):** Captures ingredient quantities & `units_of_measure` at order time so recipe edits do not corrupt historical food-cost estimates.
- **Concurrency & Negative Stock:** Stock deductions use atomic conditional updates (`WHERE current_qty >= deduct_qty` or owner-configured negative-stock override policy, `TO CONFIRM` before Phase 3).
- **Expenses, Cash Drawer & Shifts:** `cash_sessions` (opening float, expected cash from `payment_attempts WHERE method='CASH'`, closing count variance), `expenses`, and `staff_shifts` integrate with `staff_users` and `audit_events`.


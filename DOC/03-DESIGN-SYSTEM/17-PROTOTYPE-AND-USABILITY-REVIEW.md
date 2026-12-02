# Prototype and Usability Review — RestoOS

**Document Status:** `PROPOSED` — `HEURISTIC REVIEW ONLY (NOT USER TESTED)`  
**Last Updated:** 2026-12-02  

---

## 1. Visual Prototype Inventory
Editable SVG screen prototypes (demonstrating Concept A Modern Hospitality palette, typography hierarchy, 5-state badges, and role layouts) are stored in `DOC/03-DESIGN-SYSTEM/ASSETS/`:
- **Customer:** [cus-01-qr-join.svg](./ASSETS/CUSTOMER/cus-01-qr-join.svg), [cus-02-menu.svg](./ASSETS/CUSTOMER/cus-02-menu.svg), [cus-06-tracking.svg](./ASSETS/CUSTOMER/cus-06-tracking.svg), [cus-09-razorpay.svg](./ASSETS/CUSTOMER/cus-09-razorpay.svg)
- **Kitchen:** [kit-02-03-kds-board.svg](./ASSETS/KITCHEN/kit-02-03-kds-board.svg)
- **Waiter:** [wtr-03-ready-collect.svg](./ASSETS/WAITER/wtr-03-ready-collect.svg)
- **Owner:** [own-01-dashboard.svg](./ASSETS/OWNER/own-01-dashboard.svg)

*Inspection Note:* All 7 screen SVGs and 6 logo SVGs were inspected at the SVG XML/coordinate/contrast level (fixing low-contrast `RestoOS` wordmark accent on `own-01-dashboard.svg` from `#16836D` to `#9FD5C4`). Live browser/raster visual rendering was not executed in this documentation phase. No interactive HTML/Figma prototypes or user tests were executed.

---

## 2. Heuristic Usability Review (`HEURISTIC REVIEW — NOT USER TESTED`)

| Journey | Heuristic Check | Finding & Design Mitigation |
|---|---|---|
| **Customer** (QR → Join Code → Menu → Pay) | Error Prevention & Match | Adding a 6-char Join Code step adds 1 friction point vs. QR-only, so `CUS-01` uses large auto-advancing/uppercase input + clear *"Ask your waiter for your table's 6-character code"* helper copy. |
| **Kitchen** (Accept → Prep → Item Ready) | Recognition & Efficiency | No drag-and-drop; 48px explicit `[Accept]` and per-item `[Ready]` buttons prevent accidental status jumps under rush-hour heat/gloves. |
| **Waiter** (Ready → Collect → Served → Call) | Visibility & Concurrency | `[Collect Order]` / `[Collect Items]` clearly claims items before delivery, showing *"Being collected by [Waiter]"* to peers and eliminating duplicate kitchen trips. |
| **Owner** (Dashboard → Menu → Reconciliation) | Consistency & Control | Reconciliation alerts (`CONFLICT_RECONCILIATION_REQUIRED`) are surfaced as dedicated action banners on `OWN-01` and `OWN-13` rather than buried in logs. |


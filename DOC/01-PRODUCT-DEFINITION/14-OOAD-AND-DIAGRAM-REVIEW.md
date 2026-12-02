# OOAD and Diagram Review — RestoOS

**Document Status:** `REVIEW REQUIRED` *(Updated with Owner Decisions Q-001–Q-010)*  
**Last Updated:** 2026-12-02  

> **Scope & Inspection Limitation Note:** `UML_DFD_Diagrams.pdf` (cited in SRS §8) is missing from `DOC/`. The 12 SRS figures and 10 OOAD Report diagrams were reviewed via the embedded picture text and captions in `DOC/Restaurant_ERP_SRS.md` and `DOC/Restaurant_ERP_OOAD_Report.md`. Visual layout/arrow nuances inside the binary `.docx`/`.pdf` images that were not captured in the text transcripts could not be visually verified without external image extraction, so Phase 02 must regenerate clean, authoritative UML/DFD diagrams.

---

## 1. Diagram Inventory & Alignment Audit Against Owner Decisions

| Artifact | SRS? | OOAD Report? | Gaps & Required Phase 02 Updates |
|---|---|---|---|
| **DFD Level 0 & 1** | Yes (Figs 1–2) | No (omitted) | Add staff-opened `TableSession`, Razorpay verification store/flow, and audit log store in Phase 02. |
| **Use Case Diagram** | Yes (Fig 3) | Yes (Diag 1) | Update to reflect single-customer session join/recovery, customer pre-acceptance cancel, generalised waiter, and Razorpay. |
| **Class Diagram** | Yes (Fig 4) | Yes (Diag 2) | Align `IPaymentStrategy` with Razorpay + Mock + Cash; ensure `OrderItem` tracks item-level `OrderItemStatus` (`FR-029`); map `User` roles cleanly to PostgreSQL relational tables without forcing literal table-per-subclass inheritance. |
| **Sequence Diagrams** | Yes (Figs 5–7) | Yes (Diags 3–5) | **Gaps:** Missing Waiter Call (`FR-014`–`015`), Post-Accept Cancel/Refund (`FR-027`), and Staff Session Open/Recovery (`DEC-009`). **Updates:** Remove `OUT_FOR_DELIVERY` from Diag 4/Fig 6; replace `$46.20` with `INR (₹)` and specify Razorpay in Diag 5/Fig 7. |
| **Activity Diagram** | Yes (Fig 8) | Yes (Diag 6) | Update swimlanes for staff-opened session, single-customer lock, 5-state order flow, and generalised waiter. |
| **State Machine Diagram** | Yes (Fig 9) | Yes (Diag 7) | **Major Update (`DEC-012`):** Remove `OUT_FOR_DELIVERY` and `COMPLETED` from normal order states (`PLACED`→`ACCEPTED`→`PREPARING`→`READY`→`SERVED`). Remove `ON_HOLD` as a normal state (model prep issue separately). Add `OrderItemStatus`, `TableSessionStatus`, `BillStatus`, `PaymentStatus`, `RefundStatus` diagrams in Phase 02. |
| **Component Diagram** | Yes (Fig 10) | Yes (Diag 8) | Align with Java 21 + Spring Boot Modular Monolith + PostgreSQL + Razorpay adapter (`DEC-001`, `DEC-002`, `DEC-010`). |
| **Deployment Diagram** | Yes (Fig 11) | Yes (Diag 9) | **Conflict:** SRS Fig 11 cites `MySQL`; OOAD Diag 9 shows `Node.js 22 LTS`. Update both to **Java 21 / Spring Boot + PostgreSQL + Docker** (single-restaurant per deployment). |
| **Package Diagram** | Yes (Fig 12) | Yes (Diag 10) | Remove waiter table-assignment coupling (`DEC-015`) and multi-tenant admin from MVP packages; align with modular monolith packages. |

---

## 2. Conceptual Domain Objects & OOAD Principles

- **Core Conceptual Objects:** `Restaurant`, `User` / `StaffProfile` / `Role`, `DiningTable`, `QRToken`, `TableSession`, `MenuCategory` / `MenuItem` / `ModifierGroup` / `ModifierOption`, `Cart` / `CartItem`, `Order` / `OrderItem` / `OrderStatusEvent`, `ServiceRequest`, `Bill` / `BillLine`, `Payment` / `PaymentEvent` / `Refund`, `AuditLog`, `Notification`, and Phase 3 ERP (`InventoryItem`, `StockMovement`, `Recipe`, `RecipeIngredient`, `Vendor`, `PurchaseOrder`, `GoodsReceipt`).
- **OOAD Principles Demonstrated:**
  - **Encapsulation:** `Order.transitionTo(...)` and `Order.deriveStatusFromItems()` enforce the 5-state machine and item-derivation rules.
  - **Abstraction & Polymorphism:** `PaymentGateway` interface (`RazorpayPaymentGateway`, `MockPaymentGateway`) + `CashPayment` strategy.
  - **Composition:** `Order` owns `OrderItem`s and `OrderStatusEvent`s; `Bill` owns `BillLine`s.
  - **High Cohesion / Low Coupling:** Modular monolith packages communicate via clean service interfaces and domain events.

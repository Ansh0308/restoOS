# Academic Contribution Tracker — RestoOS (OOAD Viva Readiness)

**Document Status:** `PLANNED` (All actual work `NOT STARTED` until Git commits/PRs/tests exist)  
**Last Updated:** 2026-12-02  

---

| Developer | Planned Owned Modules | Planned OOAD Concepts & Patterns | Planned DB & UI Ownership | Review & Coordinator |
|---|---|---|---|---|
| **Ansh** (28 pts, 31.1%) | `shared`, `audit`, `dining`, `ordering`, `notification`, `reporting` (Charts), `erp.inventory/recipes` | Composition (`Order`→`OrderItem`), State Machine (`Order.transitionTo`), Observer (`AFTER_COMMIT`), Value Object (`Money`, Snapshots) | `V4`, `V5`, `V10` (Partial UQ session lock); `CUS-01`–`07`, `11`, `OWN-01`, `15`–`17` | Reviews **Bhavin**; Coordinates `EXEC-02`, `EXEC-05` |
| **Bhavin** (31 pts, 34.4%) | `tablemanagement`, `menu`, `kitchen`, `service`, `erp.purchasing`, MVP E2E | Aggregate Invariants (`Order.recomputeStatusFromItems`), Optimistic Locking (`@Version`), Claim Coordination (`DeliveryClaimItem`), Test Doubles | `V3`, `V6`, `V8`, `V11` (Partial UQ claim lock); Shared Fragments, `KIT-01`–`08`, `WTR-01`–`06`, `OWN-03`–`08`, `18` | Reviews **Trith**; Coordinates `EXEC-03`, `EXEC-06` |
| **Trith** (31 pts, 34.4%) | `configuration`, `identity`, `restaurant`, `billing`, `payment`, `reporting` (Live Ops), `erp.expenses/shifts` | Strategy & Adapter (`PaymentGateway`: `Razorpay` + `Mock`), Version Guard (`bill_version`), Financial Ledger & Audit | `V1`, `V2`, `V7`, `V9`, `V12` (`NUMERIC(12,2)`, `webhook_events`); `CUS-08`–`10`, `OWN-02`, `09`–`14`, `19`–`20` | Reviews **Ansh**; Coordinates `EXEC-01`, `EXEC-04` |


# Feature and Requirement Inventory — RestoOS

**Document Status:** `DESIGNED` — `REVIEW REQUIRED`  
**Last Updated:** 2026-12-02  

---

| Feature ID | Requirement IDs | Feature Name & Module | Primary User | Screens / Entities / APIs | MVP / Later | Effort | Assigned Task |
|---|---|---|---|---|---|---|---|
| `FEAT-01` | `NFR-MAINT-01`, `ADR-001`–`002` | Shared Boot 3.5 / PG 16 / Flyway / UI Tokens & Contracts (`shared`, `configuration`) | All | `V1__init.sql`, `base-*.html`, `tokens.css` | MVP (`EXEC-01`) | 9 | `T-01.1`–`01.3` |
| `FEAT-02` | `FR-001`, `024`, `026`, `031` | Staff Auth, RBAC, Audit & Restaurant Profile (`identity`, `restaurant`, `audit`) | Owner, Manager | `OWN-09`, `10`, `19` / `StaffUser`, `RestaurantProfile` / `API-AUTH-01`, `ADM-01` | MVP (`EXEC-02`) | 5 | `T-02.1` |
| `FEAT-03` | `FR-002`, `004`, `023` | Tables, ZXing QR, Menu, Categories & Modifiers (`tablemanagement`, `menu`) | Owner, Manager | `OWN-03`–`08` / `DiningTable`, `TableQrIdentity`, `MenuItem` / `API-MNU-01`, `ADM-01` | MVP (`EXEC-02`) | 5 | `T-02.2` |
| `FEAT-04` | `FR-003`, `008`, `SUP-SEC-001`–`002` | Staff-Opened `TableSession`, 15m `HMAC-SHA256` Join, Anti-Hijack & Customer Menu (`dining`) | Customer, Staff | `CUS-01`–`03`, `11`, `WTR-07` / `TableSession`, `CustomerSession` / `API-SES-01`–`05` | MVP (`EXEC-02`) | 5 | `T-02.3` |
| `FEAT-05` | `FR-005`–`007`, `013`, `027`, `SUP-ORD-001` | Cart, Idempotent Order Placement, Snapshots & Pre-Accept Cancel (`ordering`) | Customer | `CUS-04`, `05` / `Order`, `OrderItem`, `OrderStatusEvent` / `API-ORD-01`, `02` | MVP (`EXEC-03`) | 5 | `T-03.1` |
| `FEAT-06` | `FR-014`, `026`, `SUP-OPS-001` | Service Request Backend, KDS/Waiter Fixtures & Audit UI (`service`, `audit`) | Staff, Customer | `OWN-18` / `ServiceRequest`, `AuditEvent` / `API-SR-01` | MVP (`EXEC-03`) | 5 | `T-03.2` |
| `FEAT-07` | `FR-017`, `031` | Combined `BigDecimal` Billing, `bill_version`, Receipt & Basic Order View (`billing`) | Customer, Cashier, Owner | `CUS-08`, `OWN-11`, `12`, `20` / `Bill`, `BillLine` / `API-BIL-01` | MVP (`EXEC-03`) | 5 | `T-03.3` |
| `FEAT-08` | `FR-009`, `013`, `016`, `SUP-OPS-001` | STOMP `AFTER_COMMIT`, Customer Live 5-State Tracking & Call Waiter (`notification`, `ordering`) | Customer, Staff | `CUS-06`, `07` / STOMP `/topic/*` | MVP (`EXEC-04`) | 5 | `T-04.1` |
| `FEAT-09` | `FR-010`–`012`, `015`, `029`, `SUP-OPS-002` | Dark KDS, Item Prep, `PreparationIssue`, Generalised Waiter & `DeliveryClaimItem` (`kitchen`, `service`) | Kitchen, Waiter | `KIT-01`–`08`, `WTR-01`–`06` / `PreparationIssue`, `DeliveryClaim*` / `API-KDS-*`, `WTR-*` | MVP (`EXEC-04`) | 8 | `T-04.2` |
| `FEAT-10` | `FR-018`, `027` | Owner Live Ops, Staff Post-Accept Cancel & `PaymentGateway` Abstraction (`reporting`, `billing`, `payment`) | Owner, Manager | `OWN-02`, `11` / `MockPaymentGateway` | MVP (`EXEC-04`) | 5 | `T-04.3` |
| `FEAT-11` | `FR-018`–`021`, `027`–`028`, `SUP-PAY-001` | Razorpay Test Mode, Raw-Body Webhook HMAC, Excess Reconciliation, Cash & Refunds (`payment`) | Customer, Cashier, Owner | `CUS-09`, `10`, `OWN-13`, `14` / `PaymentAttempt`, `WebhookEvent`, `Refund` / `API-PAY-01`–`03` | MVP (`EXEC-05`) | 8 | `T-05.1` |
| `FEAT-12` | `FR-022`, `025` | Owner Dashboard & Chart.js Analytics (`reporting`) | Owner, Manager | `OWN-01`, `15`–`17` / `RPT-01`–`14` | MVP (`EXEC-05`) | 5 | `T-05.2` |
| `FEAT-13` | `NFR-*`, `NFR-SEC-*` | Full 15-Step MVP Acceptance Suite & Concurrency/Isolation Hardening | All | `TST-E2E-001`, STOMP & `@Version` tests | MVP (`EXEC-05`) | 5 | `T-05.3` |
| `FEAT-14` | `FR-032`–`036`, `039`, `SUP-INV-001` | Phase 3 ERP (Inventory, Recipes, POs, Wastage, Expenses, Cash Drawer, Shifts, CSV, Hardening) | Owner, Manager | `erp.*` | Phase 3 (`EXEC-06`) | 15 | `T-06.1`–`06.3` |
| `FEAT-15` | `FR-030`, `037`, `038`, `040` | Waiter Assignments, Multi-Branch, Loyalty, Takeaway/Delivery | Future | — | `DEFERRED / OUT OF SCOPE` | — | — |


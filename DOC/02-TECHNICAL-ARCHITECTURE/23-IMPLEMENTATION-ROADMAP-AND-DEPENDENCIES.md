# Implementation Roadmap and Engineering Slices — RestoOS

**Document Status:** `DESIGNED` — `REVIEW REQUIRED`  
**Last Updated:** 2026-12-02  

---

## Implementation Phase 1 — Foundation and QR Ordering (`IMP-1.x`)

| Slice ID | Objective | Reqs | Dependencies | Deliverables & DoD |
|---|---|---|---|---|
| `IMP-1.1` | Project scaffold, Maven, Docker Compose PostgreSQL, Flyway baseline | `NFR-MAINT-01` | Phase 02 approval | `pom.xml`, `compose.yaml`, `V1__init.sql`, app boots & connects to PostgreSQL |
| `IMP-1.2` | Spring Security, Staff RBAC (`StaffUser`), `AuditService`, Restaurant Profile | `FR-001`, `FR-024`, `FR-026` | `IMP-1.1` | Staff login, least-privilege guards, `INR`/`Asia/Kolkata`/tax config + tests |
| `IMP-1.3` | Menu, Categories, Modifiers, Availability & Media Upload | `FR-004`, `FR-023` | `IMP-1.2` | Owner menu CRUD, customer menu view + tests |
| `IMP-1.4` | Tables, ZXing QR generation/revocation, Staff-opened `TableSession` & `CustomerSession` lock | `FR-002`, `FR-003`, `FR-008`, `SUP-SEC-001`–`002` | `IMP-1.2` | Partial unique index tests, join-code flow, anti-hijack & recovery tests |
| `IMP-1.5` | Cart, Idempotent Order Submission, `BigDecimal` Snapshots, Basic Owner Order View | `FR-005`–`007`, `FR-013`, `SUP-ORD-001` | `IMP-1.3`, `IMP-1.4` | Order persistence in PostgreSQL + Testcontainers + idempotency tests |

## Implementation Phase 2 — Live Operations and Razorpay Payments (`IMP-2.x`)

| Slice ID | Objective | Reqs | Dependencies | Deliverables & DoD |
|---|---|---|---|---|
| `IMP-2.1` | WebSocket/STOMP after-commit notifications & reconnect state reload | `FR-009`, `FR-016`, `SUP-OPS-001` | `IMP-1.5` | Isolated `/topic/*` channels, `AFTER_COMMIT` listener, STOMP tests |
| `IMP-2.2` | KDS (5-state explicit accept, item-level readiness, `PreparationIssue`) & Customer pre-accept cancel | `FR-010`, `FR-027`, `FR-029` | `IMP-2.1` | KDS UI, item derivation & issue-blocking unit/integration tests |
| `IMP-2.3` | Generalised Waiter Dashboard, `DeliveryClaim`/`@Version` concurrency, Waiter Calls | `FR-011`, `FR-012`, `FR-014`–`015`, `SUP-OPS-002` | `IMP-2.2` | Table-grouped floor UI, concurrent `409` tests, call ack/resolve |
| `IMP-2.4` | Combined `BigDecimal` Billing, `bill_version` Guard, `MockPaymentGateway` & Manual Cash | `FR-017`, `FR-021`, `FR-031` | `IMP-2.2` | Configurable tax/discount/rounding calc, browser receipt, cash audit |
| `IMP-2.5` | **Step 1:** Verify Razorpay Test-Mode QR Codes API vs. Orders/Checkout capability (`Q-P2-02`). **Step 2:** Razorpay Integration, Raw-Body Webhook Verification, Excess-Payment Reconciliation, Refunds & Session Closure | `FR-018`–`020`, `FR-027`–`028`, `SUP-PAY-001` | `IMP-2.4`, `Q-P2-02` | Capability check note, signature/amount/idempotency/late-payment tests, linked refunds, session close gate |
| `IMP-2.6` | Owner Live Dashboard, Chart.js Analytics & Full E2E Acceptance Suite | `FR-022`, `FR-025` | `IMP-2.5` | Reconciled PostgreSQL reports + `TST-E2E-001` passing |

## Implementation Phase 3 — ERP Expansion and Hardening (`IMP-3.x`)

| Slice ID | Objective | Reqs | Dependencies |
|---|---|---|---|
| `IMP-3.1` | Ingredient Inventory, Units, Versioned Recipes/BOM, Reservations & Consumption | `FR-032`, `FR-033`, `SUP-INV-001` | Phase 2 stable |
| `IMP-3.2` | Vendors, Purchase Orders, Goods Receiving, Wastage & Estimated Food Cost | `FR-034`, `FR-035` | `IMP-3.1` |
| `IMP-3.3` | Expenses, Cash Drawer Reconciliation, Staff Shifts, Accounting CSV Exports | `FR-036`, `FR-039`, `SUP-INV-001` | `IMP-3.1` |
| `IMP-3.4` | Security Hardening, Performance Testing, Backup/Restore Drill & Pilot Verification | `NFR-*`, `Q-PRE-01` | `IMP-3.3` + Owner commercial confirmation |


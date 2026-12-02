# Architecture Traceability Matrix — RestoOS

**Document Status:** `DESIGNED` — `REVIEW REQUIRED`  
**Last Updated:** 2026-12-02  
**Status Legend:** `DESIGNED` (Phase 02 complete) · `DEFERRED` (Post-MVP / Phase 3) · `NOT STARTED` (Code/Tests)

---

| Req ID | Domain Object | Java Module | PostgreSQL Table(s) | API / Route | Diagram | Impl. Phase | Future Test | Status |
|---|---|---|---|---|---|---|---|---|
| `FR-001` | `Restaurant` | `restaurant` | `restaurant_profiles` | `API-ADM-01` | `DIAG-03` | 1 | `TST-CFG-001` | `DESIGNED` / `NOT STARTED` |
| `FR-002` | `DiningTable`, `TableQrIdentity` | `tablemanagement` | `dining_tables`, `table_qr_identities` | `API-ADM-01` | `DIAG-03`, `04` | 1 | `TST-QR-001` | `DESIGNED` / `NOT STARTED` |
| `FR-003` | `TableSession`, `CustomerSession` | `dining` | `table_sessions`, `customer_sessions` | `API-SES-01`, `02` | `DIAG-04`, `11` | 1 | `TST-SEC-002` | `DESIGNED` / `NOT STARTED` |
| `FR-004` | `MenuCategory`, `MenuItem` | `menu` | `menu_categories`, `menu_items`, `modifier_*` | `API-MNU-01` | `DIAG-02` | 1 | `TST-MNU-001` | `DESIGNED` / `NOT STARTED` |
| `FR-005`–`007` | `Order`, `OrderItem`, `OrderStatusEvent` | `ordering` | `orders`, `order_items`, `order_status_events` | `API-ORD-01` | `DIAG-04`, `13` | 1 | `TST-ORD-001`–`003` | `DESIGNED` / `NOT STARTED` |
| `FR-008` | `TableSession`, `Order` | `dining`, `ordering` | `table_sessions`, `orders` | `API-SES-03`, `API-ORD-01` | `DIAG-04`, `15` | 1 | `TST-SES-001` | `DESIGNED` / `NOT STARTED` |
| `FR-009`, `016` | Domain Events | `notification` | *(STOMP after commit)* | STOMP `/topic/*` | `DIAG-04`–`07` | 2 | `TST-RT-001` | `DESIGNED` / `NOT STARTED` |
| `FR-010`, `029` | `Order`, `OrderItem`, `PreparationIssue` | `kitchen` | `orders`, `order_items`, `preparation_issues` | `API-KDS-01`, `02` | `DIAG-05`, `13`, `14` | 2 | `TST-KDS-001`–`002` | `DESIGNED` / `NOT STARTED` |
| `FR-011`, `012` | `Order`, `OrderItem`, `DeliveryClaim`, `DeliveryClaimItem` | `service` | `orders`, `order_items`, `delivery_claims`, `delivery_claim_items` | `API-WTR-01` | `DIAG-06` | 2 | `TST-WTR-001`–`003` | `DESIGNED` / `NOT STARTED` |
| `FR-013` | `Order`, `OrderItem` | `ordering` | `orders`, `order_items` | STOMP `/topic/session/{id}` | `DIAG-04`–`06` | 1–2 | `TST-CUS-001` | `DESIGNED` / `NOT STARTED` |
| `FR-014`, `015` | `ServiceRequest` | `service` | `service_requests` | `API-SR-01` | `DIAG-07` | 2 | `TST-SR-001`–`002` | `DESIGNED` / `NOT STARTED` |
| `FR-017`, `031` | `Bill`, `BillLine` | `billing` | `bills`, `bill_lines`, `restaurant_profiles` | `API-BIL-01` | `DIAG-08` | 2 | `TST-BIL-001`–`002` | `DESIGNED` / `NOT STARTED` |
| `FR-018`–`021`, `028` | `PaymentGateway`, `PaymentAttempt` | `payment` | `payment_attempts`, `webhook_events` | `API-PAY-01`–`03` | `DIAG-08`, `09`, `16` | 2 | `TST-PAY-001`–`005` | `DESIGNED` / `NOT STARTED` |
| `FR-022`, `025` | Reporting Queries | `reporting` | `orders`, `bills`, `payment_attempts` | `API-ADM-01` | `DIAG-20`, `21` | 2 | `TST-OWN-001`, `REP-001` | `DESIGNED` / `NOT STARTED` |
| `FR-023`, `024` | `MenuItem`, `StaffUser` | `menu`, `identity` | `menu_*`, `staff_users` | `API-MNU-01`, `ADM-01` | `DIAG-03` | 1 | `TST-MNU-002`, `SEC-001` | `DESIGNED` / `NOT STARTED` |
| `FR-026` | `AuditEvent` | `audit` | `audit_events` | Internal `AuditService` | `DIAG-21` | 1–2 | `TST-AUD-001` | `DESIGNED` / `NOT STARTED` |
| `FR-027` | `Order`, `Refund` | `ordering`, `payment` | `orders`, `refunds` | `API-ORD-02`, `PAY-03` | `DIAG-10` | 2 | `TST-CAN-001` | `DESIGNED` / `NOT STARTED` |
| `FR-030` | *(Deferred)* | `service` (future) | *(Post-MVP)* | *(Deferred)* | *(N/A)* | 3 (opt.) | `TST-FLR-001` | `DEFERRED` |
| `FR-032`–`036`, `039` | `InventoryItem`, `Recipe`, `PurchaseOrder`, `Expense`, `CashSession`, `StaffShift` | `erp.*` | Phase 3 ERP tables | Phase 3 | ERD §8, §9 | 3 | `TST-INV-001`+ | `DESIGNED (Phase 3)` / `NOT STARTED` |
| `FR-037`, `038`, `040` | *(Optional Future)* | *(Excluded MVP)* | *(N/A)* | *(N/A)* | *(N/A)* | 3 (opt.) | `TST-BRN/LOY/CHN` | `OUT OF SCOPE (MVP)` |
| `SUP-SEC-001`–`002`, `SUP-ORD-001`, `SUP-PAY-001`, `SUP-OPS-001`–`002` | `CustomerSession`, `Order`, `PaymentGateway`, `DeliveryClaim` | `dining`, `ordering`, `payment`, `notification`, `service` | Partial UQ indexes & `webhook_events` | `API-SES-02`, `04`, `ORD-01`, `PAY-02`, `WTR-01` | `DIAG-04`, `06`, `09`, `11` | 1–2 | `TST-SEC/ORD/PAY/RT/WTR` | `DESIGNED` / `NOT STARTED` |
| `NFR-PERF-01`–`REC-01`, `NFR-SEC-01`–`09` | Cross-cutting | All | All | All | All | 1–3 | `TST-NFR/SEC` | `DESIGNED` / `NOT STARTED` |


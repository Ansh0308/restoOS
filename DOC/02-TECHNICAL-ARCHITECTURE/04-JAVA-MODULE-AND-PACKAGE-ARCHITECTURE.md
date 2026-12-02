# Java Module and Package Architecture — RestoOS

**Document Status:** `DESIGNED` — `REVIEW REQUIRED`  
**Base Package:** `com.restoos`  
**Last Updated:** 2026-12-02  

---

## 1. Feature-Oriented Package Structure

Each feature module under `com.restoos` encapsulates its own `domain/` (entities, enums, invariants), `repository/`, `service/` (public module API + internal impl), `web/` (MVC/JSON controllers + DTOs), and `event/` (published domain events).

```text
com.restoos
├── configuration/          # Spring Security, WebSocket/STOMP, Jackson, OpenAPI, Clock, Razorpay props
├── shared/                 # BaseEntity, Money/Currency helpers, PageResult, DomainException, IdempotencyKey
├── identity/               # StaffUser, Role, Permission, Auth, RBAC management (FR-024)
├── restaurant/             # RestaurantProfile, TaxChargePolicy, OperatingSettings (FR-001, FR-031)
├── tablemanagement/        # DiningArea, DiningTable, TableQrIdentity, ZXing QR generation (FR-002)
├── dining/                 # TableSession, CustomerSession, JoinCode, SessionRecovery (FR-003, FR-008, SUP-SEC-001/002)
├── menu/                   # MenuCategory, MenuItem, ModifierGroup, ModifierOption, MediaStorage (FR-004, FR-023)
├── ordering/               # Cart, Order, OrderItem, OrderStatusEvent, OrderStateMachine (FR-005..008, FR-027, SUP-ORD-001)
├── kitchen/                # KDS Queue Service, Item-Level Prep, PreparationIssue (FR-010, FR-029)
├── service/                # Generalised Waiter Dashboard, DeliveryClaim, ServiceRequest (FR-011, FR-012, FR-014, FR-015, SUP-OPS-002)
├── billing/                # Bill, BillLine, Tax/Discount/Rounding Calculator, Receipt View (FR-017, FR-031)
├── payment/                # PaymentGateway (interface), RazorpayGateway, MockGateway, Webhook, Refund, Cash (FR-018..021, FR-028, SUP-PAY-001)
├── notification/           # STOMP Broadcaster, @TransactionalEventListener(AFTER_COMMIT) (FR-009, FR-016, SUP-OPS-001)
├── reporting/              # Owner Live Dashboard & Chart.js Analytics Queries (FR-022, FR-025)
├── audit/                  # Immutable AuditEvent Ledger & AuditService (FR-026)
└── erp/                    # [Phase 3 Deferred] inventory/, purchasing/, expenses/, staffshifts/ (FR-032..036, FR-039)
```

---

## 2. Module Dependency Rules (Acyclic DAG)

```mermaid
flowchart BT
    SH[shared & configuration]
    AUD[audit] --> SH
    ID[identity] --> AUD
    RES[restaurant] --> AUD
    TBL[tablemanagement] --> RES & AUD
    MNU[menu] --> RES & AUD
    DIN[dining] --> TBL & ID & AUD
    ORD[ordering] --> DIN & MNU & RES & AUD
    KIT[kitchen] --> ORD & AUD
    SVC[service] --> ORD & DIN & AUD
    BIL[billing] --> ORD & RES & AUD
    PAY[payment] --> BIL & AUD
    NTF[notification] --> SH
    RPT[reporting] --> ORD & BIL & PAY & SVC & DIN
```

*Editable source:* [module-dependencies.mmd](./DIAGRAMS/ARCHITECTURE/module-dependencies.mmd)

### Strict Architectural Rules
1. **No Cycles:** Lower layers (`shared`, `audit`, `restaurant`, `menu`, `tablemanagement`) never depend on higher workflow layers (`ordering`, `kitchen`, `service`, `billing`, `payment`).
2. **Event-Driven Notifications:** `ordering`, `kitchen`, `service`, `billing`, `payment`, and `dining` publish Spring domain events; `notification` listens via `@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)` so failed DB transactions never emit STOMP alerts (`ADR-007`).
3. **Controller Discipline:** Controllers only bind/validate DTOs, check security annotations, call one application service, and return a Thymeleaf view or DTO. Never put `BigDecimal` bill math, Razorpay HMAC verification, or state-machine logic in controllers.
4. **`shared/` Restraint:** `shared/` holds only cross-cutting primitives (`Money` wrapper/BigDecimal scale rules, `DomainException` hierarchy, `IdempotencyRecord` helper, `AuditActor` context)—never business-specific services.
5. **Transaction Boundaries:** `@Transactional` sits on application service methods (e.g., `OrderPlacementService.placeOrder`, `RazorpayWebhookService.handleWebhook`, `TableSessionService.closeSession`).


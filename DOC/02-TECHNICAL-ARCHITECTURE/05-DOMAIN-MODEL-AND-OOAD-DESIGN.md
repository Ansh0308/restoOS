# Domain Model and OOAD Design — RestoOS

**Document Status:** `DESIGNED` — `REVIEW REQUIRED`  
**Last Updated:** 2026-12-02  

---

## 1. Object-Oriented Design Philosophy

RestoOS demonstrates genuine OOAD principles without artificial overengineering:
- **Rich Domain Entities over Anemic Models:** Core invariants (e.g., 5-state `Order` transitions, item-level status derivation, `Bill` payable-version lock) live inside domain classes/aggregates rather than scattered `if/else` blocks in controllers.
- **Role Composition over Forced Inheritance:** `StaffUser` holds a `StaffRole` enum/permission set (`OWNER`, `MANAGER`, `KITCHEN_STAFF`, `WAITER`, `CASHIER`) rather than forcing JPA table-per-subclass inheritance across staff roles (`User -> Waiter/Kitchen/Owner`), which avoids rigid polymorphism if a staff member's role changes.
- **Polymorphism Where Justified:** `PaymentGateway` interface (`RazorpayPaymentGateway`, `MockPaymentGateway`) and `TaxCalculationStrategy` / `DiscountPolicy` demonstrate clean runtime polymorphism.

---

## 2. Key MVP Domain Classes & Responsibilities

| Class / Aggregate | Type | Key Attributes & Types | Core Operations & Invariants | Multiplicity & Lifecycle |
|---|---|---|---|---|
| `Restaurant` | Entity | `id: Long`, `name: String`, `currency: String` (`INR`), `timezone: String` (`Asia/Kolkata`), `taxConfig: TaxChargePolicy` | `updateProfile(...)`, `updateBillingPolicy(...)` | 1 per deployment (`DEC-008`) |
| `StaffUser` | Entity | `id: Long`, `username: String`, `passwordHash: String`, `role: StaffRole`, `active: boolean` | `authenticate()`, `deactivate()`, `hasPermission(...)` | Owned by `identity` |
| `DiningTable` | Entity | `id: Long`, `tableCode: String`, `capacity: int`, `activeQr: TableQrIdentity` | `rotateQrToken()`, `isQrValid(tokenHash)` | 1 table → 0..1 active `TableQrIdentity`; 0..1 `OPEN` `TableSession` |
| `TableSession` | Aggregate Root | `id: Long`, `publicId: UUID`, `table: DiningTable`, `status: TableSessionStatus`, `joinCodeHash: String`, `joinCodeExpiresAt: Instant`, `version: Long` | `open(...)`, `bindCustomer(tokenHash)`, `rotateJoinCode(...)`, `close(allOrdersResolved, billPaid)` | Composes `CustomerSession` (0..1 active), `ServiceRequest` (0..*), `Bill` (0..1) |
| `CustomerSession` | Entity | `id: Long`, `sessionTokenHash: String`, `status: CustomerSessionStatus`, `boundAt: Instant`, `revokedAt: Instant` | `revoke(reason)` | Lifecycle bound to `TableSession` |
| `MenuItem` | Entity | `id: Long`, `category: MenuCategory`, `name: String`, `basePrice: BigDecimal`, `available: boolean`, `modifierGroups: List<ModifierGroup>` | `toggleAvailability()`, `calculateConfiguredPrice(selectedModifiers)` | Referenced (not composed) by `OrderItem` via snapshot |
| `Order` | Aggregate Root | `id: Long`, `orderNumber: String`, `tableSession: TableSession`, `status: OrderStatus`, `idempotencyKey: String`, `subtotal: BigDecimal`, `version: Long` | `place(...)`, `accept(staffId)`, `startPreparing()`, `recomputeStatusFromItems()`, `cancelByCustomer()`, `cancelByStaff(staffId, reason)`, `reject(staffId, reason)` | Composes `OrderItem` (1..*), `OrderStatusEvent` (1..*), `PreparationIssue` (0..*) |
| `OrderItem` | Entity | `id: Long`, `itemNameSnapshot: String`, `unitPriceSnapshot: BigDecimal`, `modifiersSnapshotJson: String`, `quantity: int`, `status: OrderItemStatus`, `version: Long` | `markReady()`, `markServed(waiterId)`, `cancel(...)` — **Invariant:** cannot mark `SERVED` unless `READY` | Owned by `Order` (composition) |
| `PreparationIssue` | Entity | `id: Long`, `orderItem: OrderItem` (nullable), `issueType: IssueType`, `reason: String`, `status: IssueStatus`, `reportedBy: Long` | `report(...)`, `resolve(staffId, note)` — separate from 5-state `OrderStatus` | Owned by `Order` |
| `DeliveryClaim` | Entity | `id: Long`, `order: Order`, `waiterId: Long`, `status: ClaimStatus`, `items: List<DeliveryClaimItem>`, `claimedAt: Instant`, `version: Long` | `claimItems(waiterId, items)`, `release()`, `complete()` — mandatory before serving (`Q-P2-06`) | Composes `DeliveryClaimItem` (1..*) |
| `DeliveryClaimItem` | Entity | `id: Long`, `orderItem: OrderItem`, `status: ClaimItemStatus` | `markServed()`, `release()` — protected by partial UQ index | Owned by `DeliveryClaim` |
| `ServiceRequest` | Entity | `id: Long`, `tableSession: TableSession`, `requestType: ServiceRequestType`, `status: ServiceRequestStatus`, `acknowledgedBy: Long`, `resolvedBy: Long`, `version: Long` | `acknowledge(waiterId)`, `resolve(waiterId)` | Owned by `TableSession` |
| `Bill` | Aggregate Root | `id: Long`, `tableSession: TableSession`, `status: BillStatus`, `subtotal: BigDecimal`, `taxAmount: BigDecimal`, `serviceCharge: BigDecimal`, `discountAmount: BigDecimal`, `roundingAdjustment: BigDecimal`, `totalAmount: BigDecimal`, `billVersion: Long` | `recalculateFromOrders(orders, policy)`, `lockForPayment()`, `markPaid(verifiedTotal)` | 1 `Bill` per `TableSession`; composes `BillLine` (1..*) |
| `PaymentAttempt` | Entity | `id: Long`, `bill: Bill`, `billVersionAtCreation: Long`, `method: PaymentMethod`, `gatewayOrderId: String`, `gatewayPaymentId: String`, `amount: BigDecimal`, `currency: String`, `status: PaymentStatus` | `markPending()`, `markSuccessful(evidence)`, `markFailed(reason)` | Owned by `Bill` |
| `Refund` | Entity | `id: Long`, `paymentAttempt: PaymentAttempt`, `amount: BigDecimal`, `reason: String`, `gatewayRefundId: String`, `status: RefundStatus`, `createdBy: Long` | `initiate(...)`, `markProcessed(...)` | Linked to `PaymentAttempt` & `Bill` (never overwrites payment) |
| `AuditEvent` | Entity | `id: Long`, `actorType: ActorType`, `actorId: Long`, `action: String`, `entityType: String`, `entityId: String`, `beforeJson: String`, `afterJson: String`, `reason: String`, `occurredAt: Instant` | Append-only factory `AuditEvent.record(...)` | Independent immutable ledger |

---

## 3. Justified Design Patterns

| Pattern | Where Applied | Problem Solved |
|---|---|---|
| **Strategy / Adapter** | `PaymentGateway` (`RazorpayPaymentGateway`, `MockPaymentGateway`) | Decouples billing from Razorpay SDK; enables isolated tests (`DEC-010`). |
| **State Machine (Domain)** | `Order.transitionTo(...)`, `OrderItem`, `TableSession`, `Bill` | Prevents invalid state jumps (e.g., `PLACED` → `SERVED`) centrally in domain entities. |
| **Snapshot / Value Object** | `OrderItem` price/modifier snapshots, `BillLine`, `Money` (`BigDecimal`) | Ensures future menu edits never mutate historical orders or bills (`FR-007`). |
| **Observer (Spring Domain Events)** | `@TransactionalEventListener(AFTER_COMMIT)` → STOMP | Guarantees real-time UI updates only fire after PostgreSQL commits (`ADR-007`). |
| **Repository & Service Layer** | Spring Data JPA Repositories + `@Transactional` Services | Clean separation of persistence, domain logic, and MVC controllers. |

*Editable UML sources:* [domain-class-diagram.puml](./DIAGRAMS/UML/domain-class-diagram.puml), [design-class-diagram.puml](./DIAGRAMS/UML/design-class-diagram.puml).


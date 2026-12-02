# State Machines and Domain Invariants — RestoOS

**Document Status:** `DESIGNED` — `REVIEW REQUIRED`  
**Last Updated:** 2026-12-02  

---

## 1. Ten Independent State Machines

| Entity | States | Terminal States |
|---|---|---|
| 1. **Order** (`OrderStatus`) | `PLACED` → `ACCEPTED` → `PREPARING` → `READY` → `SERVED` *(Exc: `REJECTED`, `CANCELLED`)* | `SERVED`, `REJECTED`, `CANCELLED` |
| 2. **Order Item** (`OrderItemStatus`) | `PLACED` → `ACCEPTED` → `PREPARING` → `READY` → `SERVED` *(Exc: `REJECTED`, `CANCELLED`)* | `SERVED`, `REJECTED`, `CANCELLED` |
| 3. **Dining Session** (`TableSessionStatus`) | `OPEN` → `BILL_REQUESTED` → `CLOSED` | `CLOSED` |
| 4. **Customer Credential** (`CustomerSessionStatus`) | `ACTIVE` → `REVOKED` / `EXPIRED` | `REVOKED`, `EXPIRED` |
| 5. **Service Request** (`ServiceRequestStatus`) | `PENDING` → `ACKNOWLEDGED` → `RESOLVED` | `RESOLVED` |
| 6. **Preparation Issue** (`IssueStatus`) | `OPEN` → `RESOLVED` / `CANCELLED` | `RESOLVED`, `CANCELLED` |
| 7. **Delivery Claim** (`ClaimStatus` / `ClaimItemStatus`, mandatory) | `CLAIMED` → `COMPLETED` / `RELEASED` (`SERVED` per item) | `COMPLETED`, `RELEASED` |
| 8. **Bill** (`BillStatus`) | `OPEN` (`UNPAID`) → `PAYMENT_PENDING` → `PAID` → `PARTIALLY_REFUNDED` / `REFUNDED` *(or `SETTLED_ZERO`)* | `PAID`, `REFUNDED`, `SETTLED_ZERO` |
| 9. **Payment Attempt** (`PaymentStatus`) | `INITIATED` → `PENDING` → `SUCCESSFUL` / `FAILED` / `EXPIRED` → `REFUNDED` | `FAILED`, `EXPIRED`, `REFUNDED` |
| 10. **Refund** (`RefundStatus`) | `INITIATED` → `PROCESSED` / `FAILED` | `PROCESSED`, `FAILED` |

---

## 2. Order Transition Matrix (`PLACED → ACCEPTED → PREPARING → READY → SERVED`)

| From | Event | To | Authorised Actor | Preconditions & Validation | Side Effects & Audit |
|---|---|---|---|---|---|
| *(New)* | `placeOrder` | `PLACED` | Customer | Active `CustomerSession`, valid items/prices, idempotency key | Snapshot `OrderItem`s, `OrderStatusEvent`, recalculate `Bill` |
| `PLACED` | `acceptOrder` | `ACCEPTED` | Kitchen Staff, Manager, Owner | Order still `PLACED` (`@Version` check) | All items → `ACCEPTED`, `OrderStatusEvent` |
| `PLACED` | `rejectOrder` | `REJECTED` | Kitchen Staff, Manager, Owner | Mandatory `reason` | All items → `REJECTED`, recalculate `Bill`, notify |
| `PLACED` | `cancelByCustomer` | `CANCELLED` | Customer | Order still `PLACED` (before kitchen accept) | All items → `CANCELLED`, recalculate `Bill` |
| `ACCEPTED`/`PREPARING`/`READY` | `cancelByStaff` | `CANCELLED` | Manager, Owner, Cashier (if delegated) | Mandatory `reason`; if `Bill` already `PAID`, trigger `Refund` workflow | Active items → `CANCELLED`, recalculate `Bill`, `AuditEvent` |
| `ACCEPTED` | `startPreparing` | `PREPARING` | Kitchen Staff | At least 1 active item | Active `ACCEPTED` items → `PREPARING` |
| `PREPARING` | `markReady` | `READY` | Kitchen Staff | **All** active items are `READY` (or `SERVED`) | Emit `OrderReadyEvent` to Waiter & Customer |
| `READY` | `markServed` | `SERVED` | Waiter, Manager, Owner | **All** active items are `SERVED`; `@Version` concurrency check | Record `served_by` waiter ID; emit `OrderServedEvent` |

---

## 3. Item-Level Derivation & Mixed-State Invariants (`FR-029`, `Q-007`)

`Order.recomputeStatusFromItems()` enforces these deterministic rules on active (non-cancelled, non-rejected) `OrderItem`s:
- **One item `READY`, another `PREPARING`:** Order remains `PREPARING` (Waiter sees the single `READY` item in the ready queue; Order is **not** marked `READY`).
- **One item `SERVED`, another `PREPARING`:** Order remains `PREPARING` (never prematurely `SERVED`).
- **One item `CANCELLED`, all remaining items `READY`:** Order transitions to `READY` (cancelled items excluded from readiness requirement).
- **All items `CANCELLED`:** Order transitions to `CANCELLED`; `Bill` recalculates.
- **Unresolved `PreparationIssue` (`OPEN`):** Blocks affected item/order from being marked `READY` unless kitchen/manager resolves or cancels the affected item (`Q-P2-03`).
- **Duplicate `markReady` / `markServed`:** Optimistic locking (`@Version`) + idempotent guard rejects stale second request with `409 Conflict`.
- **Concurrent Customer Cancel vs. Kitchen Accept:** Both mutate `Order` with `@Version`; whichever commits first wins (`PLACED` → `CANCELLED` or `PLACED` → `ACCEPTED`), and the loser receives `409 Conflict`.
- **Zero-Amount / Fully Cancelled Session:** If all orders in a `TableSession` are `CANCELLED`/`REJECTED` (`Bill.totalAmount == 0.00`), `Bill` moves to `SETTLED_ZERO` (no fictitious `PaymentAttempt` required), allowing staff to close the `TableSession`.


# User Flows — RestoOS

**Document Status:** `REVIEW REQUIRED` *(Updated with Owner Decisions Q-001–Q-010)*  
**Last Updated:** 2026-12-02  

---

## 1. End-to-End Dine-In Core Journey (5-State Lifecycle & Single-Customer Session)

```mermaid
flowchart TD
    S0[Staff opens TableSession when guests seat] --> A[One Customer scans Table QR]
    A --> B{Valid QR & Session open & unbound?}
    B -- Invalid/Closed --> ERR1[Show error / Ask staff to open table]
    B -- Bound to another device --> ERR2[Block takeover / Ask staff for session recovery]
    B -- Valid & Unbound --> C[Bind Customer Session & Load Menu]
    C --> D[Browse Categories, Select Items & Modifiers]
    D --> E[Review Cart & Submit Order]
    E --> F{Server validates stock, price & idempotency}
    F -- Stale/Unavailable --> ERR3[Reject & show updated menu/price]
    F -- Valid --> G[Persist Order PLACED + Snapshot]
    G --> H[Push to KDS, Generalised Waiter, Owner]
    H --> I{Customer cancels before Accept OR Kitchen reviews?}
    I -- Customer Cancels PLACED --> CAN1[Order CANCELLED]
    I -- Kitchen Rejects with Reason --> REJ[Order REJECTED -> Notify]
    I -- Kitchen Explicitly Accepts --> J[ACCEPTED -> PREPARING -> READY]
    J --> K[Any Waiter delivers & marks SERVED]
    K --> M{Order more or Pay Combined Bill?}
    M -- Order More --> D
    M -- View Bill --> N[Server computes Combined Bill in INR]
    N --> O[Customer pays via Razorpay OR Cashier records Cash]
    O --> P{Razorpay Webhook/Signature Verified OR Cash Audited?}
    P -- Pending/Failed --> R[Bill stays UNPAID -> Retry or Staff Recovery]
    P -- Verified PAID --> Q[Browser-Printable Receipt -> Staff closes TableSession]
```

---

## 2. Detailed Plain-Language Journeys & Exception Paths

### 2.1 Staff-Opened Session & Single-Customer Ordering (Journeys 1–4, 8)
1. **Open Session & Scan QR:** Staff opens `TableSession` when guests sit. One customer scans the table QR → server validates token & session → binds ephemeral credential to that device. *Exceptions:* Unopened/closed session shows "Ask staff to open table"; second device is blocked from auto-takeover and directed to staff-authorised session recovery (`Q-P2-01`).
2. **Browse Menu:** Customer filters categories, searches items, views INR prices/availability. *Exception:* Unavailable items disabled.
3. **Add & Submit:** Customer selects modifiers, adds notes, submits with idempotency key. *Exceptions:* Stale price/unavailable item rejected with diff; network drop retries safely without duplicate order.
4. **Additional Orders & Pre-Accept Cancel:** Customer places follow-up orders in the same `TableSession` (all combine into one bill), or cancels an order still in `PLACED` state before kitchen acceptance.
5. **Track 5-State Progress:** Customer tracks `PLACED` → `ACCEPTED` → `PREPARING` → `READY` → `SERVED` (plus item-level readiness). *Exception:* Reconnect reloads full server state.

### 2.2 Kitchen & Generalised Waiter Service (Journeys 5–7, 9–10)
6. **Kitchen Explicit Accept:** KDS receives `PLACED` ticket → kitchen must explicitly tap Accept (`ACCEPTED`) or Reject with mandatory reason (`REJECTED`).
7. **Prepare & Item/Order Ready:** Kitchen marks `PREPARING`, toggles individual items `READY` (`FR-029`), and marks full order `READY` only when all active items are ready. Prep delays use a separate issue flag (no 6th normal state).
8. **Generalised Waiter Delivery:** Any authenticated waiter sees all tables' `READY` orders/items on the generalised dashboard, delivers to the table, and taps `Mark Served` (`READY` → `SERVED`). *Exception:* Optimistic locking/concurrency guard prevents two waiters from marking the same item `SERVED` twice; cannot mark `SERVED` before `READY`.
9. **Call Waiter & Resolve:** Customer taps "Call Waiter" (rate-limited/grouped) → any waiter sees alert, taps `Acknowledge` (`ACKNOWLEDGED`), attends table, and taps `Resolve` (`RESOLVED`) with attribution & concurrency protection.

### 2.3 Combined Billing, Razorpay, Cash & Session Closure (Journeys 11–14, 19)
10. **Combined Bill:** Server computes one combined `TableSession` bill (`BigDecimal`/`NUMERIC`, configurable taxes/discounts/service charges/rounding; no split/partial bills).
11. **Razorpay Payment:** Backend creates Razorpay payment order/QR/link → customer pays → Razorpay sends signed webhook → server verifies signature, `INR` currency, full amount, bill/txn ref, and idempotency → `Payment` `SUCCESSFUL`, `Bill` `PAID`, browser-printable receipt ready.
12. **Pending / Failed / Duplicate Webhook:** Bill stays `UNPAID`/`PAYMENT_PENDING` on redirect alone or failed/pending callbacks; duplicate webhooks are ignored idempotently; staff can query Razorpay status or record manual cash (`FR-021`, `FR-028`).
13. **Session Closure:** Staff closes `TableSession` **only** after all orders are resolved (`SERVED`/`CANCELLED`/`REJECTED`) and the bill is `PAID`; customer-session credentials immediately become invalid.
14. **Post-Acceptance Cancellation & Refund:** Authorised staff cancels with mandatory reason and creates a separate linked refund/adjustment record (`FR-027`).

### 2.4 Owner Administration & Later ERP (Journeys 15–18, 20)
15. **Menu, Tables/QR & Staff:** Owner manages menu/availability (`FR-023`), tables & ZXing QRs (`FR-002`), individual staff accounts (`FR-024`), and single-restaurant tax/Razorpay env config (`FR-001`).
16. **Live Operations & Reports:** Owner monitors 5-state live dashboard (`FR-022`) and Chart.js analytics (`FR-025`).
17. **Later ERP (Phase 3):** Inventory, versioned recipes, vendor POs, goods receiving, wastage, and estimated food cost (`FR-032`–`FR-035`).

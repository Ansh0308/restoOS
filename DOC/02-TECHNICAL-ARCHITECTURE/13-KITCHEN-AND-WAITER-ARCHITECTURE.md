# Kitchen and Waiter Architecture — RestoOS (`Q-P2-03`, `Q-P2-04`, `Q-P2-06`)

**Document Status:** `DESIGNED` — `REVIEW REQUIRED`  
**Last Updated:** 2026-12-02  

---

## 1. Kitchen Display System & Preparation Issues (`Q-P2-03`)

- **Explicit Acceptance:** New orders enter as `PLACED` and remain there until kitchen explicitly accepts (`ACCEPTED`) or rejects with a mandatory reason (`REJECTED`).
- **Item-Level Preparation (`FR-029`):** Kitchen toggles individual `OrderItem`s (`PREPARING` → `READY`). `Order.recomputeStatusFromItems()` advances `Order` to `READY` only when **all** active items are `READY` (or `SERVED`).
- **Preparation Issues (`PreparationIssue`):** Modelled separately from the 5-state order lifecycle (`ADR-005`) with `issueId`, `orderId`, optional `orderItemId`, `issueType`, `reason`, `reportedBy`, `createdAt`, `status` (`OPEN`, `RESOLVED`, `CANCELLED`), `resolvedBy`, `resolvedAt`.
  - **Readiness Blocking Rule:** An `OPEN` `PreparationIssue` blocks marking the affected item/order `READY` until resolved or until the affected item is cancelled by authorised staff (triggering bill recalculation / refund if paid).

---

## 2. Generalised Waiter Dashboard & Mandatory Delivery Claims (`Q-P2-06`)

All authenticated waiters share one generalised dashboard showing all tables (`DEC-015`). There are **no** permanent waiter-to-table assignments, and the formal order lifecycle remains strictly 5 states (`PLACED → ACCEPTED → PREPARING → READY → SERVED`).

### Why Order-Level-Only Claims Were Replaced
A partial unique index on `delivery_claims(order_id) WHERE status = 'CLAIMED'` would block a second waiter from collecting newly ready items (e.g., mains) on the same order while another waiter is delivering earlier ready items (e.g., drinks).

### Final Design: `DeliveryClaim` Header + `DeliveryClaimItem` Detail (`ADR-006`)
- **`delivery_claims` (Header):** Represents one waiter's pickup trip (`id`, `order_id`, `waiter_id`, `status`: `CLAIMED` | `COMPLETED` | `RELEASED`, `claimed_at`, `released_at`, `completed_at`, `version`).
- **`delivery_claim_items` (Detail):** Links the claim to 1..* specific `order_item_id`s (`id`, `delivery_claim_id`, `order_item_id`, `status`: `CLAIMED` | `SERVED` | `RELEASED`).
- **Database Concurrency Guard:** Partial unique index **`uq_active_claim_per_order_item` on `delivery_claim_items (order_item_id) WHERE status = 'CLAIMED'`**. Two waiters can **never** claim the same ready item simultaneously, while different ready items of the same order can be collected independently.

### Waiter & Customer Workflow
1. **Collect Order / Collect Items:** Any authenticated waiter taps **Collect Order** (atomically claims all currently `READY`, unclaimed items of that order) or **Collect Items** (claims selected `READY` items).
2. **Visibility to Other Waiters:** Other waiters see *"Being collected by [Waiter Name]"* on those claimed items and cannot claim or serve them.
3. **Customer-Facing Wording (Without Adding a 6th Order State):**
   - Formal `OrderStatus` remains `READY` (or `PREPARING` if other items are still cooking).
   - If **all** active items on the order are `CLAIMED` (or `SERVED` + `CLAIMED`), the customer UI may display *"Your order is on its way"*.
   - If **only some** items are `CLAIMED`, the customer UI displays *"Some items are on their way to your table"* (never implying the entire order is on its way).
4. **Mark Served:** Only the claiming waiter (or an authorised Manager/Owner override) can mark those claimed items `SERVED`, advancing `DeliveryClaimItem` → `SERVED` (and `DeliveryClaim` → `COMPLETED` when all its items are `SERVED`), recording `served_by = waiter_id`, and triggering `Order.recomputeStatusFromItems()`.
5. **Safe Release, Recovery & Reassignment:** If a waiter cannot complete delivery, the waiter or a Manager/Owner can **Release Claim** (`RELEASED`, logging an `AuditEvent`), making the `READY` items immediately claimable by any waiter. Manager/Owner can also directly reassign a claim.

---
name: restoos-realtime-operations
description: Enforce RestoOS 5-state order lifecycle, item-level readiness, preparation issues, mandatory waiter delivery claims, and after-commit STOMP events.
---

# RestoOS Real-Time Operations

## When to Use
Activate during `IMP-2.1`, `IMP-2.2`, `IMP-2.3` (STOMP, KDS, generalised waiter dashboard, service requests).

## Mandatory Rules (`DOC/02-TECHNICAL-ARCHITECTURE/09`, `11`, `13`)
- **5-State Lifecycle:** Strictly `PLACED → ACCEPTED → PREPARING → READY → SERVED` (`REJECTED`, `CANCELLED` exceptions). Never reintroduce `OUT_FOR_DELIVERY`, `COMPLETED`, or `ON_HOLD` as normal states.
- **Item-Level & Issues:** Explicit kitchen acceptance mandatory; `Order` `READY`/`SERVED` derived from all active `OrderItem`s; `OPEN` `PreparationIssue` blocks readiness.
- **Mandatory Waiter Claims:** Generalised dashboard (no table assignments); `DeliveryClaim` + `DeliveryClaimItem` (`uq_active_claim_per_order_item`) + `@Version` required before `SERVED`. Accurate customer copy (*"Your order is on its way"* vs. *"Some items are on their way"*).
- **STOMP:** Publish only via `@TransactionalEventListener(AFTER_COMMIT)`; clients resync full state via HTTP GET on reconnect.


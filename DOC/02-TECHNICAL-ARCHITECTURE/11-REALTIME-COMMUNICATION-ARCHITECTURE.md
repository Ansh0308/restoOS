# Real-Time Communication Architecture — RestoOS

**Document Status:** `DESIGNED` — `REVIEW REQUIRED`  
**Protocol:** WebSocket / STOMP (`spring-boot-starter-websocket`)  
**Last Updated:** 2026-12-02  

---

## 1. Core Architectural Rules (`ADR-007`)
1. **PostgreSQL Is Source of Truth:** STOMP messages are lightweight change notifications, never the sole record of state.
2. **After-Commit Publishing Only:** Domain services publish Spring application events; `StompNotificationListener` handles them with `@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)`. Rolled-back transactions never emit alerts.
3. **In-Process STOMP Broker:** Sufficient for single-restaurant deployment; avoids external RabbitMQ/Redis infrastructure.
4. **Reconnect Recovery (`SUP-OPS-001`):** Every client (KDS, Waiter, Owner, Customer) triggers an HTTP GET resync on WebSocket reconnect to recover any missed updates.

---

## 2. Authorised STOMP Destinations & Isolation

| Destination | Authorised Subscribers | Events Published |
|---|---|---|
| `/topic/kitchen` | `ROLE_KITCHEN_STAFF`, `ROLE_MANAGER`, `ROLE_OWNER` | `ORDER_PLACED`, `ORDER_CANCELLED`, `PREP_ISSUE_UPDATED` |
| `/topic/waiter` | `ROLE_WAITER`, `ROLE_MANAGER`, `ROLE_OWNER` | `ORDER_ITEM_READY`, `ORDER_READY`, `ORDER_SERVED`, `DELIVERY_CLAIMED`, `SERVICE_REQUEST_CREATED`, `SERVICE_REQUEST_UPDATED` |
| `/topic/owner` | `ROLE_OWNER`, `ROLE_MANAGER` | All order, bill, payment (`BILL_PAID`), and session events |
| `/topic/session/{tableSessionPublicId}` | Only the active `CustomerSession` bound to that `tableSessionPublicId` | `ORDER_STATUS_CHANGED`, `ITEM_STATUS_CHANGED`, `SERVICE_REQUEST_UPDATED`, `BILL_UPDATED`, `SESSION_REVOKED`, `SESSION_CLOSED` |

*Security Enforcement:* A custom STOMP `ChannelInterceptor` validates staff roles or `CustomerSession` cookie ownership on every `CONNECT` and `SUBSCRIBE` frame; client-sent messages to `/topic/*` are blocked.


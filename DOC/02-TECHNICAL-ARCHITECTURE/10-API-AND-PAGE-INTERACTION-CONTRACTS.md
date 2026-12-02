# API and Page Interaction Contracts — RestoOS

**Document Status:** `DESIGNED` — `REVIEW REQUIRED`  
**Last Updated:** 2026-12-02  

---

## 1. Interaction Model & Consistent Error Format

Because RestoOS uses **Spring MVC + Thymeleaf**, full-page navigations return HTML views, while interactive operations (cart/order submit, KDS transitions, waiter mark-served, Razorpay initiation, webhooks) use JSON endpoints with standard HTTP status codes (`200`, `201`, `400`, `401`, `403`, `404`, `409 Conflict`, `422`, `429`).

```json
{
  "timestamp": "2026-12-02T09:30:00Z",
  "status": 409,
  "error": "CONFLICT",
  "code": "ORDER_ALREADY_ACCEPTED",
  "message": "Order cannot be cancelled by customer after kitchen acceptance.",
  "path": "/api/customer/orders/1042/cancel"
}
```

---

## 2. Endpoint & Route Inventory

| ID | Method & Path | Surface / Type | Authorised Actor | Auth / Idempotency / Tx | Reqs |
|---|---|---|---|---|---|
| `API-AUTH-01` | `GET /login`, `POST /login`, `POST /logout` | Thymeleaf / Form | Staff | Spring Security form login + CSRF | `FR-024` |
| `API-SES-01` | `GET /q/{qrToken}` | Thymeleaf | Public (QR scan) | Validates QR hash; shows menu or join-code prompt (`Q-P2-01`) | `FR-003` |
| `API-SES-02` | `POST /api/customer/session/join` | JSON | Public w/ Join Code | Rate-limited; atomic bind (`uq_session_one_active_customer`); sets `HttpOnly` cookie | `SUP-SEC-002` |
| `API-SES-03` | `POST /staff/tables/{id}/session/open`, `POST /staff/sessions/{id}/join-code/regenerate` | Form/JSON | Waiter(C), Manager, Owner | Opens `TableSession` or regenerates 15m single-use HMAC join code | `FR-008`, `Q-P2-05` |
| `API-SES-04` | `POST /staff/sessions/{id}/recover` | JSON | Manager, Owner, Waiter(C) | Revokes old `CustomerSession`, issues new join code, `AuditEvent` | `SUP-SEC-002` |
| `API-SES-05` | `POST /staff/sessions/{id}/close` | JSON | Cashier, Manager, Owner, Waiter(C) | Requires all orders resolved + bill `PAID`/`SETTLED_ZERO` | `BR-QR-03` |
| `API-MNU-01` | `GET /menu` (Customer) · `/admin/menu/**` (Staff) | Thymeleaf | Customer / Owner, Manager | Customer sees published items; Owner CRUD + availability toggle | `FR-004`, `FR-023` |
| `API-ORD-01` | `POST /api/customer/orders` | JSON | Customer | `CustomerSession` cookie; `Idempotency-Key` header; `@Transactional` | `FR-006`–`008`, `SUP-ORD-001` |
| `API-ORD-02` | `POST /api/customer/orders/{id}/cancel` | JSON | Customer | Allowed only if `PLACED`; `@Version` | `FR-027` |
| `API-KDS-01` | `GET /kds` · `POST /api/kds/orders/{id}/accept|prepare|ready|reject` | Thymeleaf / JSON | Kitchen, Manager, Owner | `@Version`; `reject` requires `reason` | `FR-010`, `FR-027` |
| `API-KDS-02` | `POST /api/kds/order-items/{id}/ready` · `/api/kds/issues` | JSON | Kitchen, Manager, Owner | Item-level readiness & separate `PreparationIssue` | `FR-029`, `Q-P2-03` |
| `API-WTR-01` | `GET /waiter` · `POST /api/waiter/orders/{id}/collect` (body: `orderItemIds[]`) · `POST /api/waiter/claims/{id}/release` · `POST /api/waiter/order-items/{id}/served` | Thymeleaf / JSON | Waiter, Manager, Owner | Mandatory atomic `DeliveryClaimItem` before `SERVED`; `@Version` guard; records `waiter_id` | `FR-011`, `FR-012`, `Q-P2-06` |
| `API-SR-01` | `POST /api/customer/service-requests` · `POST /api/waiter/service-requests/{id}/ack|resolve` | JSON | Customer / Waiter, Manager | Rate-limited customer calls; `@Version` waiter ack/resolve | `FR-014`, `FR-015` |
| `API-BIL-01` | `GET /customer/bill` · `GET /staff/bills/{id}/receipt` | Thymeleaf | Customer / Cashier, Manager, Owner | Server-computed combined bill; browser-printable receipt | `FR-017` |
| `API-PAY-01` | `POST /api/customer/bill/pay` | JSON | Customer | Locks `bill_version`; calls `PaymentGateway` (Razorpay/Mock) | `FR-018`, `SUP-PAY-001` |
| `API-PAY-02` | `POST /api/webhooks/razorpay` | JSON (External) | Razorpay | CSRF-exempt, raw-body `X-Razorpay-Signature` HMAC verify, idempotent | `FR-019`, `FR-020` |
| `API-PAY-03` | `POST /api/staff/bills/{id}/cash-payment` · `POST /api/staff/payments/{id}/refund` | JSON | Cashier, Manager, Owner | Full cash settlement or linked refund + `AuditEvent` | `FR-021`, `FR-027`, `FR-028` |
| `API-ADM-01` | `/admin/dashboard`, `/admin/tables/**`, `/admin/staff/**`, `/admin/reports/**`, `/admin/settings` | Thymeleaf / JSON | Owner, Manager (scoped) | Chart.js JSON feeds, ZXing QR PNG download, settings | `FR-001`, `FR-002`, `FR-022`, `FR-024`–`026` |


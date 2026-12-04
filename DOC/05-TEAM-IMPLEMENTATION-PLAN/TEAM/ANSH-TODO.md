# Ansh — Individual Developer TODO (`28` pts / `31.1%`)

**Developer:** Ansh | **Assigned Modules:** `shared`, `audit` (core), `dining`, `ordering`, `notification`, `reporting` (Charts), `erp.inventory`, `erp.recipes`  
**Peer Reviewer Role:** Reviews **Bhavin** | **Integration Coordinator:** `EXEC-02`, `EXEC-05`  
**Local Setup:** Java 21, Docker Desktop running, isolated local PostgreSQL 16 (`COMPOSE_PROJECT_NAME=restoos_ansh`), `restoos-*` local skills.  
**Shared-File Rule:** Never edit `pom.xml`, `application.yml`, or `templates/fragments/` without Coordinator/owner PR review; update only `PROGRESS/ANSH-PROGRESS.md`.

---

## `EXEC-01` — Shared Foundation (`T-01.2`, 3 pts, Reviewer: Trith, `READY FOR REVIEW`)
- [x] **Branch:** `feat/ansh/t-01-2-shared-contracts` (after `T-01.1` merges)
- [x] Implement `com.restoos.shared` (`BaseEntity`, `Money`, `DomainException`, `IdempotencyRecord`) & `com.restoos.audit` (`AuditEvent`, `AuditService`, `FR-026`)
- [x] Define Java contracts (`MenuReadContract`, `SessionReadContract`, `OrderContract`, `BillingOrderContract`, domain event records)
- [x] Unit tests + Testcontainers `AuditService` test (`TST-AUD-001`); DoD: `.\mvnw.cmd test` passes (`8/8`), ready for PR review by Trith.

## `EXEC-02` — Customer Dining Session & Menu Browse (`T-02.3`, 5 pts, Reviewer: Trith, `READY FOR REVIEW`)
- [x] **Branch:** `feat/ansh/t-02-3-dining-session` (`V4__dining_and_customer_sessions.sql`)
- [x] Implement `dining/` (`TableSession`, 15-min single-use `HMAC-SHA256` Join Code, max 5 attempts, `CustomerSession` anti-hijack lock, staff open/recover/close)
- [x] Implement `CUS-01`, `CUS-02`, `CUS-03`, `CUS-11`, `WTR-07` (via `MenuReadContract` / `FakeMenuReadService` fallback)
- [x] Tests: `TST-SEC-002`, `003`, `TST-SES-001`, `TST-MNU-001` (`.\mvnw.cmd test` PASS `15/15` incl. partial UQ index concurrency + 5-attempt lockout); DoD: PR ready for Trith.

## `EXEC-03` — Cart, Order Placement & Snapshots (`T-03.1`, 5 pts, Reviewer: Trith, `READY FOR REVIEW`)
- [x] **Branch:** `feat/ansh/t-03-1-ordering` (`V5__orders_and_snapshots.sql`)
- [x] Implement `ordering/` (Cart, server-side price/stock validation, `Idempotency-Key`, `Order`/`OrderItem` `BigDecimal` snapshots, `OrderStatusEvent`, customer pre-accept cancel `PLACED`)
- [x] Implement `CUS-04`, `CUS-05` + `TST-CRT-001`, `TST-ORD-001`–`003`, `TST-CAN-001` (pre-accept) (`.\mvnw.cmd test` PASS `29/29`).

## `EXEC-04` — STOMP Notifications & Customer Live Tracking (`T-04.1`, 5 pts, Reviewer: Trith, `READY FOR REVIEW`)
- [x] **Branch:** `feat/ansh/t-04-1-stomp-customer-live`
- [x] Implement `notification/` (WebSocket/STOMP `ChannelInterceptor` isolating `/topic/session/{id}`, `@TransactionalEventListener(AFTER_COMMIT)`)
- [x] Implement `CUS-06` (5-state tracking, item readiness, accurate *"Your order is on its way"* vs. *"Some items are on their way to your table"* copy, reconnect HTTP resync `/api/customer/orders/live`) & `CUS-07` (Call Waiter `/customer/call-waiter`)
- [x] Tests: `TST-RT-001`, `002`, `TST-CUS-001`, `TST-SR-001` (`.\mvnw.cmd test` PASS `44/44`).

## `EXEC-05` — Owner Chart.js Analytics (`T-05.2`, 5 pts, Reviewer: Trith, `READY FOR REVIEW`)
- [x] **Branch:** `feat/ansh/t-05-2-owner-analytics`
- [x] Implement `reporting/` (`OWN-01` `/admin/dashboard`, `OWN-15`–`17` `/admin/reports/*`, `RPT-01`–`14` PostgreSQL queries, `Asia/Kolkata` timezone, Chart.js 4.x) + customer Razorpay/Mock checkout-to-analytics E2E tests (`TST-REP-001`, `.\mvnw.cmd test "-DargLine=-Xmx1536m"` PASS `56/56`).

## `EXEC-06` — Phase 3 Inventory & Recipes (`T-06.1`, 5 pts, Reviewer: Trith, `READY FOR REVIEW`)
- [x] **Branch:** `feat/ansh/t-06-1-erp-inventory` (`V10__erp_inventory_and_recipes.sql`)
- [x] Implement `erp.inventory/` & `erp.recipes/` (`FR-032`, `FR-033`, `SUP-INV-001`) + `TST-INV-001`, `002`.


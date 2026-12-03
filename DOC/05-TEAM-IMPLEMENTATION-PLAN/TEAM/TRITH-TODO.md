# Trith — Individual Developer TODO (`31` pts / `34.4%`)

**Developer:** Trith | **Assigned Modules:** `configuration`, `identity`, `restaurant`, `billing`, `payment`, `reporting` (Live Ops), `erp.expenses`, `erp.staffshifts`  
**Peer Reviewer Role:** Reviews **Ansh** | **Integration Coordinator:** `EXEC-01`, `EXEC-04`  
**Local Setup:** Java 21, Docker Desktop running, isolated local PostgreSQL 16 (`COMPOSE_PROJECT_NAME=restoos_trith`), `restoos-*` local skills.  
**Shared-File Rule:** Primary owner of `pom.xml`, `compose.yaml`, `application*.yml`, `V1__init.sql`; review PRs carefully; update only `PROGRESS/TRITH-PROGRESS.md`.

---

## `EXEC-01` — Project Scaffold, Docker PG 16 & Flyway V1 (`T-01.1`, 3 pts, Reviewer: Bhavin, `READY FOR REVIEW`)
- [x] **Branch:** `feat/trith/t-01-1-foundation-scaffold`
- [x] Verify Java 21, Docker Engine, ports; generate Maven Wrapper (`mvnw`/`mvnw.cmd`), `pom.xml` (Boot 3.5.x, PG 16, Flyway `flyway-database-postgresql`, ZXing, SpringDoc, Testcontainers)
- [x] Create `compose.yaml`, `.env.example`, `.gitignore`, `application*.yml` (`ddl-auto=validate`), `V1__init.sql`, `RestoOsApplicationTests` (Testcontainers)
- [ ] Merge to `main` first (`GATE-01` prerequisite for `T-01.2` & `T-01.3`).

## `EXEC-02` — Staff Identity, RBAC & Restaurant Profile (`T-02.1`, 5 pts, Reviewer: Bhavin, `NOT STARTED`)
- [ ] **Branch:** `feat/trith/t-02-1-identity-restaurant` (`V2__identity_and_restaurant.sql`)
- [ ] Implement `identity/` (Spring Security RBAC, BCrypt, `StaffUser`, login/logout, `OWN-09`, `OWN-10`) & `restaurant/` (`RestaurantProfile`, `INR`/`Asia/Kolkata`/configurable tax policy, `OWN-19`)
- [ ] Tests: `TST-CFG-001`, `TST-SEC-001` (401/403 RBAC).

## `EXEC-03` — Combined Billing Core & Basic Order View (`T-03.3`, 5 pts, Reviewer: Bhavin, `NOT STARTED`)
- [ ] **Branch:** `feat/trith/t-03-3-billing-core` (`V7__bills_and_bill_lines.sql`)
- [ ] Implement `billing/` (`BigDecimal` calculator, configurable tax/discount/service-charge/rounding, `bill_version`, `SETTLED_ZERO`, `CUS-08`, `OWN-12`, `OWN-20` printable receipt) & `OWN-11` basic order view
- [ ] Tests: `TST-BIL-001`, `TST-BIL-002`.

## `EXEC-04` — Owner Live Ops, Staff Cancel & PaymentGateway Prep (`T-04.3`, 5 pts, Reviewer: Bhavin, `NOT STARTED`)
- [ ] **Branch:** `feat/trith/t-04-3-live-ops-gateway-prep`
- [ ] Implement `OWN-02` Live Ops dashboard, staff post-acceptance cancellation + `Bill` recalculation (`FR-027` + `OWN-11`), and `PaymentGateway` interface + `MockPaymentGateway` (`IMP-2.4`).

## `EXEC-05` — Razorpay Integration, Reconciliation & Refunds (`T-05.1`, 8 pts, Reviewer: Bhavin, `NOT STARTED`)
- [ ] **Branch:** `feat/trith/t-05-1-razorpay-payments` (`V9__payments_webhooks_and_refunds.sql`)
- [ ] **Step 1:** Verify Razorpay Test-Mode QR Codes API vs. Orders/Checkout capability (`Q-P2-02`)
- [ ] **Step 2:** Implement `RazorpayPaymentGateway`, `CUS-09`, `10`, raw-body `X-Razorpay-Signature` HMAC webhook, `webhook_events` idempotency, late/excess payment `CONFLICT_RECONCILIATION_REQUIRED`, manual cash, linked `Refund`s, `OWN-13`, `14`
- [ ] Tests: `TST-PAY-001`–`005`, `TST-REC-001`, `TST-CAN-001` (refund).

## `EXEC-06` — Phase 3 Expenses, Cash, Shifts & Hardening (`T-06.3`, 5 pts, Reviewer: Bhavin, `NOT STARTED`)
- [ ] **Branch:** `feat/trith/t-06-3-erp-cash-hardening` (`V12__erp_expenses_cash_and_shifts.sql`)
- [ ] Implement `erp.expenses/` & `erp.staffshifts/` (`FR-036`, `FR-039` CSV export, `SUP-INV-001`) + security/backup/restore hardening (`IMP-3.4`).


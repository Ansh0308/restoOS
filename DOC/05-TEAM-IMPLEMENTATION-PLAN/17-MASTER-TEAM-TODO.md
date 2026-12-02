# Master Team TODO — RestoOS

**Document Status:** `DRAFT` — `REVIEW REQUIRED`  
**Initial Status:** All 18 tasks are `NOT STARTED`.  
**Last Updated:** 2026-12-02  

---

- **`EXEC-01` — Shared Foundation & Contracts** (`GATE-01-FOUNDATION`, Coord: **Trith**)
  - [ ] `T-01.1` (**Trith**, 3 pts): Maven Wrapper, Boot 3.5.x, Docker PG 16, `V1__init.sql`, Testcontainers test (`NOT STARTED`)
  - [ ] `T-01.2` (**Ansh**, 3 pts): `shared/` primitives, `audit/` (`AuditEvent`/`AuditService`), module Java interfaces & events (`NOT STARTED`)
  - [ ] `T-01.3` (**Bhavin**, 3 pts): Shared UI tokens (`04-DESIGN-TOKENS.json`), `base-*.html` fragments, Bootstrap Icons, `stomp-client.js` (`NOT STARTED`)
- **`EXEC-02` — Identity, Master Data, Menu, QR & Customer Session** (`GATE-02-MASTER-SESSION`, Coord: **Ansh**)
  - [ ] `T-02.1` (**Trith**, 5 pts): `identity/` RBAC + `restaurant/` (`INR`/`Asia/Kolkata`/tax config) + `V2` + `OWN-09`, `10`, `19` (`NOT STARTED`)
  - [ ] `T-02.2` (**Bhavin**, 5 pts): `tablemanagement/` ZXing QR + `menu/` CRUD & media + `V3` + `OWN-03`–`08` (`NOT STARTED`)
  - [ ] `T-02.3` (**Ansh**, 5 pts): `dining/` `TableSession` + 15m HMAC Join Code + 1-customer lock + `V4` + `CUS-01`–`03`, `11`, `WTR-07` (`NOT STARTED`)
- **`EXEC-03` — Ordering, Service Prep & Billing Core** (`GATE-03-ORDERING`, Coord: **Bhavin**)
  - [ ] `T-03.1` (**Ansh**, 5 pts): `ordering/` Cart, `Idempotency-Key`, `Order`/`OrderItem` snapshots, pre-accept cancel + `V5` + `CUS-04`, `05` (`NOT STARTED`)
  - [ ] `T-03.2` (**Bhavin**, 5 pts): `service/` `ServiceRequest` BE + KDS/Waiter test fixtures + `V6` + `OWN-18` Audit UI (`NOT STARTED`)
  - [ ] `T-03.3` (**Trith**, 5 pts): `billing/` `BigDecimal` calculator, `bill_version`, `SETTLED_ZERO` + `V7` + `CUS-08`, `OWN-11`, `12`, `20` (`NOT STARTED`)
- **`EXEC-04` — Live Operations: STOMP, Dark KDS & Generalised Waiter** (`GATE-04-LIVE-OPS`, Coord: **Trith**)
  - [ ] `T-04.1` (**Ansh**, 5 pts): `notification/` STOMP `AFTER_COMMIT` & `ChannelInterceptor` + `CUS-06`, `07` live tracking & Call Waiter (`NOT STARTED`)
  - [ ] `T-04.2` (**Bhavin**, 8 pts): `kitchen/` Dark KDS (`KIT-01`–`08`), `PreparationIssue` + `service/` Waiter (`WTR-01`–`06`), `DeliveryClaimItem` + `V8` (`NOT STARTED`)
  - [ ] `T-04.3` (**Trith**, 5 pts): `OWN-02` Live Ops + staff post-accept cancel + `PaymentGateway` & `MockPaymentGateway` (`NOT STARTED`)
- **`EXEC-05` — Razorpay, Analytics & MVP E2E Gate** (`GATE-05-MVP`, Coord: **Ansh**)
  - [ ] `T-05.1` (**Trith**, 8 pts): `payment/` Razorpay capability check + `RazorpayPaymentGateway`, raw HMAC webhook, reconciliation, cash, refunds + `V9` + `CUS-09`, `10`, `OWN-13`, `14` (`NOT STARTED`)
  - [ ] `T-05.2` (**Ansh**, 5 pts): `reporting/` `OWN-01`, `15`–`17` Chart.js (`RPT-01`–`14`) + customer Razorpay E2E tests (`NOT STARTED`)
  - [ ] `T-05.3` (**Bhavin**, 5 pts): Cross-module MVP E2E acceptance (`TST-E2E-001`), concurrency & security regression (`NOT STARTED`)
- **`EXEC-06` — Phase 3 ERP Expansion & Hardening** (`GATE-06-ERP-RELEASE`, Coord: **Bhavin**)
  - [ ] `T-06.1` (**Ansh**, 5 pts): `erp.inventory/` & `erp.recipes/` + `V10` (`NOT STARTED`)
  - [ ] `T-06.2` (**Bhavin**, 5 pts): `erp.purchasing/` + `V11` (`NOT STARTED`)
  - [ ] `T-06.3` (**Trith**, 5 pts): `erp.expenses/` & `erp.staffshifts/` + `V12` + security/backup hardening (`NOT STARTED`)


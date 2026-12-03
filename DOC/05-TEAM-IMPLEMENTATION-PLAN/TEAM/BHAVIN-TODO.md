# Bhavin — Individual Developer TODO (`31` pts / `34.4%`)

**Developer:** Bhavin | **Assigned Modules:** `tablemanagement`, `menu`, `kitchen`, `service`, `audit` (UI), `erp.purchasing`, MVP E2E  
**Peer Reviewer Role:** Reviews **Trith** | **Integration Coordinator:** `EXEC-03`, `EXEC-06`  
**Local Setup:** Java 21, Docker Desktop running, isolated local PostgreSQL 16 (`COMPOSE_PROJECT_NAME=restoos_bhavin`), `restoos-*` local skills.  
**Shared-File Rule:** Owns shared Thymeleaf layout/fragment skeleton; coordinate before changing fragment signatures; update only `PROGRESS/BHAVIN-PROGRESS.md`.

---

## `EXEC-01` — Shared UI Foundation (`T-01.3`, 3 pts, Reviewer: Ansh, `MERGED — PENDING GATE-01`)
- [x] **Branch:** `feat/bhavin/t-01-3-ui-foundation` (after `T-01.1` merges)
- [x] Translate `04-DESIGN-TOKENS.json` (`#142D27`, `#16836D`, `#F7F6F2`, `#C28B48`, `#18221F`, `#6B7B75`, Dark KDS `#0F1E1A`) into CSS custom properties
- [x] Create `templates/layouts/base-*.html`, `templates/fragments/` (status badges, modals, connectivity banner), Bootstrap Icons SVG, `stomp-client.js` skeleton
- [x] Verify Thymeleaf rendering in `@WebMvcTest`.

## `EXEC-02` — Tables, ZXing QR & Menu Management (`T-02.2`, 5 pts, Reviewer: Ansh, `MERGED — GATE-02 VERIFIED`)
- [x] **Branch:** `feat/bhavin/t-02-2-tables-menu` (`V3__tables_qr_and_menu.sql`)
- [x] Implement `tablemanagement/` (`DiningArea`, `DiningTable`, `TableQrIdentity`, ZXing QR PNG/revoke, `OWN-07`, `08`)
- [x] Implement `menu/` (`MenuCategory`, `MenuItem`, `ModifierGroup/Option`, media upload validation, `MenuReadContract` impl, `OWN-03`–`06`)
- [x] Tests: `TST-QR-001`, `TST-MNU-002` (`GATE-02` verified `28/28`).

## `EXEC-03` — ServiceRequest BE, KDS/Waiter Fixtures & Audit UI (`T-03.2`, 5 pts, Reviewer: Ansh, `MERGED — PENDING GATE-03`)
- [x] **Branch:** `feat/bhavin/t-03-2-service-audit-fixtures` (`V6__service_requests_and_audit.sql`)
- [x] Implement `service/` `ServiceRequest` creation & rate-limiting (`FR-014`) + `OWN-18` Audit History UI
- [x] Build `SyntheticOrderFixtureSource` (`OrderContract` test double) so KDS/Waiter dev runs independently; tests: `TST-SR-001`, `TST-AUD-001` (Unit/WebMvc/Redaction `21/21` PASS; `ServiceRequestAndAuditPgIntegrationTest` compiled, pending Docker PG 16 run at `GATE-03`).

## `EXEC-04` — Dark KDS, Item Prep & Generalised Waiter Claims (`T-04.2`, 8 pts, Reviewer: Ansh, `NOT STARTED`)
- [ ] **Branch:** `feat/bhavin/t-04-2-kds-waiter` (`V8__prep_issues_and_delivery_claims.sql`)
- [ ] Implement `kitchen/` (`KIT-01`–`08`, Dark KDS `#0F1E1A`, explicit accept/reject, `FR-029` item-level readiness derivation, `PreparationIssue` blocking)
- [ ] Implement `service/` (`WTR-01`–`06` generalised waiter dashboard, mandatory `DeliveryClaim` + `DeliveryClaimItem` with `uq_active_claim_per_order_item`, `@Version` concurrency, claim release/reassign, waiter call ack/resolve)
- [ ] Tests: `TST-KDS-001`, `002`, `TST-WTR-001`–`003`, `TST-SR-002` (concurrent `409` tests).

## `EXEC-05` — Cross-Module MVP Acceptance Suite (`T-05.3`, 5 pts, Reviewer: Ansh, `NOT STARTED`)
- [ ] **Branch:** `feat/bhavin/t-05-3-mvp-e2e`
- [ ] Implement `TST-E2E-001` (full 15-step dine-in flow against Testcontainers PG 16 + `MockPaymentGateway`), STOMP reconnect & concurrency stress tests, cross-session & RBAC regression.

## `EXEC-06` — Phase 3 Purchasing & Wastage (`T-06.2`, 5 pts, Reviewer: Ansh, `NOT STARTED`)
- [ ] **Branch:** `feat/bhavin/t-06-2-erp-purchasing` (`V11__erp_purchasing_and_wastage.sql`)
- [ ] Implement `erp.purchasing/` (`FR-034`, `FR-035`: Vendors, POs, Goods Receiving, Wastage, Estimated Food Cost) + `TST-INV-003`, `004`.


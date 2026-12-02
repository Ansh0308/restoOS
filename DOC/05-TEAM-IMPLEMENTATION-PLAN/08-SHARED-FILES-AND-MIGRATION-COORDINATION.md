# Shared Files and Flyway Migration Coordination — RestoOS

**Document Status:** `DRAFT` — `REVIEW REQUIRED`  
**Last Updated:** 2026-12-02  

---

## 1. Shared File Ownership & Collision Prevention

| Shared File / Group | Primary Owner | Change Process |
|---|---|---|
| `pom.xml`, `mvnw*`, `compose.yaml`, `application*.yml` | **Trith** (`EXEC-01`) | Other devs open a small PR/request to Coordinator before modifying dependencies or profiles. |
| `com.restoos.shared.*` & `com.restoos.configuration.*` | **Ansh** (`shared`), **Trith** (`SecurityConfig`) | Changes to cross-module contracts require review by all affected consumers. |
| `templates/layouts/`, `templates/fragments/`, `static/css/tokens.css`, `static/js/stomp-client.js` | **Bhavin** (`EXEC-01`) | Other devs consume fragments; shared fragment changes require Bhavin's review. |
| `AGENTS.md`, `DOC/PROJECT_CONTEXT_INDEX.md`, `03-MASTER-IMPLEMENTATION-ROADMAP.md` | **Phase Integration Coordinator** (rotates) | Updated **only** at integration gates; devs update only their own `PROGRESS/*-PROGRESS.md`. |

## 2. Flyway Migration Coordination (Centrally Allocated Sequential IDs)
- **Rule:** Flyway `out-of-order` is **forbidden** (`false`). Applied migrations are **immutable**.
- **Version Allocation:**
  - `V1__init.sql` (`EXEC-01` — Trith): Extensions/baseline schema check.
  - `V2__identity_and_restaurant.sql` (`T-02.1` — Trith)
  - `V3__tables_qr_and_menu.sql` (`T-02.2` — Bhavin)
  - `V4__dining_and_customer_sessions.sql` (`T-02.3` — Ansh — depends on `V2`, `V3`)
  - `V5__orders_and_snapshots.sql` (`T-03.1` — Ansh)
  - `V6__service_requests_and_audit.sql` (`T-03.2` — Bhavin)
  - `V7__bills_and_bill_lines.sql` (`T-03.3` — Trith)
  - `V8__prep_issues_and_delivery_claims.sql` (`T-04.2` — Bhavin)
  - `V9__payments_webhooks_and_refunds.sql` (`T-05.1` — Trith)
  - `V10__erp_inventory_and_recipes.sql` (`T-06.1` — Ansh)
  - `V11__erp_purchasing_and_wastage.sql` (`T-06.2` — Bhavin)
  - `V12__erp_expenses_cash_and_shifts.sql` (`T-06.3` — Trith)
- **Merge Order:** Within each phase, migrations merge in exact `V#` order and are verified via Testcontainers PostgreSQL 16 from an empty DB.


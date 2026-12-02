# Synthetic Dataset Integration Plan — RestoOS (`The Urban Fork`)

**Document Status:** `DRAFT` — `REVIEW REQUIRED`  
**Dataset Location:** `RESTOOS-DEMO-DATA/` (23/23 internal checks passed in `05-DATA-VALIDATION-REPORT.md`; prompt-only image manifests; 5% demo tax assumption)  
**Last Updated:** 2026-12-02  

---

## Integration Rules & Mapping Schedule
- **Strict Rules:** Never import `RESTOOS-DEMO-DATA/` into production Flyway migrations; never hardcode analytics JSON into production code; keep `QA-FIXTURES/invalid-edge-cases.json` strictly isolated for negative automated tests.

| Dataset Folder | Target Developer & Phase | How Used |
|---|---|---|
| `MASTER-DATA/restaurant.json`, `staff.csv` | **Trith** (`EXEC-02` `T-02.1`) | Dev-only `@Profile("dev")` seed loader / test fixture after `V2` |
| `MASTER-DATA/dining-*.csv`, `menu-*.csv`, `modifier-*.csv` | **Bhavin** (`EXEC-02` `T-02.2`) | Dev-only seed loader after `V3`; food prompts remain `PROMPT_ONLY` |
| `LIVE-DEMO/customer-demo.json`, `HISTORICAL-OPERATIONS/dining-sessions.csv`, `orders.csv` | **Ansh** (`EXEC-02`–`03` `T-02.3`, `T-03.1`) | Session & cart/order test fixtures |
| `LIVE-DEMO/kitchen-demo.json`, `waiter-demo.json`, `preparation-issues.csv`, `delivery-claims*.csv`, `service-requests.csv`, `QA-FIXTURES/concurrency-cases.json` | **Bhavin** (`EXEC-03`–`04` `T-03.2`, `T-04.2`) | Parallel KDS/Waiter dev fixtures & `@Version` concurrency tests |
| `FINANCIAL/*.csv`, `QA-FIXTURES/payment-reconciliation-cases.json`, `ANALYTICS/*` | **Trith** (`T-03.3`, `T-05.1`) & **Ansh** (`T-05.2`) | `BigDecimal` billing, Razorpay reconciliation & Chart.js query verification |
| `FUTURE-ERP/*.csv` | **Ansh, Bhavin, Trith** (`EXEC-06` `T-06.1`–`06.3`) | Phase 3 ERP inventory, recipe, PO, wastage & cash tests |


# Integration Gates and Release Milestones — RestoOS

**Document Status:** `DRAFT` — `REVIEW REQUIRED`  
**Last Updated:** 2026-12-02  

---

| Gate ID | Phase | Coordinator | Reviewers | Required Tasks & Pass Criteria |
|---|---|---|---|---|
| `GATE-01-FOUNDATION` | `EXEC-01` | **Trith** | Ansh, Bhavin | `T-01.1`–`01.3` merged; `./mvnw test` passes against Testcontainers PG 16; `V1` clean; base Thymeleaf/CSS tokens render. |
| `GATE-02-MASTER-SESSION` | `EXEC-02` | **Ansh** | Bhavin, Trith | `T-02.1`–`02.3` merged; `V2`–`V4` clean; RBAC 401/403 verified; ZXing QR + 15m HMAC join code + 1-customer lock verified. |
| `GATE-03-ORDERING` | `EXEC-03` | **Bhavin** | Ansh, Trith | `T-03.1`–`03.3` merged; `V5`–`V7` clean; idempotent `Order` snapshots + `BigDecimal` combined `Bill` + `SETTLED_ZERO` verified. |
| `GATE-04-LIVE-OPS` | `EXEC-04` | **Trith** | Ansh, Bhavin | `T-04.1`–`04.3` merged; `V8` clean; STOMP `AFTER_COMMIT`, Dark KDS, item readiness, `PreparationIssue`, `DeliveryClaimItem` `@Version` verified. |
| **`GATE-05-MVP`** *(Release Milestone 1)* | `EXEC-05` | **Ansh** | Bhavin, Trith | `T-05.1`–`05.3` merged; `V9` clean; Razorpay raw-body HMAC + late-payment reconciliation + `RPT-01`–`14` + `TST-E2E-001` 15-step dine-in flow PASS. |
| `GATE-06-ERP-RELEASE` *(Release Milestone 2)* | `EXEC-06` | **Bhavin** | Ansh, Trith | `T-06.1`–`06.3` merged; `V10`–`V12` clean; stock/cash/financials reconcile; security & backup/restore drills pass. |


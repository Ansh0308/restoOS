# Team Allocation and Workload Balance — RestoOS

**Document Status:** `DRAFT` — `REVIEW REQUIRED`  
**Estimation Scale:** Relative Story Points (`1` Very Small, `2` Small, `3` Moderate, `5` Substantial, `8` Complex — *not engineering hours*)  
**Last Updated:** 2026-12-02  

---

## 1. Overall & Per-Phase Workload Distribution

| Phase | Stage | Ansh | Bhavin | Trith | Phase Total |
|---|---|---|---|---|---|
| `EXEC-01` (Foundation) | Stage 1 | 3 (`T-01.2`) | 3 (`T-01.3`) | 3 (`T-01.1`) | 9 |
| `EXEC-02` (Identity, Menu, QR, Session) | Stage 1 | 5 (`T-02.3`) | 5 (`T-02.2`) | 5 (`T-02.1`) | 15 |
| `EXEC-03` (Ordering & Billing Prep) | Stage 1 | 5 (`T-03.1`) | 5 (`T-03.2`) | 5 (`T-03.3`) | 15 |
| `EXEC-04` (STOMP, KDS & Waiter) | Stage 2 | 5 (`T-04.1`) | 8 (`T-04.2`) | 5 (`T-04.3`) | 18 |
| `EXEC-05` (Razorpay, Analytics & E2E) | Stage 2 | 5 (`T-05.2`) | 5 (`T-05.3`) | 8 (`T-05.1`) | 18 |
| **MVP Subtotal (`EXEC-01`–`05`)** | **Stages 1–2** | **23 (30.7%)** | **26 (34.7%)** | **26 (34.7%)** | **75** |
| `EXEC-06` (Phase 3 ERP & Hardening) | Stage 3 | 5 (`T-06.1`) | 5 (`T-06.2`) | 5 (`T-06.3`) | 15 |
| **Grand Total (`EXEC-01`–`06`)** | **All 3 Stages** | **28 (31.1%)** | **31 (34.4%)** | **31 (34.4%)** | **90** |

## 2. Fairness & Risk Balance Rationale
- **Target Range:** All three developers fall cleanly inside the **30%–36%** target band (Ansh `31.1%`, Bhavin `34.4%`, Trith `34.4%`).
- **High-Risk Balancing:**
  - **Ansh** owns `HMAC-SHA256` single-customer session security (`T-02.3`), idempotent order snapshots (`T-03.1`), STOMP `ChannelInterceptor` (`T-04.1`), and Chart.js reporting (`T-05.2`).
  - **Bhavin** owns shared UI tokens/fragments (`T-01.3`), Dark KDS + `PreparationIssue` + `DeliveryClaimItem` concurrency (`T-04.2`, 8 pts), and full MVP E2E verification (`T-05.3`).
  - **Trith** owns initial Boot/Docker/Flyway scaffold (`T-01.1`), Spring Security RBAC (`T-02.1`), `BigDecimal` billing (`T-03.3`), and Razorpay HMAC/reconciliation/refunds (`T-05.1`, 8 pts).
- **Equal Coordinator & Review Rotation:** Each developer coordinates **2 execution phases** and serves as primary peer reviewer in a 3-way rotation (`Ansh → Bhavin → Trith → Ansh`).


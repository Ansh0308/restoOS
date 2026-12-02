# Dependency Graph and Critical Path — RestoOS

**Document Status:** `DRAFT` — `REVIEW REQUIRED`  
**Last Updated:** 2026-12-02  

---

## Implementation Dependency Graph

```mermaid
flowchart TD
    E1[EXEC-01: Foundation & Contracts - T-01.1, T-01.2, T-01.3] --> G1{GATE-01}
    G1 --> T21[T-02.1 Trith: Identity & Restaurant]
    G1 --> T22[T-02.2 Bhavin: Tables, QR & Menu]
    G1 --> T23[T-02.3 Ansh: Dining Session & Customer Menu]
    T21 & T22 & T23 --> G2{GATE-02}
    G2 --> T31[T-03.1 Ansh: Cart & Order Placement]
    G2 --> T32[T-03.2 Bhavin: ServiceReq & Audit UI]
    G2 --> T33[T-03.3 Trith: Combined Billing Core]
    T31 & T32 & T33 --> G3{GATE-03}
    G3 --> T41[T-04.1 Ansh: STOMP & Customer Live UI]
    G3 --> T42[T-04.2 Bhavin: Dark KDS & Waiter Claims]
    G3 --> T43[T-04.3 Trith: Live Ops & Cancel/MockGW]
    T41 & T42 & T43 --> G4{GATE-04}
    G4 --> T51[T-05.1 Trith: Razorpay, Webhooks & Refunds]
    G4 --> T52[T-05.2 Ansh: Owner Chart.js Analytics]
    G4 --> T53[T-05.3 Bhavin: MVP E2E Acceptance Suite]
    T51 & T52 & T53 --> G5{GATE-05-MVP}
    G5 --> T61[T-06.1 Ansh: Inventory & Recipes]
    G5 --> T62[T-06.2 Bhavin: Purchasing & Wastage]
    G5 --> T63[T-06.3 Trith: Expenses, Cash, Shifts & Hardening]
    T61 & T62 & T63 --> G6{GATE-06-ERP}
```

- **Critical Path:** `EXEC-01` → `T-02.3` (Session/QR) → `T-03.1` (Ordering) → `T-04.2` (KDS/Waiter Claims) → `T-05.1` (Razorpay Verification) → `T-05.3` (`TST-E2E-001`) → `GATE-05-MVP`.


# Master Implementation Roadmap — RestoOS (3-Developer Team)

**Document Status:** `DRAFT` — `REVIEW REQUIRED` *(Becomes authoritative execution roadmap upon owner approval)*  
**Last Updated:** 2026-12-02  

---

## 1. Stage-to-Execution-Phase Structure

RestoOS preserves the 3 approved Implementation Stages from [23-IMPLEMENTATION-ROADMAP-AND-DEPENDENCIES.md](../02-TECHNICAL-ARCHITECTURE/23-IMPLEMENTATION-ROADMAP-AND-DEPENDENCIES.md) and refines them into **6 Execution Phases (`EXEC-01`–`EXEC-06`)** for parallel 3-developer execution:

| Stage | Exec Phase | Name & Maps To (`IMP-*`) | Ansh | Bhavin | Trith | Coordinator | Gate & Milestone |
|---|---|---|---|---|---|---|---|
| **Stage 1: Foundation & QR Ordering** | `EXEC-01` | Shared Foundation & Contracts (`IMP-1.1` + contracts) | `T-01.2` (3) | `T-01.3` (3) | `T-01.1` (3) | Trith | `GATE-01-FOUNDATION` |
| **Stage 1** | `EXEC-02` | Identity, Master Data, Menu, QR & Customer Session (`IMP-1.2`–`1.4`) | `T-02.3` (5) | `T-02.2` (5) | `T-02.1` (5) | Ansh | `GATE-02-MASTER-SESSION` |
| **Stage 1** | `EXEC-03` | Ordering, Snapshots, Service & Billing Prep (`IMP-1.5` + prep) | `T-03.1` (5) | `T-03.2` (5) | `T-03.3` (5) | Bhavin | `GATE-03-ORDERING` |
| **Stage 2: Live Ops & Payments** | `EXEC-04` | Real-Time STOMP, Dark KDS & Generalised Waiter (`IMP-2.1`–`2.3`) | `T-04.1` (5) | `T-04.2` (8) | `T-04.3` (5) | Trith | `GATE-04-LIVE-OPS` |
| **Stage 2** | `EXEC-05` | Razorpay, Reconciliation, Analytics & MVP E2E (`IMP-2.4`–`2.6`) | `T-05.2` (5) | `T-05.3` (5) | `T-05.1` (8) | Ansh | **`GATE-05-MVP` (Complete Dine-In MVP)** |
| **Stage 3: ERP & Hardening** | `EXEC-06` | Inventory, Recipes, Purchasing, Cash, Shifts & Hardening (`IMP-3.1`–`3.4`) | `T-06.1` (5) | `T-06.2` (5) | `T-06.3` (5) | Bhavin | `GATE-06-ERP-RELEASE` |

## 2. Earliest Complete Restaurant Workflow Milestone (`GATE-05-MVP`)
At **`GATE-05-MVP`** (end of `EXEC-05`), RestoOS supports the complete end-to-end dine-in workflow:
`Customer QR → 15m HMAC Join Code → Browse Menu → Place Order (PLACED) → Kitchen Explicit Accept (ACCEPTED) → Prepare Items (PREPARING) → Item/Order Ready (READY) → Waiter Mandatory Claim & Serve (SERVED) → Combined BigDecimal Bill → Verified Razorpay or Authorised Cash → Session Closure → Owner Reports`.
*(Not claimed complete until implemented and verified by `TST-E2E-001`.)*


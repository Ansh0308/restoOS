# `EXEC-03` — Ordering, Service Prep & Billing Core (Stage 1–2 Bridge)

**Phase ID:** `EXEC-03` | **Status:** `NOT STARTED` | **Gate:** `GATE-03-ORDERING` | **Coordinator:** Bhavin  
**Entry Conditions:** `GATE-02-MASTER-SESSION` passed.  
**Assignments:** `T-03.1` **Ansh** (5 pts, `V5`), `T-03.2` **Bhavin** (5 pts, `V6`), `T-03.3` **Trith** (5 pts, `V7`).  
**Parallel Strategy:** `T-03.2` uses `SyntheticOrderFixtureSource` and `T-03.3` uses `FakeBillingOrderReader` until `T-03.1` merges.  
**Merge Order:** `V5` (`T-03.1`) → `V6` (`T-03.2`) → `V7` (`T-03.3`) → `GATE-03-ORDERING`.


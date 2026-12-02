# AI IDE Execution Prompt — Bhavin (`EXEC-04` / `T-04.2`)

- **Role:** Senior Java Operations & Concurrency Engineer. **Developer:** Bhavin | **Task:** `T-04.2` (8 pts) | **Branch:** `feat/bhavin/t-04-2-kds-waiter`.
- **Context:** Read `AGENTS.md`, `BHAVIN-TODO.md`, `13-KITCHEN-AND-WAITER-ARCHITECTURE.md`, `09-STATE-MACHINES-AND-DOMAIN-INVARIANTS.md`, `KIT-01`–`08`, `WTR-01`–`06`.
- **Scope:** `V8__prep_issues_and_delivery_claims.sql` (including `delivery_claims`, `delivery_claim_items` with `uq_active_claim_per_order_item`, `preparation_issues`), `com.restoos.kitchen` (Dark KDS `#0F1E1A`, explicit accept/reject, `FR-029` item-level readiness derivation, `PreparationIssue` blocking), `com.restoos.service` (Generalised Waiter Dashboard, mandatory `Collect Order`/`Collect Items`, `@Version` + `served_by`, claim release/reassign, Call Waiter ack/resolve).
- **Exclusions:** No waiter-to-table assignments (`FR-030` deferred); kitchen cannot mark `SERVED`.
- **Skills:** `java-springboot`, `java-hibernate-jpa`, `restoos-realtime-operations`, `restoos-design-system`, `restoos-testing`.
- **Tests & Done:** `TST-KDS-001`, `002`, `TST-WTR-001`–`003`, `TST-SR-002` (concurrent two-waiter `409` tests). Update `PROGRESS/BHAVIN-PROGRESS.md`. PR for Ansh. **Stop after `T-04.2`.**


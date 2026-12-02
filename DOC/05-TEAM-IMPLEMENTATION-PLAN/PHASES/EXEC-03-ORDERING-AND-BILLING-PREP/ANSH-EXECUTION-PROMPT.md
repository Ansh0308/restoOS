# AI IDE Execution Prompt — Ansh (`EXEC-03` / `T-03.1`)

- **Role:** Senior Java Domain & Order Engineer. **Developer:** Ansh | **Task:** `T-03.1` (5 pts) | **Branch:** `feat/ansh/t-03-1-ordering`.
- **Context:** Read `AGENTS.md`, `ANSH-TODO.md`, `09-STATE-MACHINES-AND-DOMAIN-INVARIANTS.md`, `07-DATABASE-DATA-DICTIONARY.md` (`orders`, `order_items`, `order_status_events`), `CUS-04`, `CUS-05`.
- **Scope:** `V5__orders_and_snapshots.sql` (including `UQ (table_session_id, idempotency_key)` & `@Version`), `com.restoos.ordering` (Cart, server-side price/stock validation, `Idempotency-Key`, `Order`/`OrderItem` `BigDecimal` snapshots, 5-state `Order` + `OrderItem` state machine, customer pre-accept cancel `PLACED → CANCELLED`), `CUS-04`, `CUS-05`.
- **Exclusions:** Never introduce `OUT_FOR_DELIVERY`, `COMPLETED`, or `ON_HOLD` as normal states; no KDS/Waiter UI (`T-04.2`).
- **Skills:** `java-springboot`, `java-hibernate-jpa`, `test-driven-development`, `restoos-database-migrations`, `restoos-testing`.
- **Tests & Done:** `TST-CRT-001`, `TST-ORD-001`–`003`, pre-accept `TST-CAN-001`. Update `PROGRESS/ANSH-PROGRESS.md`. PR for Trith. **Stop after `T-03.1`.**


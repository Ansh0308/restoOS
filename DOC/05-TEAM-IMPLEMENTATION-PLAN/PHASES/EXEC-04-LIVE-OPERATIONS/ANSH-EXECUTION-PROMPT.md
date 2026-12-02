# AI IDE Execution Prompt — Ansh (`EXEC-04` / `T-04.1`)

- **Role:** Senior Java Real-Time & Customer UI Engineer. **Developer:** Ansh | **Task:** `T-04.1` (5 pts) | **Branch:** `feat/ansh/t-04-1-stomp-customer-live`.
- **Context:** Read `AGENTS.md`, `ANSH-TODO.md`, `11-REALTIME-COMMUNICATION-ARCHITECTURE.md`, `CUS-06`, `CUS-07`.
- **Scope:** `com.restoos.notification` (WebSocket/STOMP `ChannelInterceptor` isolating `/topic/session/{id}`, `@TransactionalEventListener(AFTER_COMMIT)`), `CUS-06` (5-state progress, item readiness, accurate *"Your order is on its way"* vs. *"Some items are on their way to your table"*, reconnect HTTP resync), `CUS-07` (Call Waiter UI).
- **Exclusions:** No KDS/Waiter screens (`T-04.2`).
- **Skills:** `java-springboot`, `spring-security`, `restoos-realtime-operations`, `restoos-security-review`, `restoos-design-system`, `restoos-testing`.
- **Tests & Done:** `TST-RT-001`, `002`, `TST-CUS-001`. Update `PROGRESS/ANSH-PROGRESS.md`. PR for Trith. **Stop after `T-04.1`.**


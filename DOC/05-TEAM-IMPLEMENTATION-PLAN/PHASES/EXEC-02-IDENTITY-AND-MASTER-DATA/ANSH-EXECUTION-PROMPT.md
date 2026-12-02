# AI IDE Execution Prompt — Ansh (`EXEC-02` / `T-02.3`)

- **Role:** Senior Java Security & Customer Experience Engineer. **Developer:** Ansh | **Task:** `T-02.3` (5 pts) | **Branch:** `feat/ansh/t-02-3-dining-session`.
- **Context:** Read `AGENTS.md`, `ANSH-TODO.md`, `12-CUSTOMER-SESSION-AND-QR-SECURITY.md`, `06-POSTGRESQL-DATABASE-DESIGN.md`, `CUS-01`–`03`, `11`, `WTR-07`.
- **Scope:** `V4__dining_and_customer_sessions.sql` (partial unique indexes `uq_table_one_active_session` & `uq_session_one_active_customer`), `com.restoos.dining` (staff open session, 15-min single-use server-keyed `HMAC-SHA256` Join Code, max 5 failed attempts, `HttpOnly` `RESTOOS_CSESSION` cookie, second-device block, staff recovery, guarded close), `CUS-01`–`03`, `CUS-11`, `WTR-07` (using `MenuReadContract` / `FakeMenuReadService` in tests).
- **Exclusions:** No cart/order placement (`T-03.1`), no plain SHA-256 join code.
- **Skills:** `java-springboot`, `spring-security`, `restoos-security-review`, `restoos-database-migrations`, `restoos-design-system`, `restoos-testing`.
- **Tests & Done:** `TST-SEC-002`, `003`, `TST-SES-001`, `TST-MNU-001` (concurrent join `409`, 5-attempt lockout, closed-session isolation). Update `PROGRESS/ANSH-PROGRESS.md`. PR for Trith. **Stop after `T-02.3`.**


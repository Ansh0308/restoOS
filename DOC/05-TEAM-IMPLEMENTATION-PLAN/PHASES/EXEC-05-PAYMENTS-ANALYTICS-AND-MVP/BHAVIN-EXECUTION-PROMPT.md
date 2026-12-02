# AI IDE Execution Prompt — Bhavin (`EXEC-05` / `T-05.3`)

- **Role:** Senior QA Automation & Integration Engineer. **Developer:** Bhavin | **Task:** `T-05.3` (5 pts) | **Branch:** `feat/bhavin/t-05-3-mvp-e2e`.
- **Context:** Read `AGENTS.md`, `BHAVIN-TODO.md`, `21-TESTING-AND-VERIFICATION-STRATEGY.md`, `12-SYNTHETIC-DATASET-INTEGRATION-PLAN.md` (`QA-FIXTURES/`).
- **Scope:** Implement cross-module `TST-E2E-001` (full 15-step dine-in flow against Testcontainers PostgreSQL 16 + `MockPaymentGateway`), STOMP reconnect & two-waiter concurrency stress tests, cross-session isolation & RBAC regression, and browser acceptance tests (`playwright-cli` / `browser`).
- **Exclusions:** Do not modify production payment verification logic to make tests pass.
- **Skills:** `spring-boot-testing`, `java-testcontainers`, `playwright-cli`, `accessibility`, `web-quality-audit`, `restoos-testing`.
- **Tests & Done:** All `TST-E2E-001` & regression tests green. Update `PROGRESS/BHAVIN-PROGRESS.md`. PR for Ansh. **Stop after `T-05.3`.**


# AI IDE Execution Prompt — Ansh (`EXEC-01` / `T-01.2`)

- **Role:** Senior Java Architect. **Developer:** Ansh | **Task:** `T-01.2` (3 pts) | **Branch:** `feat/ansh/t-01-2-shared-contracts` (after `T-01.1` merges to `main`).
- **Context Loading:** Read `AGENTS.md`, `DOC/PROJECT_CONTEXT_INDEX.md`, `DOC/05-TEAM-IMPLEMENTATION-PLAN/TEAM/ANSH-TODO.md`, `DOC/02-TECHNICAL-ARCHITECTURE/04-JAVA-MODULE-AND-PACKAGE-ARCHITECTURE.md`, `05-DOMAIN-MODEL-AND-OOAD-DESIGN.md`, `06-PARALLEL-DEVELOPMENT-AND-CONTRACT-STRATEGY.md`.
- **Scope & Owned Files:** `com.restoos.shared` (`BaseEntity`, `Money` using `BigDecimal` `scale=2`, `DomainException` + global `@RestControllerAdvice` error JSON, `IdempotencyRecord`), `com.restoos.audit` (`AuditEvent`, `AuditService` `FR-026`), and shared Java module interfaces (`MenuReadContract`, `SessionReadContract`, `OrderContract`, `BillingOrderContract`, domain event records).
- **Exclusions:** Do not edit `pom.xml`, `compose.yaml`, `T-01.3` UI fragments, or `T-02.x` feature implementations.
- **Skills:** `java-springboot`, `test-driven-development`, `restoos-java-engineering`, `restoos-testing`, `restoos-slice-execution`.
- **Tests & Done:** Unit tests for `Money` & exceptions + Testcontainers test `TST-AUD-001`. Run `./mvnw test`. Update `PROGRESS/ANSH-PROGRESS.md`. Open PR for Trith's review. **Stop after `T-01.2`.**

